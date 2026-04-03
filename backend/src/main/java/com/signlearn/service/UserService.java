package com.signlearn.service;

import com.signlearn.entity.User;
import com.signlearn.entity.enums.UserLevel;
import com.signlearn.exception.BadRequestException;
import com.signlearn.exception.NotFoundException;
import com.signlearn.dto.*;
import com.signlearn.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.temporal.ChronoUnit;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * UserService — xử lý toàn bộ logic liên quan đến user:
 *   - Xem/cập nhật profile
 *   - Đổi mật khẩu
 *   - Thống kê học tập (XP, streak, level)
 *   - Xoá tài khoản
 *
 * Level system được định nghĩa trong {@link UserLevel} enum.
 * Dùng {@link UserLevel#fromXp(int)} để tính level từ XP.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    // ─────────────────────────────────────────────────────────────────────────
    // GET PROFILE
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Lấy profile đầy đủ của user theo ID.
     * Ném NotFoundException nếu không tìm thấy.
     */
    @Transactional(readOnly = true)
    public UserProfileDTO getProfile(String userId) {
        User user = findActiveUserById(userId);
        return UserProfileDTO.from(user);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // UPDATE PROFILE
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Cập nhật tên và/hoặc avatar URL.
     * Chỉ cập nhật field nào được cung cấp (non-null).
     */
    @Transactional
    public UserProfileDTO updateProfile(String userId, UpdateProfileRequest request) {
        User user = findActiveUserById(userId);

        boolean updated = false;

        if (request.getName() != null && !request.getName().isBlank()) {
            String newName = request.getName().trim();
            if (newName.length() < 2 || newName.length() > 50) {
                throw new BadRequestException("Tên phải từ 2 đến 50 ký tự");
            }
            user.setName(newName);
            updated = true;
        }

        if (request.getAvatarUrl() != null) {
            // Cho phép chuỗi rỗng để xoá avatar
            user.setAvatarUrl(request.getAvatarUrl().isBlank() ? null : request.getAvatarUrl().trim());
            updated = true;
        }

        if (updated) {
            userRepository.save(user);
            log.debug("Đã cập nhật profile cho user: {}", userId);
        }

        return UserProfileDTO.from(user);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // CHANGE PASSWORD
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Đổi mật khẩu sau khi xác minh mật khẩu hiện tại.
     *
     * Validation:
     *   - currentPassword phải khớp với hash trong DB
     *   - newPassword và confirmPassword phải giống nhau
     *   - newPassword phải khác currentPassword
     *   - newPassword tối thiểu 8 ký tự (validate ở DTO level)
     */
    @Transactional
    public void changePassword(String userId, ChangePasswordRequest request) {
        User user = findActiveUserById(userId);

        // 1. Kiểm tra mật khẩu hiện tại
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new BadRequestException("Mật khẩu hiện tại không đúng");
        }

        // 2. Kiểm tra confirm password
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new BadRequestException("Mật khẩu mới và xác nhận mật khẩu không khớp");
        }

        // 3. Không cho đổi sang mật khẩu giống cũ
        if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
            throw new BadRequestException("Mật khẩu mới phải khác mật khẩu hiện tại");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
        log.info("User {} đã đổi mật khẩu", userId);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // USER STATS
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Tính toán thống kê học tập của user:
     *   - XP và level hiện tại
     *   - Streak days
     *   - Số ngày kể từ khi tham gia
     *   - Tiến trình lên level tiếp theo (0-100%)
     *   - Số lượt dịch đã thực hiện (từ translation_cache)
     */
    @Transactional(readOnly = true)
    public UserStatsDTO getUserStats(String userId) {
        User user = findActiveUserById(userId);

        // Tính số ngày kể từ ngày tạo tài khoản
        long joinedDaysAgo = ChronoUnit.DAYS.between(
                user.getCreatedAt().toLocalDate(),
                LocalDate.now()
        );

        // Tính tiến trình lên level tiếp theo — delegate sang UserLevel enum
        UserLevel currentLevel = user.getLevel();
        int xpForNextLevel = currentLevel.getNextLevelXp();
        int progressPercent = currentLevel.progressPercent(user.getXpPoints());

        // Đếm số lượt dịch của user (dùng bảng user_translations nếu có, tạm thời trả 0)
        // TODO: thêm bảng user_translation_count khi implement lesson module
        long totalTranslations = 0;

        return UserStatsDTO.builder()
                .xpPoints(user.getXpPoints())
                .streakDays(user.getStreakDays())
                .level(user.getLevel().name())
                .totalTranslations(totalTranslations)
                .joinedDaysAgo((int) joinedDaysAgo)
                .nextLevelXp(xpForNextLevel)
                .progressToNextLevel(progressPercent)
                .build();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // DELETE ACCOUNT
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Soft delete: đánh dấu isDeleted=true, không xoá khỏi DB.
     * Yêu cầu xác nhận mật khẩu trước khi xoá.
     */
    @Transactional
    public void deleteAccount(String userId, String confirmPassword) {
        User user = findActiveUserById(userId);

        if (!passwordEncoder.matches(confirmPassword, user.getPassword())) {
            throw new BadRequestException("Mật khẩu xác nhận không đúng");
        }

        user.setIsDeleted(true);
        user.setDeletedAt(LocalDateTime.now());
        // Ẩn thông tin nhạy cảm
        user.setEmail(user.getEmail() + "_deleted_" + System.currentTimeMillis());
        userRepository.save(user);

        log.info("Tài khoản bị xoá: userId={}", userId);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // PUBLIC UTILITY (dùng bởi các service khác)
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Cộng XP cho user và tự động nâng level nếu đủ điều kiện.
     * Gọi từ LessonService sau khi user hoàn thành bài học.
     */
    @Transactional
    public void addXp(String userId, int xpToAdd) {
        if (xpToAdd <= 0) return;

        User user = findActiveUserById(userId);
        int oldXp    = user.getXpPoints();
        int newXp    = oldXp + xpToAdd;
        user.setXpPoints(newXp);

        // Kiểm tra lên level — delegate sang UserLevel.fromXp()
        UserLevel newLevel = UserLevel.fromXp(newXp);
        if (newLevel != user.getLevel()) {
            log.info("User {} lên level: {} → {}", userId, user.getLevel(), newLevel);
            user.setLevel(newLevel);
        }

        userRepository.save(user);
    }

    /**
     * Cập nhật streak — gọi mỗi ngày khi user học bài.
     * Logic: nếu hôm qua user đã học → streak + 1, ngược lại reset về 1.
     */
    @Transactional
    public void updateStreak(String userId) {
        User user = findActiveUserById(userId);
        LocalDate today     = LocalDate.now();
        LocalDate lastActive = user.getLastActiveDate();

        if (lastActive == null) {
            // Lần đầu học
            user.setStreakDays(1);
        } else if (lastActive.equals(today)) {
            // Đã học hôm nay rồi — không thay đổi
            return;
        } else if (lastActive.equals(today.minusDays(1))) {
            // Học liên tiếp — tăng streak
            user.setStreakDays(user.getStreakDays() + 1);
        } else {
            // Bị gián đoạn — reset streak
            user.setStreakDays(1);
        }

        user.setLastActiveDate(today);
        userRepository.save(user);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // PRIVATE HELPERS
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Load user đang active (chưa bị xoá) theo ID.
     * Ném NotFoundException nếu không tìm thấy.
     */
    private User findActiveUserById(String userId) {
        return userRepository.findByIdAndIsDeletedFalse(userId)
                .orElseThrow(() -> new NotFoundException("Người dùng không tồn tại"));
    }

}
