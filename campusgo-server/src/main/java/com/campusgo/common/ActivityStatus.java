package com.campusgo.common;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ActivityStatus {

    DRAFT(0, "草稿"),
    PENDING_REVIEW(1, "待审核"),
    PUBLISHED(2, "已发布"),
    REGISTRATION_CLOSED(3, "报名截止"),
    IN_PROGRESS(4, "进行中"),
    FINISHED(5, "已结束"),
    CANCELLED(6, "已取消"),
    REJECTED(7, "审核驳回");

    private final Integer code;

    private final String text;

    public static String textOf(Integer code) {
        for (ActivityStatus status : values()) {
            if (status.code.equals(code)) {
                return status.text;
            }
        }
        return "未知";
    }
}
