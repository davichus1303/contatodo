package com.contatodo.application.cursor;

import com.contatodo.shared.constants.CursorConstants;
import com.contatodo.shared.constants.ResponseConstants;
import com.contatodo.shared.exceptions.InvalidRequestException;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Base64;
import java.util.List;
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
     * Decodes an opaque cursor that must be valid when present.
     *
     * @param cursor Cursor supplied by the caller, may be null or blank.
     * @return Decoded parts, or null when the cursor is absent.
     * @throws InvalidRequestException when the cursor is present but malformed.
     */
    public static Parts decodeRequired(String cursor) {
        if (cursor == null || cursor.isBlank()) {
            return null;
        }
        return decode(cursor).orElseThrow(CursorCodec::invalidCursor);
    }

    /**
     * Normalizes the navigation direction, defaulting to forward.
     *
     * @param direction Requested direction, may be null or blank.
     * @return Canonical lowercase direction.
     */
    public static String normalizeDirection(String direction) {
        return direction == null || direction.isBlank()
                ? CursorConstants.DIRECTION_NEXT
                : direction.toLowerCase();
    }

    /**
     * Parses the date carried by a cursor.
     *
     * @param value Raw cursor value.
     * @return Parsed date.
     * @throws InvalidRequestException when the value is not a valid timestamp.
     */
    public static LocalDateTime parseDate(String value) {
        try {
            return LocalDateTime.parse(value);
        } catch (DateTimeParseException exception) {
            throw invalidCursor();
        }
    }

    /**
     * Parses the numeric value carried by a cursor.
     *
     * @param value Raw cursor value.
     * @return Parsed number.
     * @throws InvalidRequestException when the value is not a number.
     */
    public static Double parseDouble(String value) {
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException exception) {
            throw invalidCursor();
        }
    }

    /**
     * Builds the validation error raised when a cursor is malformed.
     *
     * @return Invalid request exception describing the malformed cursor.
     */
    public static InvalidRequestException invalidCursor() {
        return new InvalidRequestException(
                ResponseConstants.VALIDATION_ERROR_MESSAGE,
                List.of(CursorConstants.CURSOR_INVALID)
        );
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
