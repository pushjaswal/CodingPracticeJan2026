package org.example.texteditor;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.example.openai.coding.texteditor.TextEditor;
import org.junit.jupiter.api.Test;

class TextEditorUndoRedoTest {

    @Test
    void testUndoInsert() {
        TextEditor editor = new TextEditor();
        editor.addText("Hello");
        assertEquals("Hello", editor.cursorLeft(0));

        editor.undo(); // Should delete "Hello"
        assertEquals("", editor.cursorLeft(0));

        editor.redo(); // Should put "Hello" back
        assertEquals("Hello", editor.cursorLeft(0));
    }

    @Test
    void testUndoDelete() {
        TextEditor editor = new TextEditor();
        editor.addText("World");
        editor.deleteText(2); // Deletes 'l', 'd' -> "Wor"
        assertEquals("Wor", editor.cursorLeft(0));

        editor.undo(); // Should restore "ld" -> "World"
        assertEquals("World", editor.cursorLeft(0));

        editor.redo(); // Should delete "ld" again -> "Wor"
        assertEquals("Wor", editor.cursorLeft(0));
    }

    @Test
    void testHistoryBranching() {
        TextEditor editor = new TextEditor();
        editor.addText("A");
        editor.undo(); // Text is empty, Redo has "A"

        editor.addText("B"); // New action! Redo stack should be cleared.
        editor.redo(); // Should do nothing because history branched

        assertEquals("B", editor.cursorLeft(0));
    }
}
