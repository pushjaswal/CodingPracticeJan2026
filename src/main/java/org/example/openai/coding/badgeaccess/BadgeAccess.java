package org.example.openai.coding.badgeaccess;

import java.util.*;

public class BadgeAccess {

    private static final String ENTER = "enter";
    private static final String EXIT = "exit";

    /**
     * Given a list of badge records, find: 1. Employees who entered but did not
     * exit (Missing Exit). 2. Employees who exited but did not enter (Missing
     * Enter).
     *
     * Input: [ ["Paul", "enter"], ["Paul", "exit"], ["Paul", "exit"], ["John",
     * "enter"] ]
     *
     * Output should be a Map or customized result containing two lists.
     */
    public Map<String, List<String>> findMismatchedEntries(String[][] records) {
        Set<String> set = new HashSet<>();
        Map<String, List<String>> result = new HashMap<>();
        result.put(ENTER, new ArrayList<>());
        result.put(EXIT, new ArrayList<>());
        for(String[] record: records) {
            if(record[1].equals(ENTER))
                if(!set.add(record[0]))
                    result.get(ENTER).add(record[0]);
             else if(!set.remove(record[0]))
                 result.get(EXIT).add(record[0]);
        }
        for(String name: set) {
            result.get(ENTER).add(name);
        }
        return result;
    }
}
