package com.campusgo.common;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Optional;

@Getter
@AllArgsConstructor
public enum CheckInType {

    SCAN(1, "扫码签到"),
    MANUAL(2, "手动签到");

    private final Integer code;

    private final String displayName;

    public static Optional<CheckInType> fromCode(Integer code) {
        if (code == null) {
            return Optional.empty();
        }
        for (CheckInType type : values()) {
            if (type.code.equals(code)) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }

    public static String displayNameOf(Integer code) {
        return fromCode(code)
                .map(CheckInType::getDisplayName)
                .orElse("未知");
    }
}
