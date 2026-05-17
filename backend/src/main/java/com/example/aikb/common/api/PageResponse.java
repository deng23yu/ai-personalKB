package com.example.aikb.common.api;

import java.util.Collections;
import java.util.List;

public class PageResponse<T> {

    private long pageNo;
    private long pageSize;
    private long total;
    private List<T> items;

    public PageResponse() {
    }

    public PageResponse(long pageNo, long pageSize, long total, List<T> items) {
        this.pageNo = pageNo;
        this.pageSize = pageSize;
        this.total = total;
        this.items = items == null ? Collections.emptyList() : items;
    }

    public static <T> PageResponse<T> of(long pageNo, long pageSize, long total, List<T> items) {
        return new PageResponse<>(pageNo, pageSize, total, items);
    }

    public long getPageNo() {
        return pageNo;
    }

    public void setPageNo(long pageNo) {
        this.pageNo = pageNo;
    }

    public long getPageSize() {
        return pageSize;
    }

    public void setPageSize(long pageSize) {
        this.pageSize = pageSize;
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public List<T> getItems() {
        return items;
    }

    public void setItems(List<T> items) {
        this.items = items;
    }
}
