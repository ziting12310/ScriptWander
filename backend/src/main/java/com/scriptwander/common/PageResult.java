package com.scriptwander.common;

import com.baomidou.mybatisplus.core.metadata.IPage;
import lombok.Data;

import java.util.List;
import java.util.function.Function;

/**
 * 统一分页响应 { list, total, page, size }
 */
@Data
public class PageResult<T> {

    private List<T> list;

    private long total;

    private long page;

    private long size;

    public static <T> PageResult<T> of(IPage<T> page) {
        PageResult<T> result = new PageResult<>();
        result.list = page.getRecords();
        result.total = page.getTotal();
        result.page = page.getCurrent();
        result.size = page.getSize();
        return result;
    }

    public static <E, T> PageResult<T> of(IPage<E> page, Function<E, T> converter) {
        PageResult<T> result = new PageResult<>();
        result.list = page.getRecords().stream().map(converter).toList();
        result.total = page.getTotal();
        result.page = page.getCurrent();
        result.size = page.getSize();
        return result;
    }

    public static <T> PageResult<T> of(List<T> list, long total, long page, long size) {
        PageResult<T> result = new PageResult<>();
        result.list = list;
        result.total = total;
        result.page = page;
        result.size = size;
        return result;
    }
}
