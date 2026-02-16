package org.example.openai.coding.snapshot;

import java.util.*;

public class SocialGraph {

    // Current state: user -> set of users they follow
    private Map<Integer, Set<Integer>> followees = new HashMap<>();
    // Reverse index: user -> set of users who follow them
    private Map<Integer, Set<Integer>> followers = new HashMap<>();

    // Snapshots: snapshot_id -> copy of followees at that time
    private List<Map<Integer, Set<Integer>>> snapshots = new ArrayList<>();

    // ========== Part 1: Follow System with Snapshots ==========

    public void follow(int a, int b) {
        // a follows b
        followees.computeIfAbsent(a, k -> new HashSet<>()).add(b);
        followers.computeIfAbsent(b, k -> new HashSet<>()).add(a);
    }

    public void unfollow(int a, int b) {
        // a unfollows b
        if (followees.containsKey(a)) {
            followees.get(a).remove(b);
        }
        if (followers.containsKey(b)) {
            followers.get(b).remove(a);
        }
    }

    public int snapshot() {
        // Deep copy current state
        Map<Integer, Set<Integer>> copy = new HashMap<>();
        for (Map.Entry<Integer, Set<Integer>> entry : followees.entrySet()) {
            copy.put(entry.getKey(), new HashSet<>(entry.getValue()));
        }
        snapshots.add(copy);
        return snapshots.size() - 1;  // Return snapshot ID (0-indexed)
    }

    public boolean isFollowing(int a, int b, int snapshotId) {
        if (snapshotId < 0 || snapshotId >= snapshots.size()) {
            throw new IllegalArgumentException("Invalid snapshot ID");
        }

        Map<Integer, Set<Integer>> snap = snapshots.get(snapshotId);
        return snap.containsKey(a) && snap.get(a).contains(b);
    }

    // ========== Part 2: Query Followers/Followees by Snapshot ==========

    public List<Integer> getFollowers(int b, int snapshotId) {
        if (snapshotId < 0 || snapshotId >= snapshots.size()) {
            throw new IllegalArgumentException("Invalid snapshot ID");
        }

        Map<Integer, Set<Integer>> snap = snapshots.get(snapshotId);
        List<Integer> result = new ArrayList<>();

        // Find all users who follow b in this snapshot
        for (Map.Entry<Integer, Set<Integer>> entry : snap.entrySet()) {
            if (entry.getValue().contains(b)) {
                result.add(entry.getKey());
            }
        }

        return result;
    }

    public List<Integer> getFollowees(int a, int snapshotId) {
        if (snapshotId < 0 || snapshotId >= snapshots.size()) {
            throw new IllegalArgumentException("Invalid snapshot ID");
        }

        Map<Integer, Set<Integer>> snap = snapshots.get(snapshotId);

        if (!snap.containsKey(a)) {
            return new ArrayList<>();
        }

        return new ArrayList<>(snap.get(a));
    }

    // ========== Part 3: Follow Recommendation ==========

    /**
     * Recommend users to follow based on "friends of friends"
     *
     * Algorithm:
     * 1. Get all users that 'a' follows
     * 2. For each of those users, get who THEY follow
     * 3. Count how many times each candidate appears
     * 4. Exclude users 'a' already follows and 'a' themselves
     * 5. Return top k by count
     */
    public List<Integer> recommendNewFollow(int a, int snapshotId, int k) {
        if (snapshotId < 0 || snapshotId >= snapshots.size()) {
            throw new IllegalArgumentException("Invalid snapshot ID");
        }

        Map<Integer, Set<Integer>> snap = snapshots.get(snapshotId);

        // Get who 'a' follows
        Set<Integer> aFollows = snap.getOrDefault(a, Collections.emptySet());

        // Count candidates: user -> count of mutual connections
        Map<Integer, Integer> candidateCounts = new HashMap<>();

        for (int friend : aFollows) {
            // Get who this friend follows
            Set<Integer> friendFollows = snap.getOrDefault(friend, Collections.emptySet());

            for (int candidate : friendFollows) {
                // Skip if 'a' already follows them or if it's 'a' themselves
                if (candidate == a || aFollows.contains(candidate)) {
                    continue;
                }
                candidateCounts.merge(candidate, 1, Integer::sum);
            }
        }

        // Sort by count descending, take top k
        List<Map.Entry<Integer, Integer>> sorted = new ArrayList<>(candidateCounts.entrySet());
        sorted.sort((e1, e2) -> e2.getValue().compareTo(e1.getValue()));

        List<Integer> result = new ArrayList<>();
        for (int i = 0; i < Math.min(k, sorted.size()); i++) {
            result.add(sorted.get(i).getKey());
        }

        return result;
    }

