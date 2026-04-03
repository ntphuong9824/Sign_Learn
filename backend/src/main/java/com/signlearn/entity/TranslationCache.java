package com.signlearn.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.LocalDateTime;

@Entity
@Table(name = "translation_cache", indexes = {
        @Index(name = "idx_cache_key", columnList = "cacheKey")
})
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class TranslationCache {
    @Id
    @Column(length = 500)
    private String cacheKey;          // "{spokenLang}:{signedLang}:{text}"

    @Column(columnDefinition = "TEXT", nullable = false)
    private String poseDataJson;      // JSON response từ AI service

    @Column(length = 10)
    private String spokenLang;
    @Column(length = 10)
    private String signedLang;
    @Column(length = 200)
    private String originalText;

    @CreationTimestamp
    private LocalDateTime createdAt;
}