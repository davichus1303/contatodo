package com.contatodo.application.dto.response;

import java.util.List;

/**
 * Response envelope for a cursor-paginated collection.
 *
 * <p>The cursors are opaque: clients send them back unchanged to move to the
 * next or previous page. They are {@code null} when there is no page in that
 * direction.</p>
 *
 * @param <T> Element type carried in {@code content}.
 */
public class CursorPageResponse<T> {

    private List<T> content;
    private int size;
    private boolean hasNext;
    private boolean hasPrevious;
    private String nextCursor;
    private String previousCursor;

    /**
     * Creates an empty cursor page response.
     */
    public CursorPageResponse() {
    }

    /**
     * Creates a cursor page response with every field set.
     *
     * @param content Elements of the current page.
     * @param size Size requested for the page.
     * @param hasNext Whether there is a newer page.
     * @param hasPrevious Whether there is an older page.
     * @param nextCursor Cursor of the next page, or null.
     * @param previousCursor Cursor of the previous page, or null.
     */
    public CursorPageResponse(
            List<T> content,
            int size,
            boolean hasNext,
            boolean hasPrevious,
            String nextCursor,
            String previousCursor
    ) {
        this.content = content;
        this.size = size;
        this.hasNext = hasNext;
        this.hasPrevious = hasPrevious;
        this.nextCursor = nextCursor;
        this.previousCursor = previousCursor;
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
     * Whether there is a next page.
     *
     * @return True when a next page exists.
     */
    public boolean isHasNext() {
        return hasNext;
    }

    /**
     * Sets whether there is a next page.
     *
     * @param hasNext True when a next page exists.
     */
    public void setHasNext(boolean hasNext) {
        this.hasNext = hasNext;
    }

    /**
     * Whether there is a previous page.
     *
     * @return True when a previous page exists.
     */
    public boolean isHasPrevious() {
        return hasPrevious;
    }

    /**
     * Sets whether there is a previous page.
     *
     * @param hasPrevious True when a previous page exists.
     */
    public void setHasPrevious(boolean hasPrevious) {
        this.hasPrevious = hasPrevious;
    }

    /**
     * Gets the cursor of the next page.
     *
     * @return Next cursor, or null.
     */
    public String getNextCursor() {
        return nextCursor;
    }

    /**
     * Sets the cursor of the next page.
     *
     * @param nextCursor Next cursor, or null.
     */
    public void setNextCursor(String nextCursor) {
        this.nextCursor = nextCursor;
    }

    /**
     * Gets the cursor of the previous page.
     *
     * @return Previous cursor, or null.
     */
    public String getPreviousCursor() {
        return previousCursor;
    }

    /**
     * Sets the cursor of the previous page.
     *
     * @param previousCursor Previous cursor, or null.
     */
    public void setPreviousCursor(String previousCursor) {
        this.previousCursor = previousCursor;
    }
}
