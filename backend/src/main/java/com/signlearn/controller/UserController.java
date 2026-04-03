package com.signlearn.controller;

import com.signlearn.dto.*;
import com.signlearn.entity.User;
import com.signlearn.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * UserController — quản lý thông tin người dùng.
 *
 * Tất cả endpoints yêu cầu JWT (authenticated).
 * User được lấy từ SecurityContext qua @AuthenticationPrincipal.
 *
 * Endpoints:
 *   GET    /api/users/me              — lấy thông tin user hiện tại
 *   PUT    /api/users/me              — cập nhật tên, avatar
 *   PUT    /api/users/me/password     — đổi mật khẩu
 *   GET    /api/users/me/stats        — thống kê: XP, streak, số bài học hoàn thành
 *   DELETE /api/users/me              — xoá tài khoản (soft delete)
 */
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    // ─────────────────────────────────────────────────────────────────────────
    // GET PROFILE
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Lấy thông tin đầy đủ của user đang đăng nhập.
     *
     * Response 200:
     *   {
     *     "success": true,
     *     "data": {
     *       "id": "uuid",
     *       "email": "user@example.com",
     *       "name": "Nguyễn Văn A",
     *       "avatarUrl": "https://...",
     *       "level": "BEGINNER",
     *       "xpPoints": 150,
     *       "streakDays": 5,
     *       "createdAt": "2024-01-15T10:00:00"
     *     }
     *   }
     */
    @GetMapping("/me")
    public ResponseEntity<APIResponse<UserProfileDTO>> getMyProfile(
            @AuthenticationPrincipal User currentUser) {

        UserProfileDTO profile = userService.getProfile(currentUser.getId());
        return ResponseEntity.ok(APIResponse.success(profile));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // UPDATE PROFILE
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Cập nhật tên hiển thị và/hoặc avatar URL.
     *
     * Request body (tất cả fields đều optional):
     *   {
     *     "name": "Tên mới",
     *     "avatarUrl": "https://storage.firebase.com/avatars/user123.jpg"
     *   }
     *
     * Response 200:
     *   { "success": true, "message": "Cập nhật thành công", "data": { UserProfileDTO } }
     */
    @PutMapping("/me")
    public ResponseEntity<APIResponse<UserProfileDTO>> updateProfile(
            @AuthenticationPrincipal User currentUser,
            @Valid @RequestBody UpdateProfileRequest request) {

        UserProfileDTO updated = userService.updateProfile(currentUser.getId(), request);
        return ResponseEntity.ok(APIResponse.success("Cập nhật thành công", updated));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // CHANGE PASSWORD
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Đổi mật khẩu.
     *
     * Request body:
     *   {
     *     "currentPassword": "mật_khẩu_hiện_tại",
     *     "newPassword": "mật_khẩu_mới_min8",
     *     "confirmPassword": "nhập_lại_mật_khẩu_mới"
     *   }
     *
     * Response 200: { "success": true, "message": "Đổi mật khẩu thành công" }
     * Response 400: nếu mật khẩu hiện tại sai hoặc confirm không khớp
     */
    @PutMapping("/me/password")
    public ResponseEntity<APIResponse<Void>> changePassword(
            @AuthenticationPrincipal User currentUser,
            @Valid @RequestBody ChangePasswordRequest request) {

        userService.changePassword(currentUser.getId(), request);
        return ResponseEntity.ok(APIResponse.success("Đổi mật khẩu thành công", null));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // USER STATS
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Lấy thống kê học tập của user.
     *
     * Response 200:
     *   {
     *     "success": true,
     *     "data": {
     *       "xpPoints": 350,
     *       "streakDays": 7,
     *       "level": "BEGINNER",
     *       "totalLessonsCompleted": 12,
     *       "totalTranslations": 45,
     *       "joinedDaysAgo": 30,
     *       "nextLevelXp": 500,
     *       "progressToNextLevel": 70
     *     }
     *   }
     */
    @GetMapping("/me/stats")
    public ResponseEntity<APIResponse<UserStatsDTO>> getMyStats(
            @AuthenticationPrincipal User currentUser) {

        UserStatsDTO stats = userService.getUserStats(currentUser.getId());
        return ResponseEntity.ok(APIResponse.success(stats));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // DELETE ACCOUNT
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Xoá tài khoản (soft delete — đánh dấu isDeleted=true, không xoá khỏi DB).
     *
     * Request body:
     *   { "password": "xác_nhận_mật_khẩu" }
     *
     * Response 200: { "success": true, "message": "Tài khoản đã được xoá" }
     * Response 400: nếu sai mật khẩu xác nhận
     */
    @DeleteMapping("/me")
    public ResponseEntity<APIResponse<Void>> deleteAccount(
            @AuthenticationPrincipal User currentUser,
            @Valid @RequestBody DeleteAccountRequest request) {

        userService.deleteAccount(currentUser.getId(), request.getPassword());
        return ResponseEntity.ok(APIResponse.success("Tài khoản đã được xoá", null));
    }
}