package com.signlearn.controller;

import com.signlearn.common.ApiResponse;
import com.signlearn.translation.dto.*;
import com.signlearn.user.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * TranslationController — chức năng dịch ký hiệu ngôn ngữ.
 *
 * Tất cả endpoints yêu cầu JWT.
 *
 * Endpoints:
 *   POST /api/translate/text-to-pose   — dịch text/giọng nói → pose animation JSON
 *   POST /api/translate/video-to-text  — dịch video ký hiệu → text
 *   GET  /api/translate/history        — lịch sử dịch của user (phân trang)
 *   GET  /api/translate/cache/stats    — thống kê cache (admin debug)
 *   DELETE /api/translate/cache        — xoá cache cho 1 text cụ thể
 *
 * Flow text-to-pose:
 *   1. Validate request
 *   2. Kiểm tra PostgreSQL cache (tránh gọi AI lặp lại)
 *   3. Nếu miss: gọi Python AI service (HuggingFace Spaces)
 *   4. Lưu cache, lưu lịch sử user
 *   5. Trả về pose JSON để React render animation
 *
 * Flow video-to-text:
 *   1. Validate file (MP4/WebM, max 50MB)
 *   2. Gọi Python AI service (MediaPipe → pose → text)
 *   3. Trả về text + TTS audio URL (nếu có)
 */
@RestController
@RequestMapping("/api/translate")
@RequiredArgsConstructor
public class TranslationController {

    private final TranslationService translationService;

