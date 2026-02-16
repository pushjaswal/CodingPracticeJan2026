package org.example.openai.coding.epidemic;

import java.util.*;

/**
 * Part 4: Sparse grid implementation for billions of cells.
 *
 * Key insight: Instead of storing the entire grid (impossible for billions of cells),
 * we only track:
 * 1. Currently infected cells
 * 2. Immune cells
 * 3. The "frontier" - uninfected neighbors of infected cells
 *
 * This reduces memory from O(rows × cols) to O(infected + frontier)
 */
public class SparseEpidemic {

    private Set<Long> infected = new HashSet<>();
    private Set<Long> immune = new HashSet<>();
    private Map<Long, Integer> infectedDays = new HashMap<>();

    private int threshold;        // T: min infected neighbors to spread
    private int immuneAfterDays;  // D: days until infected becomes immune (0 = never)

    // 8 directions (including diagonals)
    private static final int[][] DIRS = {
        {-1,-1}, {-1,0}, {-1,1},
        {0,-1},          {0,1},
        {1,-1},  {1,0},  {1,1}
    };

    public SparseEpidemic(int threshold, int immuneAfterDays) {
        this.threshold = threshold;
        this.immuneAfterDays = immuneAfterDays;
    }

    /**
     * Encode (row, col) into a single long for efficient Set/Map storage.
     * This allows us to use coordinates up to ~2 billion in each dimension.
     */
    private long encode(long r, long c) {
        return (r << 32) | (c & 0xFFFFFFFFL);
    }

    /**
     * Decode a position back to (row, col)
     */
    private long[] decode(long pos) {
        return new long[] { pos >> 32, (int) pos };
    }

    public void addInfected(long r, long c) {
        long pos = encode(r, c);
        infected.add(pos);
        infectedDays.put(pos, 1);
    }

    public void addImmune(long r, long c) {
        immune.add(encode(r, c));
    }

    public int simulateUntilStable() {
        int days = 0;

        while (true) {
            // Step 1: Find all candidates (uninfected neighbors of infected cells)
            // This is the "frontier" - only cells that could potentially get infected
            Map<Long, Integer> candidates = new HashMap<>();

            for (long pos : infected) {
                long[] rc = decode(pos);
                long r = rc[0], c = rc[1];

                for (int[] d : DIRS) {
                    long nr = r + d[0];
                    long nc = c + d[1];
                    long neighborPos = encode(nr, nc);

                    // Skip if already infected or immune
                    if (!infected.contains(neighborPos) && !immune.contains(neighborPos)) {
                        // Count how many infected neighbors this candidate has
                        candidates.merge(neighborPos, 1, Integer::sum);
                    }
                }
            }

            // Step 2: Determine new infections (candidates with >= T infected neighbors)
            Set<Long> newInfected = new HashSet<>();
            for (Map.Entry<Long, Integer> entry : candidates.entrySet()) {
                if (entry.getValue() >= threshold) {
                    newInfected.add(entry.getKey());
                }
            }

            // Step 3: Update infection days and find newly immune (Part 3)
            Set<Long> newImmune = new HashSet<>();
            if (immuneAfterDays > 0) {
                for (long pos : infected) {
                    int dayCount = infectedDays.get(pos) + 1;
                    infectedDays.put(pos, dayCount);

                    if (dayCount > immuneAfterDays) {
                        newImmune.add(pos);
                    }
                }
            }

            // Step 4: Check if anything changed - if not, we've stabilized
            if (newInfected.isEmpty() && newImmune.isEmpty()) {
                break;
            }

            // Step 5: Apply changes
            for (long pos : newInfected) {
                infected.add(pos);
                infectedDays.put(pos, 1);
            }

            for (long pos : newImmune) {
                infected.remove(pos);
                infectedDays.remove(pos);
                immune.add(pos);
            }

            days++;
        }

        return days;
    }

    public int getInfectedCount() { return infected.size(); }
    public int getImmuneCount() { return immune.size(); }
    public Set<Long> getInfected() { return Collections.unmodifiableSet(infected); }
    public Set<Long> getImmune() { return Collections.unmodifiableSet(immune); }

    /**
     * Print a small region of the grid for debugging
     */
    public void printRegion(long startR, long startC, int height, int width) {
        for (long r = startR; r < startR + height; r++) {
            StringBuilder sb = new StringBuilder();
            for (long c = startC; c < startC + width; c++) {
                long pos = encode(r, c);
                if (infected.contains(pos)) {
                    sb.append('X');
                } else if (immune.contains(pos)) {
                    sb.append('I');
                } else {
                    sb.append('.');
                }
            }
            System.out.println(sb);
        }
        System.out.println();
    }

    public static void main(String[] args) {
        System.out.println("=== Part 4: Sparse Grid Simulation ===\n");

        // Example 1: Basic sparse simulation
        System.out.println("--- Example 1: Basic spread (T=1, D=0) ---");
        SparseEpidemic sim1 = new SparseEpidemic(1, 0);
        sim1.addInfected(1, 1);

        System.out.println("Initial (5x5 view):");
        sim1.printRegion(0, 0, 5, 5);

        int days1 = sim1.simulateUntilStable();
        System.out.println("After " + days1 + " days:");
        sim1.printRegion(0, 0, 5, 5);
        System.out.println("Infected: " + sim1.getInfectedCount());

        // Example 2: With immune barrier
        System.out.println("--- Example 2: Immune barrier (T=1, D=0) ---");
        SparseEpidemic sim2 = new SparseEpidemic(1, 0);
        sim2.addInfected(0, 0);
        // Create immune wall
        sim2.addImmune(2, 0);
        sim2.addImmune(2, 1);
        sim2.addImmune(2, 2);
        sim2.addImmune(0, 2);
        sim2.addImmune(1, 2);

        System.out.println("Initial (5x5 view):");
        sim2.printRegion(0, 0, 5, 5);

        int days2 = sim2.simulateUntilStable();
        System.out.println("After " + days2 + " days:");
        sim2.printRegion(0, 0, 5, 5);

        // Example 3: Infected becomes immune after D days
        System.out.println("--- Example 3: Infected→Immune after D=2 days (T=1) ---");
        SparseEpidemic sim3 = new SparseEpidemic(1, 2);
        sim3.addInfected(2, 2);

        System.out.println("Initial (5x5 view):");
        sim3.printRegion(0, 0, 5, 5);

        int days3 = sim3.simulateUntilStable();
        System.out.println("After " + days3 + " days:");
        sim3.printRegion(0, 0, 5, 5);
        System.out.println("Final infected: " + sim3.getInfectedCount());
        System.out.println("Final immune: " + sim3.getImmuneCount());

        // Example 4: Demonstrate scale - cells far apart don't interact
        System.out.println("--- Example 4: Scale demonstration ---");
        SparseEpidemic sim4 = new SparseEpidemic(1, 0);
        sim4.addInfected(0, 0);
        sim4.addInfected(1_000_000_000L, 1_000_000_000L);  // 1 billion away!

        System.out.println("Two infected cells 1 billion apart...");
        System.out.println("Initial infected: " + sim4.getInfectedCount());

        // This would be IMPOSSIBLE with a dense grid!
        // Memory for 1B x 1B grid = 10^18 bytes = impossible
        // But sparse approach only stores 2 cells = ~100 bytes

        int days4 = sim4.simulateUntilStable();
        System.out.println("After " + days4 + " days, infected: " + sim4.getInfectedCount());
        System.out.println("(Each infection spreads independently in its local area)");
    }
}
