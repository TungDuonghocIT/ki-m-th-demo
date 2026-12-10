package com.bookshop.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Enforces session-based authentication on /order/** and ADMIN authorization on /admin/**.
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String uri = request.getRequestURI();
        HttpSession session = request.getSession(false);

        if (uri.startsWith("/admin")) {
            if (!isAdmin(session)) {
                response.sendRedirect("/auth/login");
                return false;
            }
            return true;
        }

        if (uri.startsWith("/order")) {
            if (session == null || session.getAttribute("loggedUser") == null) {
                response.sendRedirect("/auth/login");
                return false;
            }
            return true;
        }

        return true;
    }

    public static boolean isAdmin(HttpSession session) {
        if (session == null) {
            return false;
        }
        Object loggedUser = session.getAttribute("loggedUser");
        Object userRole = session.getAttribute("userRole");
        return loggedUser != null && "ADMIN".equals(userRole);
    }
}
