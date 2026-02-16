package org.example.openai.coding.texteditor;

import java.util.List;
import java.util.Stack;

public class TextEditor {

    public static class Action {
        boolean isInsert;
        String text;

        Action(boolean isInsert, String text) {
            this.isInsert = isInsert;
            this.text = text;
        }
    }

    // Two Stacks to represent the cursor position
    // left: characters to the left of cursor
    // right: characters to the right of cursor
    private final Stack<Character> left;
    private final Stack<Character> right;
    private final Stack<Action> undoStack;
    private final Stack<Action> redoStack;

    public TextEditor() {
        this.left = new Stack<>();
        this.right = new Stack<>();
        this.undoStack = new Stack<>();
        this.redoStack = new Stack<>();
    }

    /**
     * Inserts text at the current cursor position.
     */
    public void addText(String text) {
        // TODO: Push characters to left stack
        undoStack.push(new Action(true, text));
        redoStack.clear();
        for(int i = 0; i < text.length(); i++) {
            left.push(text.charAt(i));
        }
    }

    /**
     * Deletes k characters to the left of the cursor. Returns the number of
     * characters actually deleted.
     */
    public int deleteText(int k) {
        // TODO: Pop from left stack
        StringBuilder deleted = new StringBuilder();
        int index = 0;
        while (!left.isEmpty() && index < k) {
            deleted.append(left.pop());
            index++;
        }
        undoStack.push(new Action(false, deleted.reverse().toString()));
        redoStack.clear();
        return index;
    }

    /**
     * Moves cursor k steps to the left. Returns the last 10 characters to the
     * left of the cursor.
     */
    public String cursorLeft(int k) {
        // TODO: Pop from left, push to right
        int index = k;
        while (!left.isEmpty() && index > 0) {
            right.push(left.pop());
            index--;
        }

        return getCursorWindow();
    }

    /**
     * Moves cursor k steps to the right. Returns the last 10 characters to the
     * left of the cursor.
     */
    public String cursorRight(int k) {
        // TODO: Pop from right, push to left
        int index = k;
        while (!right.isEmpty() && index > 0) {
            left.push(right.pop());
            index--;
        }
        return getCursorWindow();
    }

    private String getCursorWindow() {
        // Helper to return last 10 chars (min(10, left.size))
        // Be careful not to modify the stack!

        int start = Math.max(0, left.size() - 10);
        List<Character> characters = left.subList(start, left.size());
        StringBuilder sb = new StringBuilder();
        for(Character c: characters) {
            sb.append(c);
        }
        return sb.toString();
    }

    public void undo() {
        if(undoStack.isEmpty()) return;

        Action action = undoStack.pop();
        redoStack.push(action);

        if (action.isInsert) {
            for(int i = 0; i < action.text.length(); i++) {
                left.pop();
            }
        } else {
            for (int i = 0; i < action.text.length(); i++) {
                left.push(action.text.charAt(i));
            }
        }
    }

    public void redo() {
        if (redoStack.isEmpty()) return;

        Action action = redoStack.pop();
        undoStack.push(action);

        if (action.isInsert) {
            for(int i = 0; i < action.text.length(); i++) {
                left.push(action.text.charAt(i));
            }
        } else {
            for (int i = 0; i < action.text.length(); i++) {
                left.pop();
            }
        }
    }

    @Override
    public String toString() {
        // Debug helper: Show full text
        return left + "|" + right;
    }
}
