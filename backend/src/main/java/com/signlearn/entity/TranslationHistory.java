package com.signlearn.entity;

import com.signlearn.entity.enums.TranslationType;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "translation_history", indexes = {
        @Index(name = "idx_history_user", columnList = "userId")
})
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class TranslationHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false)
    private String userId;

    @Column(length = 200)
    private String originalText;

    @Column(length = 10)
    private String spokenLang;

    @Column(length = 10)
    private String signedLang;

    @Enumerated(EnumType.STRING)
    private TranslationType type;

    private Long processingTimeMs;

    private LocalDateTime createdAt;
}