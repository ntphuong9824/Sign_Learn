package com.signlearn.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * ChangePasswordRequest — body của PUT /api/users/me/password.
 *
 * Yêu cầu xác nhận mật khẩu hiện tại trước khi đổi — bảo vệ
 * trường hợp ai đó lấy được token nhưng không biết mật khẩu.
 *
 * Ví dụ request body:
 * {
 *   "currentPassword": "matkhaucu123",
 *   "newPassword":     "matkhaumoi456",
 *   "confirmPassword": "matkhaumoi456"
 * }
 *
 * Các validation ở service layer (không ở đây):
 *   - currentPassword phải khớp với hash trong DB
 *   - newPassword phải khác currentPassword
 *   - newPassword == confirmPassword
 */
@Data
public class ChangePasswordRequest {

    /**
     * Mật khẩu hiện tại để xác nhận danh tính.
     * AuthService so sánh với BCrypt hash trong DB.
     */
    @NotBlank(message = "Mật khẩu hiện tại không được để trống")
    private String currentPassword;

    /**
     * Mật khẩu mới — sẽ được BCrypt hash trước khi lưu.
     * Tối thiểu 8 ký tự theo best practice bảo mật.
     */
    @NotBlank(message = "Mật khẩu mới không được để trống")
    @Size(min = 8, max = 100, message = "Mật khẩu mới phải từ 8 đến 100 ký tự")
    private String newPassword;

    /**
     * Nhập lại mật khẩu mới để tránh nhập nhầm.
     * So sánh với newPassword trong UserService.changePassword().
     */
    @NotBlank(message = "Xác nhận mật khẩu không được để trống")
    private String confirmPassword;
}