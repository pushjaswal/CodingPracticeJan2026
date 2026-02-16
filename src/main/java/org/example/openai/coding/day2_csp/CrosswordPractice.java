package org.example.openai.coding.day2_csp;

import java.util.ArrayList;
import java.util.List;

/**
 * Bonus: Crossword Generation Logic (CSP Application)
 *
 * Mapping Sudoku -> Crossword: 1. Variable: A "Slot" (startRow, startCol,
 * length, direction). 2. Domain: List of words from Dictionary that match
 * length. 3. Constraint: Intersecting slots must have matching letters.
 *
 * Optimization (MRV): Always pick the Slot that has the FEWEST matching
 * candidate words left.
 */
public class CrosswordPractice {

    static class Slot {

        int id;
        int row, col;
        int length;
        boolean isVertical;
        String assignedWord = null;

        public Slot(int id, int row, int col, int length, boolean isVertical) {
            this.id = id;
            this.row = row;
            this.col = col;
            this.length = length;
            this.isVertical = isVertical;
        }
    }

    private char[][] grid;
    private List<Slot> slots;
    private List<String> dictionary;

    public CrosswordPractice(int size, List<Slot> slots, List<String> dictionary) {
        this.grid = new char[size][size];
        this.slots = slots;
        this.dictionary = dictionary;
        // Init grid with empty chars
        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                grid[i][j] = '#';
            }
        }
        // Mark slots as empty space
        for (Slot s : slots) {
            for (int k = 0; k < s.length; k++) {
                int r = s.isVertical ? s.row + k : s.row;
                int c = s.isVertical ? s.col : s.col + k;
                grid[r][c] = '.';
            }
        }
    }

    public boolean solve() {
        // 1. SELECT VARIABLE (MRV Optimization)
        // Find the unassigned slot that has the FEWEST valid words in the dictionary.
        Slot bestSlot = findBestSlot(); // <--- This is where the magic happens

        if (bestSlot == null) {
            return true; // All assigned!
        }
        // 2. TRY VALUES (LCV Optimization could go here)
        List<String> candidates = getValidWordsForSlot(bestSlot);

        for (String word : candidates) {
            // Apply assignment
            bestSlot.assignedWord = word;
            writeToGrid(bestSlot, word);

            // Recurse
            if (solve()) {
                return true;
            }

            // Backtrack
            clearFromGrid(bestSlot);
            bestSlot.assignedWord = null;
        }

        return false;
    }

    // The MRV Heuristic
    private Slot findBestSlot() {
        Slot best = null;
        int minCandidates = Integer.MAX_VALUE;

        for (Slot slot : slots) {
            if (slot.assignedWord == null) {
                // How many words from dictionary fit here AND match current grid letters?
                int count = countValidCandidates(slot);

                if (count == 0) {
                    return null; // Dead end! (Forward Checking equivalent)
                }
                if (count < minCandidates) {
                    minCandidates = count;
                    best = slot;
                }
            }
        }
        return best; // Returns slot with FEWEST options (Fail Fast)
    }

    // Count how many words fit the slot's constraints (Length + Patterns)
    private int countValidCandidates(Slot slot) {
        int count = 0;
        for (String word : dictionary) {
            if (word.length() != slot.length) {
                continue;
            }
            if (matchesGrid(slot, word)) {
                count++;
            }
        }
        return count;
    }

    // Check intersection constraints
    private boolean matchesGrid(Slot slot, String word) {
        for (int k = 0; k < slot.length; k++) {
            int r = slot.isVertical ? slot.row + k : slot.row;
            int c = slot.isVertical ? slot.col : slot.col + k;

            // If grid has a letter (from crossing word), we MUST match it
            if (grid[r][c] != '.' && grid[r][c] != word.charAt(k)) {
                return false;
            }
        }
        return true;
    }

    private void writeToGrid(Slot slot, String word) {
        for (int k = 0; k < slot.length; k++) {
            int r = slot.isVertical ? slot.row + k : slot.row;
            int c = slot.isVertical ? slot.col : slot.col + k;
            grid[r][c] = word.charAt(k);
        }
    }

    private void clearFromGrid(Slot slot) {
        // Tricky: When clearing, don't erase letters strictly needed by CROSSING words.
        // Simplified: Just reset to '.' or recalculate. 
        // For interview, rebuilding from 'assignedWord' state is safer.
        // Implementation omitted for brevity.
    }

    private List<String> getValidWordsForSlot(Slot slot) {
        List<String> valid = new ArrayList<>();
        for (String word : dictionary) {
            if (word.length() == slot.length && matchesGrid(slot, word)) {
                valid.add(word);
            }
        }
        return valid;
    }
}
