package com.masu.campusdonation.dto;

import lombok.Data;
import java.util.List;

@Data
public class PageResponse<T> {
    private List<T> items;
    private Pagination pagination;

    @Data
    public static class Pagination {
        private long total;
        private int page;
        private int limit;
        private int pages;

        public Pagination(long total, int page, int limit) {
            this.total = total;
            this.page = page;
            this.limit = limit;
            this.pages = (int) Math.ceil((double) total / limit);
        }
    }

    public PageResponse(List<T> items, long total, int page, int limit) {
        this.items = items;
        this.pagination = new Pagination(total, page, limit);
    }
}

