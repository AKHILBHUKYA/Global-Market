package com.globalcommerce.catalog.security;

import org.springframework.stereotype.Component;

/** User lookup is not part of the catalog service; JWT authentication is stateless. */
@Component
public class CustomUserDetailsService {
}
