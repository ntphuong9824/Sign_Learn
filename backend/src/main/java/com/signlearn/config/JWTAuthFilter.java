package com.signlearn.config;

import com.signlearn.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * JwtAuthFilter — chạy trước mọi request.
 *
 * Logic:
 *   1. Lấy header "Authorization: Bearer <token>"
 *   2. Validate token bằng JwtConfig
 *   3. Load User từ DB theo email trong token
 *   4. Set Authentication vào SecurityContext
 *
 * Nếu token không có hoặc không hợp lệ → request tiếp tục không có auth
 * (Spring Security sẽ chặn nếu endpoint yêu cầu authenticated).
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class JWTAuthFilter extends OncePerRequestFilter {

    private final JWTConfig        jwtConfig;
    private final UserRepository   userRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        final String authHeader = request.getHeader("Authorization");

        // Không có header Authorization → bỏ qua, để SecurityConfig quyết định
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        final String token = authHeader.substring(7);  // Bỏ "Bearer "

        // Token không hợp lệ → bỏ qua
        if (!jwtConfig.isAccessTokenValid(token)) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            String email = jwtConfig.extractEmail(token);

            // Chỉ xác thực nếu chưa có auth trong context
            if (email != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                UserDetails user = userRepository.findByEmail(email).orElse(null);

                if (user != null && user.isEnabled()) {
                    UsernamePasswordAuthenticationToken authToken =
                            new UsernamePasswordAuthenticationToken(
                                    user, null, user.getAuthorities()
                            );
                    authToken.setDetails(
                            new WebAuthenticationDetailsSource().buildDetails(request)
                    );
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                }
            }
        } catch (Exception e) {
            log.debug("Không thể xác thực JWT: {}", e.getMessage());
        }

        filterChain.doFilter(request, response);
    }
}


