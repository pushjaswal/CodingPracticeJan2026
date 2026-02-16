package org.example.openai.coding.keyvaluestore.timekv;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TimeBasedKVStore {

    public static class Entry {
        int timestamp;
        String value;

        public Entry(String value, int timestamp) {
            this.timestamp = timestamp;
            this.value = value;
        }
    }
    Map<String, List<Entry>> map;

    public TimeBasedKVStore() {
        this.map = new HashMap<>();
    }

    public void set(String key, String value, int timestamp) {
        map.computeIfAbsent(key, k -> new ArrayList<>()).add(new Entry(value, timestamp));
    }

    public String get(String key, int timestamp) {
        List<Entry> entries = map.get(key);
        if (entries == null || entries.isEmpty()) return null;
        return searchValue(timestamp, entries);
    }

    private String searchValue(int timestamp, List<Entry> entries) {

        int left = 0;
        int right = entries.size() - 1;
        String ans = "";

        while (left <= right) {
            int mid = left + (right - left) / 2;

            if(entries.get(mid).timestamp <= timestamp) {
                ans = entries.get(mid).value;
                left = mid + 1;
            } else {
                right = mid - 1;
            }
        }
        return ans;
    }


}
