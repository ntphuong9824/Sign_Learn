package com.signlearn.repository;

import com.signlearn.entity.User;
import com.signlearn.entity.enums.UserLevel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * UserRepository — truy vấn dữ liệu user từ PostgreSQL.
 *
 * Extends JpaRepository nên tự có sẵn:
 *   save(), findById(), findAll(), delete(), count(), existsById()...
 *
 * Các method tự sinh từ tên (Spring Data JPA naming convention):
 *   findByEmail             → SELECT * FROM users WHERE email = ?
 *   existsByEmail           → SELECT COUNT(*) > 0 WHERE email = ?
 *   findByIdAndIsDeletedFalse → WHERE id = ? AND is_deleted = false
 */
@Repository
public interface UserRepository extends JpaRepository<User, String> {

    // ── Tìm kiếm ─────────────────────────────────────────────────────────────

    /**
     * Tìm user theo email (case-sensitive).
     * Email đã được lowercase trước khi lưu nên không cần LOWER().
     * Dùng bởi: AuthService.login(), SecurityConfig.userDetailsService()
     */
    Optional<User> findByEmail(String email);

    /**
     * Kiểm tra email đã được đăng ký chưa.
     * Dùng bởi: AuthService.register() để ngăn duplicate.
     */
    boolean existsByEmail(String email);

    /**
     * Tìm user đang active (chưa bị soft-delete) theo ID.
     * Dùng bởi: UserService, TranslationService — mọi nơi cần load user hiện tại.
     */
    Optional<User> findByIdAndIsDeletedFalse(String id);

    /**
     * Tìm user đang active theo email.
     * Dùng bởi: JwtAuthFilter khi validate token.
     */
    Optional<User> findByEmailAndIsDeletedFalse(String email);

    // ── Cập nhật nhanh (không cần load toàn bộ entity) ───────────────────────

    /**
     * Cộng XP trực tiếp bằng UPDATE — tránh race condition khi
     * nhiều request cùng cộng XP cho 1 user.
     *
     * Dùng bởi: UserService.addXp() — gọi sau khi hoàn thành bài học.
     *
     * @param userId  ID của user
     * @param xpToAdd Số XP cần cộng thêm (phải > 0)
     */
    @Modifying
    @Query("UPDATE User u SET u.xpPoints = u.xpPoints + :xpToAdd WHERE u.id = :userId")
    void incrementXp(@Param("userId") String userId, @Param("xpToAdd") int xpToAdd);

    /**
     * Cập nhật level của user.
     * Gọi ngay sau incrementXp() nếu phát hiện level thay đổi.
     */
    @Modifying
    @Query("UPDATE User u SET u.level = :level WHERE u.id = :userId")
    void updateLevel(@Param("userId") String userId, @Param("level") UserLevel level);

    // ── Thống kê ─────────────────────────────────────────────────────────────

    /**
     * Đếm số user active (chưa bị xoá).
     * Dùng cho admin dashboard.
     */
    long countByIsDeletedFalse();
}