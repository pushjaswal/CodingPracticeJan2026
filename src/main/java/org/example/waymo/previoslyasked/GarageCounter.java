package org.example.waymo.previoslyasked;

class GarageCounter {
    public int[] garageCounter(int N, int[][] tickets) {
        int[] result = new int[N];

        // Track net change at each timestamp
        int[] changes = new int[N + 2];  // +2 for safety (exits can be at N+1)

        for (int[] ticket : tickets) {
            int entry = ticket[0];
            int exit = ticket[1];

            changes[entry]++;      // Car enters at this time
            changes[exit + 1]--;   // Car exits AFTER exit time
        }

        // Compute running count
        int currentCount = 0;
        for (int time = 1; time <= N; time++) {
            currentCount += changes[time];
            result[time - 1] = currentCount;
        }

        return result;
    }
}
