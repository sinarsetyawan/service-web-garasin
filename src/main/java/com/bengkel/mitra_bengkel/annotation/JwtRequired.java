package com.bengkel.mitra_bengkel.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface JwtRequired {
    String[] roles() default {}; // Optional: specify required roles

    // Optional: permission codes (RbacSeeder) — role user wajib punya salah satunya.
    // SuperAdmin selalu bypass. Enforcement diatur flag app.rbac.enforce.
    String[] permissions() default {};
}