package com.signlearn.repository;

import com.signlearn.entity.TranslationHistory;
import com.signlearn.entity.enums.TranslationType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * TranslationHistoryRepository — truy vấn lịch sử dịch thuật của user.
 *
 * Bảng translation_history lưu mỗi lần user thực hiện dịch:
 *   - userId, originalText, spokenLang, signedLang
 *   - type (TEXT_TO_POSE | VIDEO_TO_TEXT)
 *   - processingTimeMs, createdAt
 *
 * KHÔNG lưu poseData ở đây (quá lớn) — chỉ lưu metadata.
 * poseData được cache riêng trong bảng translation_cache.
 */
@Repository
public interface TranslationHistoryRepository extends JpaRepository<TranslationHistory, String> {

    // ── Lịch sử của 1 user ───────────────────────────────────────────────────

    /**
     * Lấy toàn bộ lịch sử dịch của user, mới nhất trước.
     * Hỗ trợ phân trang — dùng PageRequest.of(page, size).
     *
     * Dùng bởi: TranslationController.getHistory()
     *
     * SQL sinh ra:
     *   SELECT * FROM translation_history
     *   WHERE user_id = ?
     *   ORDER BY created_at DESC
     *   LIMIT ? OFFSET ?
     */
    Page<TranslationHistory> findByUserIdOrderByCreatedAtDesc(
            String userId,
            Pageable pageable
    );

    /**
     * Đếm tổng số lượt dịch của user.
     * Dùng bởi: UserService.getUserStats() để điền totalTranslations.
     */
    long countByUserId(String userId);

    /**
     * Đếm lượt dịch theo loại cho 1 user.
     * Dùng để phân tích user dùng chức năng nào nhiều hơn.
     *
     * Ví dụ: countByUserIdAndType(userId, TranslationType.TEXT_TO_POSE)
     */
    long countByUserIdAndType(String userId, TranslationType type);

    // ── Xoá dữ liệu ──────────────────────────────────────────────────────────

    /**
     * Xoá toàn bộ lịch sử của 1 user.
     * Gọi khi user yêu cầu xoá tài khoản (GDPR compliance).
     */
    void deleteByUserId(String userId);

    // ── Thống kê tổng hợp ────────────────────────────────────────────────────

    /**
     * Tính thời gian xử lý trung bình (ms) của AI service.
     * Dùng cho admin monitoring dashboard.
     *
     * Loại trừ các request từ cache (processingTimeMs rất nhỏ)
     * bằng cách chỉ lấy các record có thời gian > 500ms.
     */
    @Query("SELECT AVG(h.processingTimeMs) FROM TranslationHistory h " +
            "WHERE h.processingTimeMs > 500")
    Double findAverageAiProcessingTime();
}