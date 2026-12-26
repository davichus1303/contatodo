package com.contatodo.application.cursor;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link CursorCodec} covering the opaque cursor payload.
 */
class CursorCodecTest {

    @Test
    void encodeDecodeRoundTripPreservesValueAndId() {
        String cursor = CursorCodec.encode("2026-09-10T12:00:00", "65f1a2b3c4d5e6f7a8b9c0d1");

        Optional<CursorCodec.Parts> parts = CursorCodec.decode(cursor);

        assertTrue(parts.isPresent());
        assertEquals("2026-09-10T12:00:00", parts.get().value());
        assertEquals("65f1a2b3c4d5e6f7a8b9c0d1", parts.get().id());
    }

    @Test
    void encodeProducesAUrlSafeCursorWithoutPadding() {
        String cursor = CursorCodec.encode("value|with|separators", "id");

        assertTrue(cursor.matches("[A-Za-z0-9_-]+"));
    }

    @Test
    void decodeReturnsEmptyForAbsentCursor() {
        assertTrue(CursorCodec.decode(null).isEmpty());
        assertTrue(CursorCodec.decode("").isEmpty());
        assertTrue(CursorCodec.decode("   ").isEmpty());
    }

    @Test
    void decodeReturnsEmptyForMalformedCursor() {
        assertTrue(CursorCodec.decode("not-base64!!!").isEmpty());
        assertTrue(CursorCodec.decode(encodeRaw("|id")).isEmpty());
        assertTrue(CursorCodec.decode(encodeRaw("value|")).isEmpty());
    }

    @Test
    void decodeReturnsEmptyWhenSeparatorIsMissing() {
        String cursor = java.util.Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString("no-separator".getBytes(java.nio.charset.StandardCharsets.UTF_8));

        assertTrue(CursorCodec.decode(cursor).isEmpty());
    }

    @Test
    void decodeKeepsEverythingAfterTheFirstSeparatorAsId() {
        Optional<CursorCodec.Parts> parts = CursorCodec.decode(CursorCodec.encode("v", "i|d"));

        assertTrue(parts.isPresent());
        assertEquals("v", parts.get().value());
        assertEquals("i|d", parts.get().id());
    }

    private String encodeRaw(String raw) {
        return java.util.Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(raw.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }
}
