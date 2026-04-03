package com.signlearn.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

/**
 * RegisterRequest — dữ liệu đăng ký tài khoản mới.
 *
 * Validation chạy tự động nhờ @Valid trong AuthController.
 * Nếu vi phạm → GlobalExceptionHandler trả 400 với map lỗi chi tiết.
 *
 * Ví dụ request body:
 * {
 *   "email":    "user@example.com",
 *   "password": "matkhau123",
 *   "name":     "Nguyễn Văn A"
 * }
 */
@Data
public class RegisterRequest {

    /**
     * Email dùng làm username để đăng nhập.
     * Sẽ được lowercase + trim trước khi lưu vào DB.
     */
    @NotBlank(message = "Email không được để trống")
    @Email(message = "Email không đúng định dạng")
    @Size(max = 255, message = "Email tối đa 255 ký tự")
    private String email;

    /**
     * Mật khẩu plain text — sẽ được hash bằng BCrypt (strength=12) trước khi lưu.
     * Không bao giờ lưu plain text vào DB.
     */
    @NotBlank(message = "Mật khẩu không được để trống")
    @Size(min = 8, max = 100, message = "Mật khẩu phải từ 8 đến 100 ký tự")
    private String password;

    /**
     * Tên hiển thị — dùng trong UI, notification, leaderboard.
     * Sẽ được trim trước khi lưu.
     */
    @NotBlank(message = "Tên không được để trống")
    @Size(min = 2, max = 50, message = "Tên phải từ 2 đến 50 ký tự")
    private String name;
}