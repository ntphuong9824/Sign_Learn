package com.signlearn.dto;

import com.signlearn.entity.User;
import com.signlearn.entity.enums.UserLevel;
import lombok.*;

import java.time.LocalDateTime;

/**
 * UserProfileDTO — thông tin đầy đủ của user, trả về từ GET /api/users/me.
 *
 * JSON trả về:
 * {
 *   "id":          "550e8400-e29b-41d4-a716-446655440000",
 *   "email":       "user@example.com",
 *   "name":        "Nguyễn Văn A",
 *   "avatarUrl":   "https://storage.firebase.com/avatars/user123.jpg",
 *   "level":       "INTERMEDIATE",
 *   "levelDisplay":"💬 Trung cấp",
 *   "xpPoints":    1750,
 *   "streakDays":  7,
 *   "createdAt":   "2024-01-15T10:00:00"
 * }
 *
 * Khác với UserSummaryDTO (dùng trong AuthResponse):
 *   - UserSummaryDTO: ít field hơn, dùng sau login/register
 *   - UserProfileDTO: đầy đủ hơn, dùng trong trang Profile
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileDTO {

    private String id;

    private String email;

    /** Tên hiển thị — có thể thay đổi qua PUT /api/users/me */
    private String name;

    /** URL ảnh đại diện từ Firebase Storage, null nếu chưa đặt */
    private String avatarUrl;

    /**
     * Tên enum của level: "BEGINNER", "ELEMENTARY", "INTERMEDIATE", "ADVANCED", "FLUENT"
     * Dùng cho logic ở frontend (so sánh, điều kiện hiển thị).
     */
    private String level;

    /**
     * Tên hiển thị tiếng Việt kèm emoji: "💬 Trung cấp"
     * Dùng trực tiếp trong UI.
     */
    private String levelDisplay;

    /** XP tích luỹ hiện tại */
    private Integer xpPoints;

    /** Số ngày học liên tiếp (streak) */
    private Integer streakDays;

    /** Thời điểm tạo tài khoản */
    private LocalDateTime createdAt;

    // ── Static factory ──────────────────────────────────────────────────────

    /**
     * Chuyển User entity sang DTO.
     * Tự điền levelDisplay từ UserLevel enum.
     */
    public static UserProfileDTO from(User user) {
        UserLevel userLevel = user.getLevel();
        return UserProfileDTO.builder()
                .id(user.getId())
                .email(user.getEmail())
                .name(user.getName())
                .avatarUrl(user.getAvatarUrl())
                .level(userLevel.name())
                .levelDisplay(userLevel.toDisplayString())   // "💬 Trung cấp"
                .xpPoints(user.getXpPoints())
                .streakDays(user.getStreakDays())
                .createdAt(user.getCreatedAt())
                .build();
    }
}