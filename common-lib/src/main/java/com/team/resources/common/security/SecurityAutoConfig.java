package com.team.resources.common.security;

import com.google.auth.oauth2.AccessToken;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import feign.RequestInterceptor;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.List;

@AutoConfiguration
@ConditionalOnProperty(name = "security.enabled", havingValue = "true")
public class SecurityAutoConfig {

    @Bean
    public OncePerRequestFilter authFilter(@Value("${FIREBASE_PROJECT_ID:resources-platform-dev}") String projectId) {
        var app = FirebaseApp.initializeApp(FirebaseOptions.builder()
                .setProjectId(projectId)
                .setCredentials(GoogleCredentials.create(new AccessToken("owner", null)))
                .build(), "auth");
        var auth = FirebaseAuth.getInstance(app);

        return new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
                    throws ServletException, IOException {
                if (req.getRequestURI().startsWith("/actuator")) {
                    chain.doFilter(req, res);
                    return;
                }
                String header = req.getHeader("Authorization");
                if (header == null || !header.startsWith("Bearer ")) {
                    res.setStatus(401);
                    return;
                }
                Object role;
                try {
                    role = auth.verifyIdToken(header.substring(7)).getClaims().get("role");
                } catch (FirebaseAuthException | IllegalArgumentException e) {
                    res.setStatus(401);
                    return;
                }
                if (!allowed(String.valueOf(role), req.getMethod(), req.getRequestURI())) {
                    res.setStatus(403);
                    return;
                }
                chain.doFilter(req, res);
            }
        };
    }

    static boolean allowed(String role, String method, String path) {
        if (role.equals("ADMIN")) return true;
        if (!List.of("MANAGER", "COLLABORATOR").contains(role)) return false;
        boolean manager = role.equals("MANAGER");
        if (path.startsWith("/api/reports")) return manager;
        if (method.equals("GET") || path.startsWith("/api/notifications")) return true;
        return manager && (path.startsWith("/api/allocations") || path.startsWith("/api/equipments"));
    }

    @Bean
    public RequestInterceptor tokenForwarder() {
        return template -> {
            if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes a) {
                String header = a.getRequest().getHeader("Authorization");
                if (header != null) template.header("Authorization", header);
            }
        };
    }
}