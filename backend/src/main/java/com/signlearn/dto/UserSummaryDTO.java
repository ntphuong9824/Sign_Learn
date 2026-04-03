package com.signlearn.dto;

import com.signlearn.entity.User;
import com.signlearn.entity.enums.UserLevel;
import lombok.*;

/**
 * UserSummaryDTO — thông tin rút gọn của user, dùng trong AuthResponse.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserSummaryDTO {

    private String id;
    private String email;
    private String name;
    private String level;
    private Integer xpPoints;

    public static UserSummaryDTO from(User user) {
        UserLevel userLevel = user.getLevel();
        return UserSummaryDTO.builder()
                .id(user.getId())
                .email(user.getEmail())
                .name(user.getName())
                .level(userLevel != null ? userLevel.name() : null)
                .xpPoints(user.getXpPoints())
                .build();
    }
}

