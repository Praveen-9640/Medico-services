package com.hospital.gateway.filter;

import org.springframework.http.HttpMethod;

import java.util.Set;

/** Coarse role based rules checked at the gateway. Fine grained rules live in each service. */
public final class RoleRules {

    private RoleRules() {}

    public static boolean isAllowed(String path, HttpMethod method, String role) {
        if (role == null) {
            return false;
        }
        if (path.startsWith("/api/admin")) {
            return role.equals("ADMIN");
        }
        if (path.startsWith("/api/medicines")) {
            boolean read = HttpMethod.GET.equals(method);
            Set<String> allowed = read
                    ? Set.of("ADMIN", "DOCTOR", "PHARMACIST")
                    : Set.of("ADMIN", "PHARMACIST");
            return allowed.contains(role);
        }
        return true;   // authenticated users may reach the rest; services refine further
    }
}
