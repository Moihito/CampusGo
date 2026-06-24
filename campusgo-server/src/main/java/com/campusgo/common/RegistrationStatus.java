package com.campusgo.common;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Optional;

@Getter
@AllArgsConstructor
public enum RegistrationStatus {

    CANCELLED(0, "已取消"),
    REGISTERED(1, "报名成功"),
    WAITLISTED(2, "候补中"),
    INVALID(3, "已失效");

    private final Integer code;

    private final String displayName;

    public static Optional<RegistrationStatus> fromCode(Integer code) {
        if (code == null) {
            return Optional.empty();
        }
        for (RegistrationStatus status : values()) {
            if (status.code.equals(code)) {
                return Optional.of(status);
            }
        }
        return Optional.empty();
    }

    public static String displayNameOf(Integer code) {
        return fromCode(code)
                .map(RegistrationStatus::getDisplayName)
                .orElse("未知");
    }
}
