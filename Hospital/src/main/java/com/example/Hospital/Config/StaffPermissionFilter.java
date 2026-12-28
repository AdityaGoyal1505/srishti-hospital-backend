package com.example.Hospital.Config;

import com.example.Hospital.model.enums.StaffPermission;
import com.example.Hospital.model.enums.UserRole;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class StaffPermissionFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            filterChain.doFilter(request, response);
            return;
        }

        if (!hasRole(auth, UserRole.SUB_ADMIN.name())) {
            filterChain.doFilter(request, response);
            return;
        }

        String path = request.getRequestURI();
        if (path.startsWith("/api/notifications/broadcast")) {
            if (!hasPermission(auth, StaffPermission.NOTIFICATIONS)) {
                response.sendError(
                        HttpServletResponse.SC_FORBIDDEN,
                        "Missing staff permission: NOTIFICATIONS");
                return;
            }
            filterChain.doFilter(request, response);
            return;
        }
        if (path.startsWith("/api/users/me")
                || path.startsWith("/api/notifications")
                || path.startsWith("/api/devices")
                || path.startsWith("/api/auth/")) {
            filterChain.doFilter(request, response);
            return;
        }

        Optional<StaffPermission> required = requiredPermission(path);
        if (required.isEmpty()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Sub-admin access not granted for this area");
            return;
        }

        if (!hasPermission(auth, required.get())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Missing staff permission: " + required.get());
            return;
        }

        filterChain.doFilter(request, response);
    }

    private static Optional<StaffPermission> requiredPermission(String path) {
        if (path.startsWith("/api/admin/")) {
            return Optional.empty();
        }
        if (path.startsWith("/api/appointments")) {
            return Optional.of(StaffPermission.BOOKINGS);
        }
        if (path.startsWith("/api/package-enquiries")
                || path.startsWith("/api/home-nursing-requests")) {
            return Optional.of(StaffPermission.BOOKINGS);
        }
        if (path.startsWith("/api/patients")
                || path.startsWith("/api/visit-notes")
                || path.startsWith("/api/documents")) {
            return Optional.of(StaffPermission.PATIENTS);
        }
        if (path.startsWith("/api/medicine-orders")) {
            return Optional.of(StaffPermission.ORDERS);
        }
        if (path.startsWith("/api/doctor-schedules")) {
            return Optional.of(StaffPermission.SCHEDULES);
        }
        if (path.startsWith("/api/enquiries")) {
            return Optional.of(StaffPermission.ENQUIRIES);
        }
        if (path.startsWith("/api/feedback")) {
            return Optional.of(StaffPermission.FEEDBACK);
        }
        if (path.startsWith("/api/medicines")
                || path.startsWith("/api/faqs")
                || path.startsWith("/api/packages")
                || path.startsWith("/api/hospital-services")
                || path.startsWith("/api/home-nursing-services")
                || path.startsWith("/api/departments")) {
            return Optional.of(StaffPermission.CATALOGUE);
        }
        return Optional.empty();
    }

    private static boolean hasRole(Authentication auth, String role) {
        String authority = "ROLE_" + role;
        return auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(authority::equals);
    }

    private static boolean hasPermission(Authentication auth, StaffPermission permission) {
        String needed = "PERM_" + permission.name();
        return auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(needed::equals);
    }
}