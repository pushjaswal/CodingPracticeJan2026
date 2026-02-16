package org.example.waymo.previoslyasked;

import java.util.*;

public class RoadSpeedTracker {

    public class Road {
        int start;
        int end;
        int speed;
        long timeStamp;

        Road(int start, int end, int speed, long timeStamp) {
            this.start = start;
            this.end = end;
            this.speed = speed;
            this.timeStamp = timeStamp;
        }

        boolean contains(int position) {
            return position >= start && position <= end;
        }
    }

    private final TreeMap<Integer, List<Road>> roadsByStart;
    private long currentTime;


    RoadSpeedTracker() {
        roadsByStart = new TreeMap<>();
        currentTime = 0;
    }

    public void addRoad(int start, int end, int speed) {
        Road road = new Road(start, end, speed, currentTime++);

        roadsByStart.putIfAbsent(start, new ArrayList<>());
        roadsByStart.get(start).add(road);

    }

    public void removeRoad(int start, int end) {
        if(!roadsByStart.containsKey(start)) return;

        List<Road> roads = roadsByStart.get(start);

        for(int i = roads.size() - 1; i >= 0; i--) {
            Road road = roads.get(i);
            if(road.start == start && road.end == end){
                roads.remove(i);
                break;
            }
        }

        if(roads.isEmpty()) roadsByStart.remove(start);
    }

    public int getSpeed(int position) {
        long maxTimeStamp = -1;
        int speed = -1;

        for(Map.Entry<Integer, List<Road>> entry: roadsByStart.headMap(position + 1).entrySet()) {
            for(Road road: entry.getValue()) {
                if(road.contains(position) && road.timeStamp > maxTimeStamp) {
                    maxTimeStamp = road.timeStamp;
                    speed = road.speed;
                }
            }
        }
        return speed;
    }

    public int getMaxSpeed(int start, int end) {
        int maxSpeed = -1;

        for(Map.Entry<Integer, List<Road>> entry: roadsByStart.headMap(end + 1).entrySet()) {
            for(Road road: entry.getValue()) {
                if(road.end >= start) {
                    int overlapStart = Math.max(start, road.start);
                    int overlapEnd = Math.min(end, road.end);

                    int speedAtPoint = getSpeed(overlapStart);
                    if(speedAtPoint != -1) {
                        maxSpeed = Math.max(maxSpeed, speedAtPoint);
                    }
                }
            }
        }
        return maxSpeed;
    }

    public static void main(String[] args) {
        // Test 1
        System.out.println("=== Test 1 ===");
        RoadSpeedTracker tracker1 = new RoadSpeedTracker();

        tracker1.addRoad(0, 10, 50);
        System.out.println("getSpeed(5): " + tracker1.getSpeed(5));   // 50
        System.out.println("getSpeed(15): " + tracker1.getSpeed(15)); // -1

        tracker1.addRoad(5, 15, 60);
        System.out.println("getSpeed(5): " + tracker1.getSpeed(5));   // 60
        System.out.println("getSpeed(3): " + tracker1.getSpeed(3));   // 50
        System.out.println("getSpeed(12): " + tracker1.getSpeed(12)); // 60

        System.out.println("getMaxSpeed(0, 20): " + tracker1.getMaxSpeed(0, 20)); // 60

        // Test 2
        System.out.println("\n=== Test 2 ===");
        RoadSpeedTracker tracker2 = new RoadSpeedTracker();

        tracker2.addRoad(0, 10, 50);
        tracker2.addRoad(5, 15, 60);
        tracker2.addRoad(3, 7, 40);

        System.out.println("getSpeed(5): " + tracker2.getSpeed(5));   // 40
        System.out.println("getSpeed(2): " + tracker2.getSpeed(2));   // 50
        System.out.println("getSpeed(8): " + tracker2.getSpeed(8));   // 60

        tracker2.removeRoad(3, 7);
        System.out.println("After remove:");
        System.out.println("getSpeed(5): " + tracker2.getSpeed(5));   // 60
    }
}
