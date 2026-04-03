package com.signlearn.entity.enums;

import com.fasterxml.jackson.annotation.JsonValue;

/**
 * UserLevel — cấp độ học tập dựa trên XP tích luỹ.
 *
 * Mỗi level chứa:
 *   - minXp               : XP tối thiểu để đạt level này
 *   - displayName         : Tên hiển thị tiếng Việt cho UI
 *   - description         : Mô tả ngắn (tooltip, profile)
 *   - badgeEmoji          : Icon hiển thị kèm tên level
 *   - xpRewardBonusPercent: % bonus XP khi hoàn thành bài học
 *
 * XP thresholds:
 * ┌──────────────┬──────────┬────────────────────────────────────┐
 * │ Level        │  Min XP  │  Mô tả                             │
 * ├──────────────┼──────────┼────────────────────────────────────┤
 * │ BEGINNER     │       0  │  Mới bắt đầu học ký hiệu           │
 * │ ELEMENTARY   │     500  │  Biết các ký hiệu cơ bản           │
 * │ INTERMEDIATE │   1 500  │  Giao tiếp đơn giản được           │
 * │ ADVANCED     │   3 000  │  Hiểu hầu hết tình huống           │
 * │ FLUENT       │   6 000  │  Thành thạo, giao tiếp lưu loát    │
 * └──────────────┴──────────┴────────────────────────────────────┘
 */
public enum UserLevel {

    BEGINNER(   0,    "Người mới",  "Đang bắt đầu hành trình học ký hiệu",               "🌱",  0),
    ELEMENTARY( 500,  "Cơ bản",     "Đã nắm được các ký hiệu giao tiếp hằng ngày",        "📖",  5),
    INTERMEDIATE(1_500,"Trung cấp", "Giao tiếp được trong các tình huống thông thường",   "💬", 10),
    ADVANCED(   3_000,"Nâng cao",   "Hiểu và dùng thành thạo phần lớn ký hiệu",           "🎯", 15),
    FLUENT(     6_000,"Thành thạo", "Lưu loát như người dùng ngôn ngữ ký hiệu bản địa",  "🏆", 20);

    private final int    minXp;
    private final String displayName;
    private final String description;
    private final String badgeEmoji;
    private final int    xpRewardBonusPercent;

    UserLevel(int minXp, String displayName, String description,
              String badgeEmoji, int xpRewardBonusPercent) {
        this.minXp                = minXp;
        this.displayName          = displayName;
        this.description          = description;
        this.badgeEmoji           = badgeEmoji;
        this.xpRewardBonusPercent = xpRewardBonusPercent;
    }

    public int    getMinXp()                { return minXp; }
    public String getDisplayName()          { return displayName; }
    public String getDescription()          { return description; }
    public String getBadgeEmoji()           { return badgeEmoji; }
    public int    getXpRewardBonusPercent() { return xpRewardBonusPercent; }

    /** Serialize thành tên enum (không phải ordinal) khi chuyển sang JSON */
    @JsonValue
    public String getValue() { return this.name(); }

    // -------------------------------------------------------------------------
    // Static factory
    // -------------------------------------------------------------------------

    /**
     * Tính level dựa trên XP.
     * Duyệt từ level cao xuống, trả về level đầu tiên có minXp <= xp.
     *
     * UserLevel.fromXp(0)      → BEGINNER
     * UserLevel.fromXp(499)    → BEGINNER
     * UserLevel.fromXp(500)    → ELEMENTARY
     * UserLevel.fromXp(2_999)  → INTERMEDIATE
     * UserLevel.fromXp(6_000)  → FLUENT
     * UserLevel.fromXp(99_999) → FLUENT
     */
    public static UserLevel fromXp(int xp) {
        UserLevel[] levels = values();
        for (int i = levels.length - 1; i >= 0; i--) {
            if (xp >= levels[i].minXp) return levels[i];
        }
        return BEGINNER;
    }

    // -------------------------------------------------------------------------
    // Kiểm tra level
    // -------------------------------------------------------------------------

    /** Đây có phải level cao nhất không? */
    public boolean isMaxLevel() {
        UserLevel[] all = values();
        return this == all[all.length - 1];
    }

    /** Level tiếp theo, hoặc chính nó nếu đã là max. */
    public UserLevel next() {
        UserLevel[] all = values();
        int nextOrd = this.ordinal() + 1;
        return nextOrd < all.length ? all[nextOrd] : this;
    }

    // -------------------------------------------------------------------------
    // Tính tiến trình XP
    // -------------------------------------------------------------------------

    /**
     * XP tối thiểu của level tiếp theo.
     * Trả về minXp của chính nó nếu đã max.
     *
     * BEGINNER.getNextLevelXp()      → 500
     * INTERMEDIATE.getNextLevelXp()  → 3000
     * FLUENT.getNextLevelXp()        → 6000
     */
    public int getNextLevelXp() {
        return isMaxLevel() ? this.minXp : next().minXp;
    }

    /**
     * Phần trăm tiến trình đến level tiếp theo (0–100).
     *
     * Ví dụ: ELEMENTARY (500–1499 XP), user có 800 XP:
     *   xpInLevel  = 800  - 500  = 300
     *   xpForLevel = 1500 - 500  = 1000
     *   percent    = 300 / 1000  = 30%
     */
    public int progressPercent(int currentXp) {
        if (isMaxLevel()) return 100;
        int xpInLevel  = Math.max(0, currentXp - this.minXp);
        int xpForLevel = next().minXp - this.minXp;
        if (xpForLevel <= 0) return 100;
        return Math.min(100, (int) (xpInLevel * 100.0 / xpForLevel));
    }

    /**
     * XP còn thiếu để lên level tiếp theo.
     *
     * ELEMENTARY.xpToNextLevel(800)  → 700
     * FLUENT.xpToNextLevel(9999)     → 0  (max level)
     */
    public int xpToNextLevel(int currentXp) {
        if (isMaxLevel()) return 0;
        return Math.max(0, getNextLevelXp() - currentXp);
    }

    /**
     * Tính XP thực tế sau khi áp dụng bonus của level.
     *
     * BEGINNER.applyBonus(100)  → 100  (0% bonus)
     * ADVANCED.applyBonus(100)  → 115  (+15%)
     * FLUENT.applyBonus(100)    → 120  (+20%)
     */
    public int applyBonus(int baseXp) {
        return baseXp + (baseXp * xpRewardBonusPercent / 100);
    }

    // -------------------------------------------------------------------------
    // Display
    // -------------------------------------------------------------------------

    /** "💬 Trung cấp" — dùng cho UI tooltip, notification */
    public String toDisplayString() {
        return badgeEmoji + " " + displayName;
    }

    @Override
    public String toString() {
        return name() + "(" + minXp + "xp)";
    }
}