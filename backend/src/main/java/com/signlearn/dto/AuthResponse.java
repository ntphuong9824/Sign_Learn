package com.signlearn.dto;

import com.signlearn.dto.UserSummaryDTO;
import lombok.*;

/**
 * AuthResponse — trả về sau khi đăng ký hoặc đăng nhập thành công.
 *
 * Dùng cho cả 3 endpoints:
 *   POST /api/auth/register  → trả về token mới
 *   POST /api/auth/login     → trả về token mới
 *   POST /api/auth/refresh   → trả về accessToken mới (refreshToken giữ nguyên)
 *
 * JSON trả về:
 * {
 *   "accessToken":  "eyJhbGci...",   // JWT, hết hạn 24h
 *   "refreshToken": "eyJhbGci...",   // JWT, hết hạn 30 ngày
 *   "tokenType":    "Bearer",
 *   "user": {
 *     "id":       "uuid",
 *     "email":    "user@example.com",
 *     "name":     "Nguyễn Văn A",
 *     "level":    "BEGINNER",
 *     "xpPoints": 0
 *   }
 * }
 *
 * Cách dùng phía React:
 *   localStorage.setItem('token', response.data.accessToken)
 *   localStorage.setItem('refreshToken', response.data.refreshToken)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {

    /**
     * JWT access token — đính vào header mọi API call:
     *   Authorization: Bearer <accessToken>
     * Hết hạn sau 24h (cấu hình jwt.expiration trong application.yml).
     */
    private String accessToken;

    /**
     * JWT refresh token — dùng để lấy access token mới khi hết hạn.
     * Gọi POST /api/auth/refresh với token này.
     * Hết hạn sau 30 ngày.
     * Lưu vào localStorage (hoặc HttpOnly cookie cho bảo mật hơn).
     */
    private String refreshToken;

    /**
     * Luôn là "Bearer" — dùng để prefix trong Authorization header.
     */
    @Builder.Default
    private String tokenType = "Bearer";

    /**
     * Thông tin tóm tắt của user vừa đăng nhập.
     * Frontend dùng để hiển thị tên, level, XP ngay sau login
     * mà không cần gọi thêm GET /api/users/me.
     */
    private UserSummaryDTO user;
}