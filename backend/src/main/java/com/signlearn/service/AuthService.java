package com.signlearn.service;

import com.signlearn.config.JWTConfig;
import com.signlearn.dto.AuthResponse;
import com.signlearn.dto.LoginRequest;
import com.signlearn.dto.RegisterRequest;
import com.signlearn.dto.UserSummaryDTO;
import com.signlearn.exception.ConflictException;
import com.signlearn.exception.UnauthorizedException;
import com.signlearn.entity.RefreshToken;
import com.signlearn.entity.User;
import com.signlearn.repository.RefreshTokenRepository;
import com.signlearn.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * AuthService — xử lý toàn bộ logic xác thực.
 *
 * Flow đăng ký:
 *   1. Kiểm tra email chưa tồn tại
 *   2. Hash password bằng BCrypt
 *   3. Tạo và lưu User mới
 *   4. Tạo access token + refresh token
 *   5. Lưu refresh token vào DB
 *   6. Trả về AuthResponse
 *
 * Flow đăng nhập:
 *   1. Dùng AuthenticationManager xác thực email/password
 *   2. Load User từ DB
 *   3. Xoá refresh token cũ (nếu có)
 *   4. Tạo token mới
 *   5. Lưu refresh token mới
 *   6. Trả về AuthResponse
 *
 * Flow refresh token:
 *   1. Validate refresh token (chữ ký + hạn)
 *   2. Tìm token trong DB (kiểm tra chưa bị thu hồi)
 *   3. Tạo access token mới
 *   4. Trả về AuthResponse với access token mới
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository       userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder      passwordEncoder;
    private final JWTConfig            jwtConfig;
    private final AuthenticationManager authenticationManager;

    // ─────────────────────────────────────────────────────────────────────────
    // REGISTER
    // ─────────────────────────────────────────────────────────────────────────

    @Transactional
    public AuthResponse register(RegisterRequest request) {

        // 1. Kiểm tra email đã tồn tại chưa
        if (userRepository.existsByEmail(request.getEmail().toLowerCase().trim())) {
            throw new ConflictException("Email '" + request.getEmail() + "' đã được sử dụng");
        }

        // 2. Tạo User mới
        User user = User.builder()
                .email(request.getEmail().toLowerCase().trim())
                .password(passwordEncoder.encode(request.getPassword()))
                .name(request.getName().trim())
                .build();

        User savedUser = userRepository.save(user);
        log.info("Đã đăng ký user mới: {} (id={})", savedUser.getEmail(), savedUser.getId());

        // 3. Tạo tokens
        return buildAuthResponse(savedUser);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // LOGIN
    // ─────────────────────────────────────────────────────────────────────────

    @Transactional
    public AuthResponse login(LoginRequest request) {

        // 1. Xác thực email/password — ném BadCredentialsException nếu sai
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.getEmail().toLowerCase().trim(),
                            request.getPassword()
                    )
            );
        } catch (BadCredentialsException e) {
            throw new UnauthorizedException("Email hoặc mật khẩu không đúng");
        }

        // 2. Load user (đã xác thực thành công nên chắc chắn tồn tại)
        User user = userRepository.findByEmail(request.getEmail().toLowerCase().trim())
                .orElseThrow(() -> new UnauthorizedException("Tài khoản không tồn tại"));

        // 3. Xoá refresh token cũ để tránh tích luỹ
        refreshTokenRepository.deleteByUser(user);

        // 4. Cập nhật thời gian đăng nhập cuối
        user.setLastLoginAt(LocalDateTime.now());
        userRepository.save(user);

        log.info("User đăng nhập: {} (id={})", user.getEmail(), user.getId());

        // 5. Tạo và trả về tokens
        return buildAuthResponse(user);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // REFRESH TOKEN
    // ─────────────────────────────────────────────────────────────────────────

    @Transactional
    public AuthResponse refreshToken(String refreshTokenValue) {

        // 1. Validate chữ ký và hạn dùng của refresh token
        if (!jwtConfig.isRefreshTokenValid(refreshTokenValue)) {
            throw new UnauthorizedException("Refresh token không hợp lệ hoặc đã hết hạn");
        }

        // 2. Tìm trong database (kiểm tra chưa bị thu hồi qua logout)
        RefreshToken storedToken = refreshTokenRepository
                .findByToken(refreshTokenValue)
                .orElseThrow(() -> new UnauthorizedException("Refresh token không tồn tại hoặc đã bị thu hồi"));

        // 3. Kiểm tra token trong DB chưa hết hạn
        if (storedToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            refreshTokenRepository.delete(storedToken);
            throw new UnauthorizedException("Refresh token đã hết hạn, vui lòng đăng nhập lại");
        }

        User user = storedToken.getUser();

        // 4. Tạo access token mới (giữ nguyên refresh token)
        String newAccessToken = jwtConfig.generateAccessToken(user.getEmail());

        log.debug("Đã tạo access token mới cho user: {}", user.getEmail());

        return AuthResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(refreshTokenValue)     // Giữ nguyên refresh token
                .tokenType("Bearer")
                .user(UserSummaryDTO.from(user))
                .build();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // LOGOUT
    // ─────────────────────────────────────────────────────────────────────────

    @Transactional
    public void logout(String refreshTokenValue) {
        // Xoá refresh token khỏi DB để vô hiệu hoá
        // (Access token vẫn hợp lệ cho đến khi hết hạn — đây là hạn chế của stateless JWT)
        Optional<RefreshToken> token = refreshTokenRepository.findByToken(refreshTokenValue);
        token.ifPresent(t -> {
            log.info("User đăng xuất: {}", t.getUser().getEmail());
            refreshTokenRepository.delete(t);
        });
        // Không ném exception dù token không tồn tại — logout luôn thành công
    }

    // ─────────────────────────────────────────────────────────────────────────
    // PRIVATE HELPERS
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Tạo access token + refresh token, lưu refresh token vào DB, build AuthResponse.
     */
    private AuthResponse buildAuthResponse(User user) {
        String accessToken  = jwtConfig.generateAccessToken(user.getEmail());
        String refreshTokenValue = jwtConfig.generateRefreshToken(user.getEmail());

        // Lưu refresh token vào DB để có thể thu hồi qua logout
        RefreshToken refreshToken = RefreshToken.builder()
                .token(refreshTokenValue)
                .user(user)
                .expiresAt(LocalDateTime.now().plusDays(30))  // 30 ngày
                .build();
        refreshTokenRepository.save(refreshToken);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshTokenValue)
                .tokenType("Bearer")
                .user(UserSummaryDTO.from(user))
                .build();
    }
}