    public static void main(String[] args) {
        SocialGraph graph = new SocialGraph();

        // ========== Part 1 Tests ==========
        System.out.println("=== Part 1: Follow System with Snapshots ===\n");

        // Build social graph
        graph.follow(1, 2);  // User 1 follows User 2
        graph.follow(1, 3);  // User 1 follows User 3
        graph.follow(2, 3);  // User 2 follows User 3
        graph.follow(3, 4);  // User 3 follows User 4

        // Take snapshot 0
        int snap0 = graph.snapshot();
        System.out.println("Snapshot 0 taken: " + snap0);

        // Make changes
        graph.follow(1, 4);  // User 1 now follows User 4
        graph.unfollow(1, 2); // User 1 unfollows User 2

        // Take snapshot 1
        int snap1 = graph.snapshot();
        System.out.println("Snapshot 1 taken: " + snap1);

        // Test isFollowing
        System.out.println("\nisFollowing tests:");
        System.out.println("1 following 2 at snap0? " + graph.isFollowing(1, 2, snap0)); // true
        System.out.println("1 following 2 at snap1? " + graph.isFollowing(1, 2, snap1)); // false
        System.out.println("1 following 4 at snap0? " + graph.isFollowing(1, 4, snap0)); // false
        System.out.println("1 following 4 at snap1? " + graph.isFollowing(1, 4, snap1)); // true

        // ========== Part 2 Tests ==========
        System.out.println("\n=== Part 2: Query Followers/Followees ===\n");

        System.out.println("Followers of 3 at snap0: " + graph.getFollowers(3, snap0)); // [1, 2]
        System.out.println("Followees of 1 at snap0: " + graph.getFollowees(1, snap0)); // [2, 3]
        System.out.println("Followees of 1 at snap1: " + graph.getFollowees(1, snap1)); // [3, 4]

        // ========== Part 3 Tests ==========
        System.out.println("\n=== Part 3: Follow Recommendation ===\n");

        // Setup a richer graph for recommendations
        SocialGraph recGraph = new SocialGraph();

        // User 1 follows: 2, 3
        recGraph.follow(1, 2);
        recGraph.follow(1, 3);

        // User 2 follows: 4, 5, 6
        recGraph.follow(2, 4);
        recGraph.follow(2, 5);
        recGraph.follow(2, 6);

        // User 3 follows: 4, 5, 7
        recGraph.follow(3, 4);
        recGraph.follow(3, 5);
        recGraph.follow(3, 7);

        int recSnap = recGraph.snapshot();

        // Recommend for user 1
        // Friends of friends: 4 (count=2), 5 (count=2), 6 (count=1), 7 (count=1)
        List<Integer> recommendations = recGraph.recommendNewFollow(1, recSnap, 3);
        System.out.println("Recommendations for user 1 (top 3): " + recommendations);
        // Expected: [4, 5, ...] or [5, 4, ...] (both have count 2)

        // Detailed breakdown
        System.out.println("\nBreakdown:");
        System.out.println("User 1 follows: " + recGraph.getFollowees(1, recSnap));
        System.out.println("User 2 follows: " + recGraph.getFollowees(2, recSnap));
        System.out.println("User 3 follows: " + recGraph.getFollowees(3, recSnap));
        System.out.println("Candidates: 4 (via 2,3), 5 (via 2,3), 6 (via 2), 7 (via 3)");
    }
}
