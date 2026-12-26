package com.contatodo.application.dto.response;

import java.util.List;

/**
 * Response envelope for a paginated collection.
 *
 * @param <T> Element type carried in {@code content}.
 */
public class PageResponse<T> {

    private List<T> content;
    private int page;
    private int size;
    private long totalElements;
    private int totalPages;

    /**
     * Creates an empty page response.
     */
    public PageResponse() {
    }

    /**
     * Creates a page response with every field set.
     *
     * @param content Elements of the current page.
     * @param page Zero-based page index.
     * @param size Requested page size.
     * @param totalElements Total number of matching elements.
     * @param totalPages Total number of pages.
     */
    public PageResponse(List<T> content, int page, int size, long totalElements, int totalPages) {
        this.content = content;
        this.page = page;
        this.size = size;
        this.totalElements = totalElements;
        this.totalPages = totalPages;
    }

    /**
     * Gets the elements of the current page.
     *
     * @return Page content.
     */
    public List<T> getContent() {
        return content;
    }

    /**
     * Sets the elements of the current page.
     *
     * @param content Page content.
     */
    public void setContent(List<T> content) {
        this.content = content;
    }

    /**
     * Gets the zero-based page index.
     *
     * @return Page index.
     */
    public int getPage() {
        return page;
    }

    /**
     * Sets the zero-based page index.
     *
     * @param page Page index.
     */
    public void setPage(int page) {
        this.page = page;
    }

    /**
     * Gets the requested page size.
     *
     * @return Page size.
     */
    public int getSize() {
        return size;
    }

    /**
     * Sets the requested page size.
     *
     * @param size Page size.
     */
    public void setSize(int size) {
        this.size = size;
    }

    /**
     * Gets the total number of matching elements.
     *
     * @return Total elements.
     */
    public long getTotalElements() {
        return totalElements;
    }

    /**
     * Sets the total number of matching elements.
     *
     * @param totalElements Total elements.
     */
    public void setTotalElements(long totalElements) {
        this.totalElements = totalElements;
    }

    /**
     * Gets the total number of pages.
     *
     * @return Total pages.
     */
    public int getTotalPages() {
        return totalPages;
    }

    /**
     * Sets the total number of pages.
     *
     * @param totalPages Total pages.
     */
    public void setTotalPages(int totalPages) {
        this.totalPages = totalPages;
    }
}
