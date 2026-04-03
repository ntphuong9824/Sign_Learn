package com.signlearn.controller;

import com.signlearn.auth.dto.*;
import com.signlearn.common.ApiResponse;
import com.signlearn.dto.APIResponse;
import com.signlearn.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * AuthController — xử lý đăng ký, đăng nhập, refresh token, đăng xuất.
 *
 * Endpoints:
 *   POST /api/auth/register  — đăng ký tài khoản mới
 *   POST /api/auth/login     — đăng nhập, nhận access token + refresh token
 *   POST /api/auth/refresh   — lấy access token mới bằng refresh token
 *   POST /api/auth/logout    — vô hiệu hoá refresh token
 *
 * Tất cả endpoints này KHÔNG yêu cầu xác thực (permit all trong SecurityConfig).
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    // ─────────────────────────────────────────────────────────────────────────
    // REGISTER
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Đăng ký tài khoản mới.
     *
     * Request body:
     *   {
     *     "email": "user@example.com",
     *     "password": "min8chars",
     *     "name": "Nguyễn Văn A"
     *   }
     *
     * Response 201:
     *   {
     *     "success": true,
     *     "message": "Đăng ký thành công",
     *     "data": {
     *       "accessToken": "eyJ...",
     *       "refreshToken": "eyJ...",
     *       "tokenType": "Bearer",
     *       "user": { "id", "email", "name", "level", "xpPoints" }
     *     }
     *   }
     *
     * Response 409 nếu email đã tồn tại.
     */
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponse>> register(
            @Valid @RequestBody RegisterRequest request) {

        AuthResponse authResponse = authService.register(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(APIResponse.success("Đăng ký thành công", authResponse));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // LOGIN
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Đăng nhập.
     *
     * Request body:
     *   {
     *     "email": "user@example.com",
     *     "password": "yourpassword"
     *   }
     *
     * Response 200:
     *   {
     *     "success": true,
     *     "data": {
     *       "accessToken": "eyJ...",
     *       "refreshToken": "eyJ...",
     *       "tokenType": "Bearer",
     *       "user": { ... }
     *     }
     *   }
     *
     * Response 401 nếu sai email/password.
     */
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @Valid @RequestBody LoginRequest request) {

        AuthResponse authResponse = authService.login(request);
        return ResponseEntity.ok(APIResponse.success("Đăng nhập thành công", authResponse));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // REFRESH TOKEN
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Lấy access token mới khi hết hạn.
     * Access token mặc định hết hạn sau 24h, refresh token sau 30 ngày.
     *
     * Request body:
     *   { "refreshToken": "eyJ..." }
     *
     * Response 200:
     *   {
     *     "success": true,
     *     "data": {
     *       "accessToken": "eyJ... (mới)",
     *       "refreshToken": "eyJ... (giữ nguyên)",
     *       "tokenType": "Bearer",
     *       "user": { ... }
     *     }
     *   }
     *
     * Response 401 nếu refresh token không hợp lệ hoặc hết hạn.
     */
    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(
            @Valid @RequestBody RefreshTokenRequest request) {

        AuthResponse authResponse = authService.refreshToken(request.getRefreshToken());
        return ResponseEntity.ok(APIResponse.success("Token đã được làm mới", authResponse));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // LOGOUT
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Đăng xuất — vô hiệu hoá refresh token trong database.
     * Access token vẫn hợp lệ cho đến khi hết hạn (stateless JWT).
     *
     * Request body:
     *   { "refreshToken": "eyJ..." }
     *
     * Response 200:
     *   { "success": true, "message": "Đăng xuất thành công" }
     */
    @PostMapping("/logout")
    public ResponseEntity<APIResponse<Void>> logout(
            @Valid @RequestBody RefreshTokenRequest request) {

        authService.logout(request.getRefreshToken());
        return ResponseEntity.ok(APIResponse.success("Đăng xuất thành công", null));
    }
}