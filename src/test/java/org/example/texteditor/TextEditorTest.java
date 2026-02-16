package org.example.texteditor;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.example.openai.coding.texteditor.TextEditor;
import org.junit.jupiter.api.Test;

class TextEditorTest {

    @Test
    void testBasicTyping() {
        TextEditor editor = new TextEditor();
        editor.addText("Hello");
        assertEquals("Hello", editor.cursorLeft(0)); // Should just show window
    }

    @Test
    void testCursorLeft() {
        TextEditor editor = new TextEditor();
        editor.addText("Hello");
        // Text: Hello|

        // Move Left 2: "Hel|lo"
        editor.cursorLeft(2);
        // Window should be "Hel" (last 10 chars to left)
        assertEquals("Hel", editor.cursorLeft(0));

        editor.addText("XY");
        // Text: HelXY|lo
        assertEquals("HelXY", editor.cursorLeft(0));
    }

    @Test
    void testDelete() {
        TextEditor editor = new TextEditor();
        editor.addText("abcde");
        // abcde|

        int deleted = editor.deleteText(2); // Should delete 'd', 'e'
        assertEquals(2, deleted);

        // Window should be "abc"
        assertEquals("abc", editor.cursorLeft(0));
    }

    @Test
    void testCursorRight() {
        TextEditor editor = new TextEditor();
        editor.addText("abc");
        editor.cursorLeft(3); // |abc
        assertEquals("", editor.cursorLeft(0)); // empty left side

        editor.cursorRight(2); // ab|c
        assertEquals("ab", editor.cursorLeft(0));
    }
}
