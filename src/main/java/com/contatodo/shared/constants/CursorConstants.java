package com.contatodo.shared.constants;

/**
 * Constants shared by the cursor-paginated endpoints.
 */
public final class CursorConstants {

    public static final String DIRECTION_NEXT = "next";
    public static final String DIRECTION_PREVIOUS = "previous";
    public static final String DIRECTION_INVALID = "Direction must be next or previous.";
    public static final String CURSOR_INVALID = "Cursor is invalid.";

    private CursorConstants() {
    }
}
