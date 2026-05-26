package com.tangtang.reactagent.app.web.dto;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.function.Function;

/**
 * 统一分页响应。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PageVO<T> {
    private long total;
    private long pageNo;
    private long pageSize;
    private List<T> records;

    public static <E, T> PageVO<T> of(Page<E> page, Function<E, T> mapper) {
        return new PageVO<>(
                page.getTotal(),
                page.getCurrent(),
                page.getSize(),
                page.getRecords().stream().map(mapper).toList()
        );
    }
}
