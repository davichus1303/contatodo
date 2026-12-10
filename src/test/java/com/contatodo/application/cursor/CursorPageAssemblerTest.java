package com.contatodo.application.cursor;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link CursorPageAssembler} covering the window assembly.
 */
class CursorPageAssemblerTest {

    private static final Function<String, String> CURSOR_OF = item -> "cursor-" + item;

    @Test
    void assembleForwardTruncatesTheExtraItemAndExposesNextCursor() {
        CursorPageAssembler.Assembly<String> assembly = CursorPageAssembler.assemble(
                List.of("a", "b", "c"), 2, true, false, CURSOR_OF);

        assertEquals(List.of("a", "b"), assembly.content());
        assertTrue(assembly.hasNext());
        assertFalse(assembly.hasPrevious());
        assertEquals("cursor-b", assembly.nextCursor());
        assertNull(assembly.previousCursor());
    }

    @Test
    void assembleForwardWithoutExtraItemHasNoNextPage() {
        CursorPageAssembler.Assembly<String> assembly = CursorPageAssembler.assemble(
                List.of("a", "b"), 2, true, true, CURSOR_OF);

        assertEquals(List.of("a", "b"), assembly.content());
        assertFalse(assembly.hasNext());
        assertTrue(assembly.hasPrevious());
        assertNull(assembly.nextCursor());
        assertEquals("cursor-a", assembly.previousCursor());
    }

    @Test
    void assembleBackwardReversesTheWindowAndExposesBothCursors() {
        CursorPageAssembler.Assembly<String> assembly = CursorPageAssembler.assemble(
                List.of("d", "c", "b"), 2, false, true, CURSOR_OF);

        assertEquals(List.of("c", "d"), assembly.content());
        assertTrue(assembly.hasNext());
        assertTrue(assembly.hasPrevious());
        assertEquals("cursor-d", assembly.nextCursor());
        assertEquals("cursor-c", assembly.previousCursor());
    }

    @Test
    void assembleBackwardWithoutExtraItemHasNoPreviousPage() {
        CursorPageAssembler.Assembly<String> assembly = CursorPageAssembler.assemble(
                List.of("b", "a"), 2, false, true, CURSOR_OF);

        assertEquals(List.of("a", "b"), assembly.content());
        assertTrue(assembly.hasNext());
        assertFalse(assembly.hasPrevious());
        assertEquals("cursor-b", assembly.nextCursor());
        assertNull(assembly.previousCursor());
    }

    @Test
    void assembleEmptyWindowProducesNoCursors() {
        CursorPageAssembler.Assembly<String> assembly = CursorPageAssembler.assemble(
                List.of(), 10, true, true, CURSOR_OF);

        assertTrue(assembly.content().isEmpty());
        assertFalse(assembly.hasNext());
        assertTrue(assembly.hasPrevious());
        assertNull(assembly.nextCursor());
        assertNull(assembly.previousCursor());
    }

    @Test
    void assembleBackwardWithoutBoundaryExposesNoCursors() {
        CursorPageAssembler.Assembly<String> assembly = CursorPageAssembler.assemble(
                List.of("b", "a"), 2, false, false, CURSOR_OF);

        assertEquals(List.of("a", "b"), assembly.content());
        assertFalse(assembly.hasNext());
        assertFalse(assembly.hasPrevious());
        assertNull(assembly.nextCursor());
        assertNull(assembly.previousCursor());
    }
}
