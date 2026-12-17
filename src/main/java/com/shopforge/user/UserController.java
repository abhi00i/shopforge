package com.shopforge.user;

import com.shopforge.security.AuthUser;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Users")
public class UserController {
    @GetMapping("/api/me")
    public AuthUser me(@AuthenticationPrincipal AuthUser user) {
        return user;
    }
}
