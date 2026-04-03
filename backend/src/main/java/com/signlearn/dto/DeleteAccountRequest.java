package com.signlearn.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * DeleteAccountRequest — body của DELETE /api/users/me.
 *
 * Request body:
 * {
 *   "password": "xác_nhận_mật_khẩu"
 * }
 */
@Data
public class DeleteAccountRequest {

    @NotBlank(message = "Mật khẩu xác nhận không được để trống")
    private String password;
}

