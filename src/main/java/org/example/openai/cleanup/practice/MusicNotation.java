package org.example.openai.cleanup.practice;

import java.util.*;

public class MusicNotation {

    public static String convertToNotation(String input) {
        String[] parts = input.split(" ");
        String instrument = parts[0];

        int[] beats = new int[parts.length - 1];

        for(int i = 1; i < parts.length; i++) {
            beats[i - 1] = Integer.parseInt(parts[i]);
        }

        List<String> notes = new ArrayList<>();
        int i = 0;

        while (i < beats.length) {
            if(beats[i] == 1) {
                int duration = 1;
                int j = i + 1;
                while (j < beats.length && beats[j] == 0) {
                    duration++;
                    j++;
                }

                int noteValue = durationToNoteValue(duration);
                notes.add(instrument + noteValue);
                i = j;
            } else {
                i++;
            }
        }
        return String.join(" ", notes);
    }

    public static String convertMultiple(String... inputs) {

        Map<String, int[]> instruments = new LinkedHashMap<>();
        int maxLen = 0;

        for(String input: inputs) {
            String[] parts = input.split(" ");
            String name = parts[0];

            int[] beats = new int[parts.length - 1];
            for(int i = 1; i < parts.length; i++) {
                beats[i - 1] = Integer.parseInt(parts[i]);
            }
            instruments.put(name, beats);
            maxLen = Math.max(maxLen, beats.length);
        }

        // Find all notes: Map<startBeat, Map<duration, List<instruments>>>
        Map<Integer, Map<Integer, List<String>>> notesByBeat = new TreeMap<>();

        for(Map.Entry<String, int[]> entry: instruments.entrySet()) {
            String name = entry.getKey();
            int[] beats = entry.getValue();

            int i = 0;
            while (i < beats.length) {
                if(beats[i] == 1) {
                    int duration = 1;
                    int j = i + 1;
                    while (j < beats.length && beats[j] == 0) {
                        duration++;
                        j++;
                    }

                    notesByBeat
                            .computeIfAbsent(i,  k -> new HashMap<>())
                            .computeIfAbsent(duration, k -> new ArrayList<>())
                            .add(name);

                    i = j;
                } else {
                    i++;
                }
            }
        }

        List<String> result = new ArrayList<>();

        for(Map.Entry<Integer, Map<Integer, List<String>>> beatEntry: notesByBeat.entrySet()) {
            for(Map.Entry<Integer, List<String>> durEntry: beatEntry.getValue().entrySet()) {
                int duration = durEntry.getKey();
                List<String> names = durEntry.getValue();
                int noteValue = 4 / duration;

                if(names.size() == 1) {
                    result.add(names.getFirst() + noteValue);
                } else {
                    result.add("[" + String.join(",", names) + "]" + noteValue);
                }
            }
        }
        return String.join(" ", result);
    }

    private static int durationToNoteValue(int beats) {
        return (int) (4.0 / beats);
    }

    public static void main(String[] args) {
        System.out.println(convertToNotation("a 1 0 1 1"));
        // Output: a2 a4 a4

        System.out.println(convertMultiple("a 1 0 1 1", "b 0 0 1 0"));
        // Output: a2 [a,b]4 a4

        System.out.println(convertMultiple("a 1 0 1 1", "b 0 0 1 1"));
// Now both have quarter notes at beat 2 → [a,b]4
    }
}
