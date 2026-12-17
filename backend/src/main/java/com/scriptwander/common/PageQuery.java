package com.scriptwander.common;

import lombok.Getter;
import lombok.Setter;

/**
 * 分页入参基类：page 从 1 开始，size 默认 10、最大 50（api-spec 1.1）
 */
@Getter
@Setter
public class PageQuery {

    private static final long DEFAULT_SIZE = 10L;

    private static final long MAX_SIZE = 50L;

    private long page = 1L;

    private long size = DEFAULT_SIZE;

    public long getPage() {
        return Math.max(page, 1L);
    }

    public long getSize() {
        return Math.min(Math.max(size, 1L), MAX_SIZE);
    }

    /**
     * 限制条数归一化：为空取默认值，超过上限截断
     */
    public static int limit(Integer value, int defaultValue, int maxValue) {
        if (value == null || value <= 0) {
            return defaultValue;
        }
        return Math.min(value, maxValue);
    }
}
