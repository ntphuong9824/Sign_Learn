package com.signlearn.entity.enums;

import com.fasterxml.jackson.annotation.JsonValue;

/**
 * TranslationType — loại yêu cầu dịch thuật.
 *
 * Phân loại theo chiều dịch:
 *
 *   TEXT_TO_POSE  — Spoken → Signed
 *     Input : Văn bản hoặc giọng nói (tiếng Anh, tiếng Việt...)
 *     Output: Chuỗi pose animation (JSON) để render skeleton ký hiệu
 *     Dùng  : Trang dịch chính (TextToSign.tsx)
 *
 *   VIDEO_TO_TEXT — Signed → Spoken
 *     Input : File video ký hiệu hoặc frame từ camera realtime
 *     Output: Văn bản ngôn ngữ nói
 *     Dùng  : Trang dịch ngược (SignToText.tsx)
 *
 * Lưu trong bảng translation_history để:
 *   - Hiển thị lịch sử dịch của user
 *   - Phân tích tính năng nào được dùng nhiều hơn
 *   - Tính thống kê trong UserStatsDTO
 */
public enum TranslationType {

    /**
     * Text / giọng nói → pose animation (ký hiệu).
     *
     * Pipeline:
     *   Text → text_to_gloss_to_pose (spoken-to-signed-translation)
     *        → .pose file → JSON
     *        → PosePlayer render animation
     */
    TEXT_TO_POSE(
            "Text → Ký hiệu",
            "Dịch văn bản hoặc giọng nói sang ngôn ngữ ký hiệu",
            "✍️"
    ),

    /**
     * Video ký hiệu / camera → văn bản nói.
     *
     * Pipeline:
     *   Video → video_to_pose (MediaPipe)
     *         → pose sequence
     *         → signwriting_to_text
     *         → spoken language text
     */
    VIDEO_TO_TEXT(
            "Ký hiệu → Text",
            "Nhận dạng ký hiệu từ video hoặc camera và chuyển sang văn bản",
            "📹"
    );

    // -------------------------------------------------------------------------

    private final String displayName;
    private final String description;
    private final String icon;

    TranslationType(String displayName, String description, String icon) {
        this.displayName = displayName;
        this.description = description;
        this.icon        = icon;
    }

    public String getDisplayName() { return displayName; }
    public String getDescription() { return description; }
    public String getIcon()        { return icon; }

    /** Serialize thành tên enum khi chuyển sang JSON */
    @JsonValue
    public String getValue() { return this.name(); }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    /** Kiểm tra đây có phải loại dịch text không */
    public boolean isTextBased() {
        return this == TEXT_TO_POSE;
    }

    /** Kiểm tra đây có phải loại dịch video không */
    public boolean isVideoBased() {
        return this == VIDEO_TO_TEXT;
    }

    /** "✍️ Text → Ký hiệu" */
    public String toDisplayString() {
        return icon + " " + displayName;
    }
}