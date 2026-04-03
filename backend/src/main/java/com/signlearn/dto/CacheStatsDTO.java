package com.signlearn.dto;

import lombok.*;

import java.time.LocalDateTime;

/**
 * CacheStatsDTO — thống kê cache dịch thuật.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CacheStatsDTO {

    private Long totalCachedTranslations;
    private Double cacheHitRate;
    private LocalDateTime oldestCacheEntry;
    private String mostTranslatedText;
}

