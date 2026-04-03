package com.signlearn.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * RefreshTokenRequest — dùng cho cả 2 endpoints:
 *
 *   POST /api/auth/refresh — lấy access token mới
 *   POST /api/auth/logout  — vô hiệu hoá refresh token
 *
 * Ví dụ request body:
 * {
 *   "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
 * }
 *
 * Lưu ý: Refresh token được lưu trong bảng refresh_tokens của DB.
 * Khi logout, token bị xoá khỏi DB → không thể dùng để refresh nữa.
 * Access token vẫn còn hiệu lực cho đến khi hết hạn (stateless JWT).
 */
@Data
public class RefreshTokenRequest {

    @NotBlank(message = "Refresh token không được để trống")
    private String refreshToken;
}