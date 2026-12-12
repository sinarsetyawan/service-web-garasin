package com.bengkel.mitra_bengkel.dto.common;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaginationResponse<T> {
    private List<T> data;
    private Integer currentPage;
    private Integer limit;
    private Integer perPage;
    private Long total;
    private Long totalData;
    private Integer totalPages;
    private Long totalItems;
    private Boolean hasNext;
    private Boolean hasPrevious;
    private PaginationInfo pagination;
    private SearchInfo search_info;

    @Data
    public static class PaginationInfo {
        private Long current_page;
        private Integer per_page;
        private Long total;
        private Long total_pages;
        private Long has_more;
    }

    @Data
    public static class SearchInfo {
        private String search_term;
        private String search_type;
        private Boolean is_search;
    }
}