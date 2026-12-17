package com.shopforge.product;

import com.shopforge.common.ApiException;
import com.shopforge.common.PageResponse;
import com.shopforge.inventory.InventoryService;
import com.shopforge.product.ProductDtos.*;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProductService {
    private final ProductRepository repo;
    private final InventoryService inventory;

    @Transactional
    public ProductResponse create(ProductRequest r) {
        if (repo.existsBySku(r.sku())) throw ApiException.conflict("SKU already exists");
        Product p = new Product();
        p.setSku(r.sku().trim());
        p.setName(r.name().trim());
        p.setDescription(r.description());
        p.setPrice(r.price());
        repo.save(p);
        inventory.initialise(p.getId(), r.initialStock() == null ? 0 : r.initialStock());
        return ProductResponse.from(p);
    }

    /** Cache-aside: first call hits Postgres, next calls are served from Redis for 10 minutes. */
    @Cacheable(cacheNames = "product", key = "#id")
    @Transactional(readOnly = true)
    public ProductResponse get(UUID id) {
        return repo.findById(id).filter(Product::isActive).map(ProductResponse::from)
                .orElseThrow(() -> ApiException.notFound("Product not found"));
    }

    @CacheEvict(cacheNames = "product", key = "#id")
    @Transactional
    public ProductResponse update(UUID id, ProductUpdateRequest r) {
        Product p = repo.findById(id).orElseThrow(() -> ApiException.notFound("Product not found"));
        p.setName(r.name().trim());
        p.setDescription(r.description());
        p.setPrice(r.price());
        p.setActive(r.active());
        return ProductResponse.from(repo.saveAndFlush(p)); // flush so a version conflict surfaces here
    }

    @CacheEvict(cacheNames = "product", key = "#id")
    @Transactional
    public void deactivate(UUID id) {
        Product p = repo.findById(id).orElseThrow(() -> ApiException.notFound("Product not found"));
        p.setActive(false); // soft delete: order history keeps referencing the product
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> list(String q, int page, int size) {
        var pageable = PageRequest.of(Math.max(page, 0), PageResponse.clampSize(size), Sort.by("name"));
        Page<Product> result = (q == null || q.isBlank())
                ? repo.findByActiveTrue(pageable)
                : repo.findByActiveTrueAndNameContainingIgnoreCase(q.trim(), pageable);
        return PageResponse.of(result, ProductResponse::from);
    }
}
