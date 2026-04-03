package com.signlearn.dto;

import lombok.*;

/**
 * UserStatsDTO — thống kê học tập của user.
 * Trả về từ GET /api/users/me/stats.
 *
 * JSON trả về:
 * {
 *   "xpPoints":            1750,
 *   "streakDays":          7,
 *   "level":               "INTERMEDIATE",
 *   "levelDisplay":        "💬 Trung cấp",
 *   "totalTranslations":   45,
 *   "joinedDaysAgo":       30,
 *   "nextLevelXp":         3000,
 *   "xpToNextLevel":       1250,
 *   "progressToNextLevel": 50
 * }
 *
 * Dùng trong:
 *   - Trang Profile: hiển thị thanh tiến trình XP
 *   - Màn hình Home: "Bạn cần thêm 1250 XP để lên Nâng cao"
 *   - Streak counter: "🔥 7 ngày liên tiếp"
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserStatsDTO {

    /** Tổng XP đã tích luỹ */
    private Integer xpPoints;

    /** Số ngày học liên tiếp hiện tại */
    private Integer streakDays;

    /**
     * Tên enum level: "BEGINNER", "ELEMENTARY", "INTERMEDIATE", "ADVANCED", "FLUENT"
     * Dùng cho logic frontend.
     */
    private String level;

    /**
     * Tên hiển thị tiếng Việt kèm emoji: "💬 Trung cấp"
     * Dùng trực tiếp trong UI.
     */
    private String levelDisplay;

    /** Tổng số lượt dịch đã thực hiện (TEXT_TO_POSE + VIDEO_TO_TEXT) */
    private Long totalTranslations;

    /** Số ngày kể từ khi tạo tài khoản */
    private Integer joinedDaysAgo;

    /**
     * XP tối thiểu của level tiếp theo.
     * Dùng để hiển thị "X / nextLevelXp XP" trong progress bar.
     * Ví dụ: 1750 / 3000 XP
     */
    private Integer nextLevelXp;

    /**
     * XP còn thiếu để lên level tiếp theo.
     * = nextLevelXp - xpPoints (luôn >= 0)
     * Ví dụ: 3000 - 1750 = 1250
     * Dùng cho message: "Cần thêm 1.250 XP để lên Nâng cao"
     */
    private Integer xpToNextLevel;

    /**
     * Phần trăm tiến trình từ level hiện tại đến level tiếp theo (0–100).
     * Dùng để render progress bar width.
     * Ví dụ: 50 → thanh bar 50% đầy
     */
    private Integer progressToNextLevel;
}