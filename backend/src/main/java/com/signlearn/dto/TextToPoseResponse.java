package com.signlearn.dto;

import lombok.*;

import java.util.Map;

/**
 * TextToPoseResponse — kết quả dịch text → pose animation.
 *
 * Trả về từ POST /api/translate/text-to-pose.
 *
 * Cấu trúc JSON đầy đủ:
 * {
 *   "poseData": {
 *     "fps": 24.0,
 *     "width": 640,
 *     "height": 480,
 *     "total_frames": 120,
 *     "frames": [
 *       {
 *         "keypoints": [[0.5, 0.3, 0.0], [0.48, 0.35, 0.01], ...],
 *         "confidence": [0.99, 0.98, ...]
 *       },
 *       ...
 *     ],
 *     "components": [
 *       {
 *         "name": "POSE_LANDMARKS",
 *         "points": ["nose", "left_eye", ...],
 *         "limbs": [[0,1], [1,2], ...],
 *         "colors": [[0, 255, 136], ...]
 *       },
 *       { "name": "LEFT_HAND_LANDMARKS",  ... },
 *       { "name": "RIGHT_HAND_LANDMARKS", ... }
 *     ]
 *   },
 *   "fromCache":    true,
 *   "spokenLang":   "en",
 *   "signedLang":   "ase",
 *   "originalText": "Hello world"
 * }
 *
 * Cách React dùng poseData:
 *   - fps:        Tốc độ animation (frame/giây)
 *   - frames:     Mảng keypoints theo từng frame — vẽ lên Canvas
 *   - components: Metadata kết nối giữa các điểm (limbs) và màu sắc
 *
 * Keypoint format: [x, y, z] — normalised 0.0–1.0 (nhân với width/height để ra pixel)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TextToPoseResponse {

    /**
     * Toàn bộ dữ liệu pose từ AI service.
     * Map<String, Object> vì cấu trúc JSON phức tạp và nested —
     * React tự deserialize theo kiểu nó cần.
     *
     * Keys chính: "fps", "width", "height", "total_frames", "frames", "components"
     */
    private Map<String, Object> poseData;

    /**
     * true  → kết quả lấy từ cache PostgreSQL (nhanh, ~5ms)
     * false → gọi AI service mới (chậm hơn, 1–30s tùy cold start)
     *
     * Frontend dùng để hiển thị badge "cached" trong UI.
     */
    private boolean fromCache;

    /**
     * Mã ngôn ngữ nói đầu vào đã dùng (echo lại để frontend biết).
     * Ví dụ: "en"
     */
    private String spokenLang;

    /**
     * Mã ngôn ngữ ký hiệu đầu ra đã dùng.
     * Ví dụ: "ase" (American Sign Language)
     */
    private String signedLang;

    /**
     * Text gốc đã dịch — echo lại để frontend hiển thị
     * song song với animation (subtitle).
     */
    private String originalText;
}