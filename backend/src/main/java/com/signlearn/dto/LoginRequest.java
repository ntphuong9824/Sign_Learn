package com.signlearn.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

/**
 * LoginRequest — dữ liệu đăng nhập.
 *
 * Ví dụ request body:
 * {
 *   "email":    "user@example.com",
 *   "password": "matkhau123"
 * }
 *
 * Xử lý trong AuthService.login():
 *   1. AuthenticationManager xác thực email + password
 *   2. Nếu đúng → tạo access token + refresh token
 *   3. Nếu sai  → ném UnauthorizedException → HTTP 401
 */
@Data
public class LoginRequest {

    @NotBlank(message = "Email không được để trống")
    @Email(message = "Email không đúng định dạng")
    private String email;

    /**
     * Plain text password — AuthenticationManager sẽ so sánh
     * với BCrypt hash trong DB. Không cần validate độ dài ở đây
     * vì chỉ cần khớp với hash, không tạo mới.
     */
    @NotBlank(message = "Mật khẩu không được để trống")
    private String password;
}