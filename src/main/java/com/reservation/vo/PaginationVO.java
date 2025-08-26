package com.reservation.vo;

/**
 * 分页信息VO
 */
public class PaginationVO {
    private Integer currentPage;
    private Integer totalPages;
    private Long totalItems;
    private Integer perPage;

    // 构造函数
    public PaginationVO() {}

    public PaginationVO(Integer currentPage, Integer totalPages, Long totalItems, Integer perPage) {
        this.currentPage = currentPage;
        this.totalPages = totalPages;
        this.totalItems = totalItems;
        this.perPage = perPage;
    }

    // Getter和Setter方法
    public Integer getCurrentPage() {
        return currentPage;
    }

    public void setCurrentPage(Integer currentPage) {
        this.currentPage = currentPage;
    }

    public Integer getTotalPages() {
        return totalPages;
    }

    public void setTotalPages(Integer totalPages) {
        this.totalPages = totalPages;
    }

    public Long getTotalItems() {
        return totalItems;
    }

    public void setTotalItems(Long totalItems) {
        this.totalItems = totalItems;
    }

    public Integer getPerPage() {
        return perPage;
    }

    public void setPerPage(Integer perPage) {
        this.perPage = perPage;
    }
}