package com.signlearn.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * UpdateProfileRequest — body của PUT /api/users/me.
 *
 * Tất cả fields đều optional (null = không cập nhật field đó).
 * UserService.updateProfile() chỉ cập nhật field nào non-null.
 *
 * Ví dụ chỉ đổi tên (không đổi avatar):
 * {
 *   "name": "Tên mới"
 * }
 *
 * Ví dụ xoá avatar (đặt về null):
 * {
 *   "avatarUrl": ""
 * }
 *
 * Ví dụ cập nhật cả hai:
 * {
 *   "name":      "Nguyễn Văn B",
 *   "avatarUrl": "https://storage.firebase.com/avatars/abc.jpg"
 * }
 */
@Data
public class UpdateProfileRequest {

    /**
     * Tên hiển thị mới.
     * null hoặc không gửi → giữ nguyên tên cũ.
     * Chuỗi rỗng → lỗi validation (tên không được trống).
     */
    @Size(min = 2, max = 50, message = "Tên phải từ 2 đến 50 ký tự")
    private String name;

    /**
     * URL ảnh đại diện mới từ Firebase Storage.
     * null → giữ nguyên avatar cũ.
     * Chuỗi rỗng "" → xoá avatar (set về null trong DB).
     *
     * Validation: chỉ cho phép https:// hoặc chuỗi rỗng.
     * Không cho phép http:// để tránh mixed content.
     */
    @Size(max = 500, message = "URL avatar tối đa 500 ký tự")
    @Pattern(
            regexp = "^$|^https://.*",
            message = "Avatar URL phải bắt đầu bằng https:// hoặc để trống để xoá"
    )
    private String avatarUrl;
}