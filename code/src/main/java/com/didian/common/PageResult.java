package com.didian.common;

import java.util.List;

/** 统一分页返回体：total + list（见 04 §5.2）。 */
public class PageResult<T> {
    public long total;
    public List<T> list;

    public static <T> PageResult<T> of(long total, List<T> list) {
        PageResult<T> p = new PageResult<>();
        p.total = total;
        p.list = list;
        return p;
    }
}
