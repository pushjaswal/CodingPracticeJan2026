package org.example.waymo;

/**
 * Now BOTH constraints apply:
 * 1. A car can only do one service at a time
 * 2. A service bay can only serve one car at a time (per service type)
 */
public class DualConstraintScheduler {

    static class ServiceEvent {
        String carId;
        String serviceType;
        int timestamp;
        int duration;

        public ServiceEvent(String carId, String serviceType, int timestamp, int duration) {
            this.carId = carId;
            this.serviceType = serviceType;
            this.timestamp = timestamp;
            this.duration = duration;
        }

        public int getEndTime() {
            return timestamp + duration;
        }

        @Override
        public String toString() {
            return "ServiceEvent{" +
                    "carId='" + carId + '\'' +
                    ", serviceType='" + serviceType + '\'' +
                    ", timestamp=" + timestamp +
                    ", duration=" + duration +
                    '}';
        }
    }



}
