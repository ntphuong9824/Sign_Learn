package com.signlearn.dto;

import lombok.*;

/**
 * VideoToTextResponse — kết quả dịch video ký hiệu sang text.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VideoToTextResponse {

    private String text;
    private double confidence;
    private String spokenLang;
    private String signedLang;
    private long processingTimeMs;
}

