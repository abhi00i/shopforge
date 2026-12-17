package com.shopforge.security;

import com.shopforge.user.Role;
import java.util.UUID;

/** The authenticated principal rebuilt from the JWT (no DB hit per request). */
public record AuthUser(UUID id, String email, Role role) {}
