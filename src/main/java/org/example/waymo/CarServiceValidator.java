package org.example.waymo;

import java.util.*;

public class CarServiceValidator {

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

    public List<ServiceEvent> getValidSchedule(List<ServiceEvent> events) {

        Map<String, Integer> carLastEndTime = new HashMap<>();

        List<ServiceEvent> validEvents = new ArrayList<>();

        Collections.sort(events, Comparator.comparingInt(a -> a.timestamp));

        for(ServiceEvent event: events) {
            String carId = event.carId;
            int currentStart = event.timestamp;

            if(!carLastEndTime.containsKey(carId) || carLastEndTime.get(carId) <= currentStart) {
                validEvents.add(event);
                carLastEndTime.put(carId, event.getEndTime());
            }
        }
        return validEvents;
    }

    public static void main(String[] args) {
        CarServiceValidator validator = new CarServiceValidator();

        ServiceEvent event1 = new ServiceEvent("C1", "OIL_CHANGE", 100, 30);
        ServiceEvent event2 = new ServiceEvent("C1", "TIRE_ROTATION", 110, 20);
        ServiceEvent event3 = new ServiceEvent("C1", "OIL_CHANGE", 150, 30);
        ServiceEvent event4 = new ServiceEvent("C2", "OIL_CHANGE", 100, 30);

        List<ServiceEvent> list = new ArrayList<>();
        list.add(event1);
        list.add(event2);
        list.add(event3);
        list.add(event4);

        System.out.println(validator.getValidSchedule(list));
    }

}
