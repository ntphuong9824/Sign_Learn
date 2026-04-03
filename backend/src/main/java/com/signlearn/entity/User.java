package com.signlearn.entity;

import com.signlearn.entity.enums.UserLevel;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/**
 * User entity — lưu thông tin tài khoản người dùng.
 *
 * Implements UserDetails để tích hợp với Spring Security.
 * email được dùng làm username trong JWT.
 *
 * Level system dựa trên XP:
 *   BEGINNER      0–499
 *   ELEMENTARY    500–1499
 *   INTERMEDIATE  1500–2999
 *   ADVANCED      3000–5999
 *   FLUENT        6000+
 */
@Entity
@Table(name = "users", indexes = {
        @Index(name = "idx_users_email", columnList = "email")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class User implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(unique = true, nullable = false, length = 255)
    private String email;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false, length = 100)
    @Builder.Default
    private String name = "";

    @Column(length = 500)
    private String avatarUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private UserLevel level = UserLevel.BEGINNER;

    @Column(nullable = false)
    @Builder.Default
    private Integer xpPoints = 0;

    @Column(nullable = false)
    @Builder.Default
    private Integer streakDays = 0;

    private LocalDate lastActiveDate;

    private LocalDateTime lastLoginAt;

    @Column(nullable = false)
    @Builder.Default
    private Boolean isDeleted = false;

    private LocalDateTime deletedAt;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    // ─── UserDetails implementation ───────────────────────────────────────

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_USER"));
    }

    @Override
    public String getUsername() {
        return email;  // email là username trong Spring Security
    }

    @Override public boolean isAccountNonExpired()     { return true; }
    @Override public boolean isAccountNonLocked()      { return !isDeleted; }
    @Override public boolean isCredentialsNonExpired() { return true; }
    @Override public boolean isEnabled()               { return !isDeleted; }
}