    // ─────────────────────────────────────────────────────────────────────────
    // TEXT → POSE (Spoken to Signed)
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Dịch text sang chuỗi pose ký hiệu để render animation.
     *
     * Request body:
     *   {
     *     "text": "Hello world",           // Bắt buộc, tối đa 200 ký tự
     *     "spokenLang": "en",              // Mã ngôn ngữ IANA (mặc định: "en")
     *     "signedLang": "ase"             // Mã ký hiệu: ase=ASL, bfi=BSL, sgg=Swiss (mặc định: "ase")
     *   }
     *
     * Response 200:
     *   {
     *     "success": true,
     *     "data": {
     *       "poseData": {
     *         "fps": 24.0,
     *         "width": 640, "height": 480,
     *         "total_frames": 120,
     *         "frames": [ { "keypoints": [[x,y,z],...], "confidence": [...] }, ... ],
     *         "components": [ { "name": "POSE_LANDMARKS", "limbs": [...] }, ... ]
     *       },
     *       "fromCache": true,
     *       "spokenLang": "en",
     *       "signedLang": "ase",
     *       "originalText": "Hello world"
     *     }
     *   }
     *
     * Response 503: AI service đang cold start (HuggingFace Spaces sleep)
     *   → Thông báo "thử lại sau 30 giây"
     *
     * Response 408: Request timeout (text quá dài)
     *
     * Ngôn ngữ ký hiệu được hỗ trợ:
     *   ase — American Sign Language (ASL)   ✅ Lexicon đầy đủ
     *   bfi — British Sign Language (BSL)    ✅ Lexicon đầy đủ
     *   sgg — Swiss German Sign Language     ✅ Lexicon đầy đủ
     *   ssr — Swiss French Sign Language     ✅ Lexicon cơ bản
     *   slf — Swiss Italian Sign Language    ✅ Lexicon cơ bản
     */
    @PostMapping("/text-to-pose")
    public ResponseEntity<ApiResponse<TextToPoseResponse>> textToPose(
            @AuthenticationPrincipal User currentUser,
            @Valid @RequestBody TextToPoseRequest request) {

        TextToPoseResponse response = translationService.textToPose(
                request, currentUser.getId()
        );
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // VIDEO → TEXT (Signed to Spoken)
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Dịch video ký hiệu sang text nói.
     *
     * Request: multipart/form-data
     *   file         — File video (MP4, WebM, MOV). Tối đa 50MB
     *   spokenLang   — Ngôn ngữ đầu ra (mặc định: "en")
     *   signedLang   — Ngôn ngữ ký hiệu đầu vào (mặc định: "ase")
     *
     * Response 200:
     *   {
     *     "success": true,
     *     "data": {
     *       "text": "Hello, my name is John",
     *       "confidence": 0.85,
     *       "spokenLang": "en",
     *       "signedLang": "ase",
     *       "processingTimeMs": 3200
     *     }
     *   }
     *
     * Response 400: File không hợp lệ (sai định dạng, quá lớn)
     * Response 503: AI service không khả dụng
     *
     * Lưu ý: Tính năng này đang ở giai đoạn beta.
     * Độ chính xác tốt nhất với isolated signs (từng từ riêng lẻ, rõ ràng).
     * Continuous signing (câu dài) chưa chính xác hoàn toàn.
     */
    @PostMapping(value = "/video-to-text", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<VideoToTextResponse>> videoToText(
            @AuthenticationPrincipal User currentUser,
            @RequestParam("file") MultipartFile file,
            @RequestParam(defaultValue = "en")  String spokenLang,
            @RequestParam(defaultValue = "ase") String signedLang) {

        // Validate file trước khi xử lý
        validateVideoFile(file);

        VideoToTextResponse response = translationService.videoToText(
                file, spokenLang, signedLang, currentUser.getId()
        );
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // TRANSLATION HISTORY
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Lấy lịch sử dịch của user hiện tại (phân trang).
     *
     * Query params:
     *   page  — Số trang (bắt đầu từ 0, mặc định: 0)
     *   size  — Số item mỗi trang (mặc định: 20, tối đa: 50)
     *
     * Response 200:
     *   {
     *     "success": true,
     *     "data": {
     *       "content": [
     *         {
     *           "id": "uuid",
     *           "originalText": "Hello",
     *           "spokenLang": "en",
     *           "signedLang": "ase",
     *           "type": "TEXT_TO_POSE",
     *           "createdAt": "2024-01-15T10:30:00"
     *         },
     *         ...
     *       ],
     *       "totalElements": 45,
     *       "totalPages": 3,
     *       "currentPage": 0,
     *       "pageSize": 20
     *     }
     *   }
     */
    @GetMapping("/history")
    public ResponseEntity<ApiResponse<Page<TranslationHistoryDTO>>> getHistory(
            @AuthenticationPrincipal User currentUser,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size) {

        // Giới hạn page size để tránh query quá lớn
        int safeSize = Math.min(size, 50);

        Page<TranslationHistoryDTO> history = translationService.getUserHistory(
                currentUser.getId(),
                PageRequest.of(page, safeSize)
        );
        return ResponseEntity.ok(ApiResponse.success(history));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // CACHE MANAGEMENT
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Thống kê cache (dùng để debug, monitor performance).
     *
     * Response 200:
     *   {
     *     "success": true,
     *     "data": {
     *       "totalCachedTranslations": 1250,
     *       "cacheHitRate": 78.5,
     *       "oldestCacheEntry": "2024-01-01T00:00:00",
     *       "mostTranslatedText": "Hello"
     *     }
     *   }
     */
    @GetMapping("/cache/stats")
    public ResponseEntity<ApiResponse<CacheStatsDTO>> getCacheStats(
            @AuthenticationPrincipal User currentUser) {

        CacheStatsDTO stats = translationService.getCacheStats();
        return ResponseEntity.ok(ApiResponse.success(stats));
    }

    /**
     * Xoá cache cho 1 text cụ thể (khi cần refresh kết quả dịch).
     *
     * Query params:
     *   text       — Text cần xoá cache
     *   spokenLang — Ngôn ngữ nói (mặc định: "en")
     *   signedLang — Ngôn ngữ ký hiệu (mặc định: "ase")
     *
     * Response 200: { "success": true, "message": "Đã xoá cache" }
     */
    @DeleteMapping("/cache")
    public ResponseEntity<ApiResponse<Void>> deleteCache(
            @RequestParam String text,
            @RequestParam(defaultValue = "en")  String spokenLang,
            @RequestParam(defaultValue = "ase") String signedLang) {

        translationService.deleteCache(text, spokenLang, signedLang);
        return ResponseEntity.ok(ApiResponse.success("Đã xoá cache cho: " + text, null));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // PRIVATE HELPERS
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Validate file video upload.
     *
     * Quy tắc:
     *   - Không được null/empty
     *   - Tối đa 50MB
     *   - Content type phải là video/mp4, video/webm, hoặc video/quicktime
     */
    private void validateVideoFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new com.signlearn.exception.BadRequestException("File video không được để trống");
        }

        long maxSizeBytes = 50L * 1024 * 1024; // 50MB
        if (file.getSize() > maxSizeBytes) {
            throw new com.signlearn.exception.BadRequestException(
                    "File quá lớn. Tối đa 50MB, file hiện tại: " +
                            (file.getSize() / 1024 / 1024) + "MB"
            );
        }

        String contentType = file.getContentType();
        if (contentType == null || (!contentType.startsWith("video/") &&
                !contentType.equals("application/octet-stream"))) {
            throw new com.signlearn.exception.BadRequestException(
                    "Định dạng không hợp lệ. Chỉ chấp nhận MP4, WebM, MOV"
            );
        }
    }
}