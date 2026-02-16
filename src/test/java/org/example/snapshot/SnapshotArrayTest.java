package org.example.snapshot;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SnapshotArrayTest {

    @Test
    void testBasicSnapshot() {
        SnapshotArray snapshotArr = new SnapshotArray(3); // length 3
        snapshotArr.set(0, 5);
        int snapId0 = snapshotArr.snap(); // snapId = 0

        snapshotArr.set(0, 6);
        int snapId1 = snapshotArr.snap(); // snapId = 1

        // At snap 0, index 0 was 5
        assertEquals(5, snapshotArr.get(0, snapId0));

        // At snap 1, index 0 was 6
        assertEquals(6, snapshotArr.get(0, snapId1));
    }

    @Test
    void testBinarySearchFloorLogic() {
        // Essential test: If I query snap_id 2, but the last update was at snap_id 0,
        // it should return the value from snap_id 0.

        SnapshotArray snapshotArr = new SnapshotArray(1);
        snapshotArr.set(0, 50);
        int snapId0 = snapshotArr.snap(); // 0 is taken. Next updates are for snap 1

        int snapId1 = snapshotArr.snap(); // 1 taken (no changes).
        int snapId2 = snapshotArr.snap(); // 2 taken (no changes).

        // Get value at snap 2. Should find floor (snap 0).
        assertEquals(50, snapshotArr.get(0, snapId2));
    }

    @Test
    void testInitialValues() {
        // Initially all 0
        SnapshotArray snapshotArr = new SnapshotArray(2);
        assertEquals(0, snapshotArr.get(0, 0));
        assertEquals(0, snapshotArr.get(1, 0));
    }
}
