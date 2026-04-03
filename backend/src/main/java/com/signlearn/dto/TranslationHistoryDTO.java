package com.signlearn.dto;

import com.signlearn.entity.TranslationHistory;
import com.signlearn.entity.enums.TranslationType;
import lombok.*;

import java.time.LocalDateTime;

/**
 * TranslationHistoryDTO — lịch sử dịch của user.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TranslationHistoryDTO {

    private String id;
    private String originalText;
    private String spokenLang;
    private String signedLang;
    private String type;
    private String typeDisplay;
    private Long processingTimeMs;
    private LocalDateTime createdAt;

    public static TranslationHistoryDTO from(TranslationHistory history) {
        TranslationType translationType = history.getType();
        return TranslationHistoryDTO.builder()
                .id(history.getId())
                .originalText(history.getOriginalText())
                .spokenLang(history.getSpokenLang())
                .signedLang(history.getSignedLang())
                .type(translationType != null ? translationType.name() : null)
                .typeDisplay(translationType != null ? translationType.toDisplayString() : null)
                .processingTimeMs(history.getProcessingTimeMs())
                .createdAt(history.getCreatedAt())
                .build();
    }
}

