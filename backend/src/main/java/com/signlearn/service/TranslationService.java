package com.signlearn.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.signlearn.entity.TranslationCache;
import com.signlearn.entity.TranslationHistory;
import com.signlearn.entity.enums.TranslationType;
import com.signlearn.exception.BadRequestException;
import com.signlearn.exception.ServiceUnavailableException;
import com.signlearn.dto.*;
import com.signlearn.repository.TranslationCacheRepository;
import com.signlearn.repository.TranslationHistoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;

/**
 * TranslationService — proxy đến Python AI service (HuggingFace Spaces).
 * <p>
 * Chiến lược cache:
 * - Cache key = "{spokenLang}:{signedLang}:{text_lowercase_trimmed}"
 * - Cache lưu trong PostgreSQL (bảng translation_cache)
 * - Cache hit → trả ngay, không gọi AI
 * - Cache miss → gọi AI → lưu cache → trả kết quả
 * <p>
 * Xử lý lỗi AI service:
 * - Timeout / Connection refused → ServiceUnavailableException (HTTP 503)
 * → Frontend hiển thị "Đang khởi động, thử lại sau 30 giây"
 * - AI trả lỗi 500 → RuntimeException
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TranslationService {

    private final TranslationCacheRepository cacheRepository;
    private final TranslationHistoryRepository historyRepository;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${ai.service.url}")
    private String aiServiceUrl;

    // Các ngôn ngữ ký hiệu có lexicon đầy đủ
    private static final Set<String> SUPPORTED_SIGNED_LANGUAGES = Set.of(
            "ase",  // American Sign Language
            "bfi",  // British Sign Language
            "sgg",  // Swiss German Sign Language
            "ssr",  // Swiss French Sign Language
            "slf"   // Swiss Italian Sign Language
    );

    // ─────────────────────────────────────────────────────────────────────────
    // TEXT → POSE
    // ─────────────────────────────────────────────────────────────────────────

    @Transactional
    public TextToPoseResponse textToPose(TextToPoseRequest request, String userId) {
        String text = request.getText().trim();
        String spokenLang = request.getSpokenLang();
        String signedLang = request.getSignedLang();

        // 1. Validate ngôn ngữ ký hiệu
        if (!SUPPORTED_SIGNED_LANGUAGES.contains(signedLang)) {
            throw new BadRequestException(
                    "Ngôn ngữ ký hiệu '" + signedLang + "' chưa được hỗ trợ. " +
                            "Hỗ trợ: " + String.join(", ", SUPPORTED_SIGNED_LANGUAGES)
            );
        }

        // 2. Tạo cache key
        String cacheKey = buildCacheKey(text, spokenLang, signedLang);
        long startTime = System.currentTimeMillis();

        // 3. Kiểm tra cache
        TranslationCache cached = cacheRepository.findByCacheKey(cacheKey).orElse(null);

        Map<String, Object> poseData;
        boolean fromCache;

        if (cached != null) {
            log.debug("Cache HIT cho key: {}", cacheKey);
            poseData = parseJsonMap(cached.getPoseDataJson());
            fromCache = true;
        } else {
            log.info("Cache MISS — gọi AI service cho: '{}' [{} → {}]",
                    text, spokenLang, signedLang);

            // 4. Gọi Python AI service
            poseData = callTextToPoseAI(text, spokenLang, signedLang);

            // 5. Lưu vào cache
            TranslationCache newCache = TranslationCache.builder()
                    .cacheKey(cacheKey)
                    .poseDataJson(toJson(poseData))
                    .spokenLang(spokenLang)
                    .signedLang(signedLang)
                    .originalText(text)
                    .build();
            cacheRepository.save(newCache);

            fromCache = false;
        }

        // 6. Lưu lịch sử dịch của user
        saveHistory(userId, text, spokenLang, signedLang,
                TranslationType.TEXT_TO_POSE, System.currentTimeMillis() - startTime);

        return TextToPoseResponse.builder()
                .poseData(poseData)
                .fromCache(fromCache)
                .spokenLang(spokenLang)
                .signedLang(signedLang)
                .originalText(text)
                .build();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // VIDEO → TEXT
    // ─────────────────────────────────────────────────────────────────────────

    @Transactional
    public VideoToTextResponse videoToText(
            MultipartFile videoFile, String spokenLang,
            String signedLang, String userId) {

        long startTime = System.currentTimeMillis();
        log.info("Video-to-text request: {} bytes, [{} → {}]",
                videoFile.getSize(), signedLang, spokenLang);

        try {
            // Gửi video multipart đến AI service
            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("file", new ByteArrayResource(videoFile.getBytes()) {
                @Override
                public String getFilename() {
                    return videoFile.getOriginalFilename() != null
                            ? videoFile.getOriginalFilename() : "video.mp4";
                }
            });
            body.add("spoken_language", spokenLang);
            body.add("signed_language", signedLang);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);

            ResponseEntity<Map> aiResponse = restTemplate.postForEntity(
                    aiServiceUrl + "/video-to-text",
                    new HttpEntity<>(body, headers),
                    Map.class
            );

            long processingMs = System.currentTimeMillis() - startTime;

            @SuppressWarnings("unchecked")
            Map<String, Object> responseBody = aiResponse.getBody();
            String resultText = responseBody != null
                    ? (String) responseBody.getOrDefault("text", "") : "";
            double confidence = responseBody != null
                    ? ((Number) responseBody.getOrDefault("confidence", 0.0)).doubleValue() : 0.0;

            // Lưu lịch sử
            saveHistory(userId, "[video upload]", spokenLang, signedLang,
                    TranslationType.VIDEO_TO_TEXT, processingMs);

            return VideoToTextResponse.builder()
                    .text(resultText)
                    .confidence(confidence)
                    .spokenLang(spokenLang)
                    .signedLang(signedLang)
                    .processingTimeMs(processingMs)
                    .build();

        } catch (IOException e) {
            throw new RuntimeException("Không thể đọc file video", e);
        } catch (ResourceAccessException e) {
            throw new ServiceUnavailableException(
                    "AI service không khả dụng. Vui lòng thử lại sau."
            );
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // HISTORY
    // ─────────────────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public Page<TranslationHistoryDTO> getUserHistory(String userId, Pageable pageable) {
        return historyRepository
                .findByUserIdOrderByCreatedAtDesc(userId, pageable)
                .map(TranslationHistoryDTO::from);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // CACHE MANAGEMENT
    // ─────────────────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public CacheStatsDTO getCacheStats() {
        long total = cacheRepository.count();
        return CacheStatsDTO.builder()
                .totalCachedTranslations(total)
                .build();
    }

    @Transactional
    public void deleteCache(String text, String spokenLang, String signedLang) {
        String key = buildCacheKey(text.trim(), spokenLang, signedLang);
        cacheRepository.findByCacheKey(key).ifPresent(cache -> {
            cacheRepository.delete(cache);
            log.info("Đã xoá cache key: {}", key);
        });
    }

    // ─────────────────────────────────────────────────────────────────────────
    // PRIVATE HELPERS
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Gọi Python AI service endpoint /text-to-pose.
     * Xử lý cold start (HuggingFace Space bị sleep) bằng cách ném ServiceUnavailableException.
     */
    @SuppressWarnings("unchecked")
    private Map<String, Object> callTextToPoseAI(
            String text, String spokenLang, String signedLang) {

        Map<String, String> requestBody = Map.of(
                "text", text,
                "spoken_language", spokenLang,
                "signed_language", signedLang
        );

        try {
            ResponseEntity<String> response = restTemplate.postForEntity(
                    aiServiceUrl + "/text-to-pose",
                    requestBody,
                    String.class
            );

            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                throw new RuntimeException("AI service trả về lỗi: " + response.getStatusCode());
            }

            return parseJsonMap(response.getBody());

        } catch (ResourceAccessException e) {
            // Connection refused / timeout — HuggingFace Space đang cold start
            log.warn("AI service không khả dụng (có thể đang cold start): {}", e.getMessage());
            throw new ServiceUnavailableException(
                    "AI service đang khởi động, vui lòng thử lại sau 30 giây"
            );
        }
    }

    /**
     * Tạo cache key chuẩn hoá
     */
    private String buildCacheKey(String text, String spokenLang, String signedLang) {
        return spokenLang + ":" + signedLang + ":" + text.toLowerCase();
    }

    /**
     * Lưu lịch sử dịch vào DB
     */
    private void saveHistory(String userId, String text, String spokenLang,
                             String signedLang, TranslationType type, long processingMs) {
        TranslationHistory history = TranslationHistory.builder()
                .userId(userId)
                .originalText(text)
                .spokenLang(spokenLang)
                .signedLang(signedLang)
                .type(type)
                .processingTimeMs(processingMs)
                .createdAt(LocalDateTime.now())
                .build();
        historyRepository.save(history);
    }

    /**
     * Parse JSON string → Map
     */
    @SuppressWarnings("unchecked")
    private Map<String, Object> parseJsonMap(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {
            });
        } catch (Exception e) {
            throw new RuntimeException("Lỗi parse JSON từ AI service: " + e.getMessage(), e);
        }
    }

    /**
     * Serialize Map → JSON string
     */
    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            throw new RuntimeException("Lỗi serialize JSON", e);
        }
    }
}