package com.contatodo.application.cursor;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Optional;

/**
 * Encodes and decodes the opaque cursors used by the keyset pagination.
 *
 * <p>A cursor carries the sort value of a boundary item and its identifier,
 * which is used as the tie-breaker for equal sort values. The payload is
 * encoded so clients treat it as opaque and cannot rely on its shape.</p>
 */
public final class CursorCodec {

    private static final char SEPARATOR = '|';

    private CursorCodec() {
    }

    /**
     * Encodes a sort value and an identifier into an opaque cursor.
     *
     * @param value Sort value of the boundary item.
     * @param id Identifier of the boundary item.
     * @return URL-safe cursor without padding.
     */
    public static String encode(String value, String id) {
        String raw = value + SEPARATOR + id;
        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Decodes an opaque cursor.
     *
     * @param cursor Cursor to decode, may be null or blank.
     * @return Decoded parts, or empty when the cursor is absent or malformed.
     */
    public static Optional<Parts> decode(String cursor) {
        if (cursor == null || cursor.isBlank()) {
            return Optional.empty();
        }

        try {
            String raw = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);
            int separator = raw.indexOf(SEPARATOR);
            if (separator <= 0 || separator == raw.length() - 1) {
                return Optional.empty();
            }
            return Optional.of(new Parts(raw.substring(0, separator), raw.substring(separator + 1)));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    /**
     * Sort value and identifier carried by a cursor.
     *
     * @param value Sort value of the boundary item.
     * @param id Identifier of the boundary item.
     */
    public record Parts(String value, String id) {
    }
}
