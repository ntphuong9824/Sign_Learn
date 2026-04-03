package com.signlearn.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

/**
 * TextToPoseRequest — body của POST /api/translate/text-to-pose.
 *
 * Ví dụ request body tối giản (dùng default):
 * {
 *   "text": "Hello world"
 * }
 *
 * Ví dụ request body đầy đủ:
 * {
 *   "text":       "Hello world",
 *   "spokenLang": "en",
 *   "signedLang": "ase"
 * }
 *
 * Ngôn ngữ ký hiệu (signedLang) được hỗ trợ:
 *   ase — American Sign Language          (có lexicon đầy đủ)
 *   bfi — British Sign Language           (có lexicon đầy đủ)
 *   sgg — Swiss German Sign Language      (có lexicon đầy đủ)
 *   ssr — Swiss French Sign Language      (lexicon cơ bản)
 *   slf — Swiss Italian Sign Language     (lexicon cơ bản)
 *
 * Mã ngôn ngữ nói (spokenLang) theo chuẩn IANA 2-3 ký tự:
 *   en — English, de — German, fr — French, it — Italian...
 */
@Data
public class TextToPoseRequest {

    /**
     * Văn bản cần dịch sang ký hiệu.
     * Tối đa 200 ký tự — giới hạn bởi khả năng xử lý của AI pipeline.
     * Câu dài hơn nên tách thành nhiều request nhỏ.
     */
    @NotBlank(message = "Text không được để trống")
    @Size(min = 1, max = 200, message = "Text phải từ 1 đến 200 ký tự")
    private String text;

    /**
     * Mã ngôn ngữ nói đầu vào theo chuẩn IANA (2-3 ký tự thường).
     * Mặc định: "en" (English).
     */
    @Pattern(
            regexp = "^[a-z]{2,3}$",
            message = "Mã ngôn ngữ nói không hợp lệ — dùng 2-3 ký tự thường, ví dụ: en, de, fr"
    )
    private String spokenLang = "en";

    /**
     * Mã ngôn ngữ ký hiệu đầu ra (2-5 ký tự thường).
     * Mặc định: "ase" (American Sign Language).
     * Xem danh sách hỗ trợ ở Javadoc class.
     */
    @Pattern(
            regexp = "^[a-z]{2,5}$",
            message = "Mã ngôn ngữ ký hiệu không hợp lệ — ví dụ: ase, bfi, sgg"
    )
    private String signedLang = "ase";
}