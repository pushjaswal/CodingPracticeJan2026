package org.example.waymo;

import org.example.openai.cleanup.CommandHandler;

import java.util.*;

/**
 * Waymo has a service center where cars come in for maintenance. Each service bay can only
 * handle one car at a time for a specific service type. When a car arrives:
 *
 * - If the service bay for its service type is free, service starts immediately
 * - If busy, the car waits in a queue for that service type
 * - Cars are serviced in arrival order within each service type
 *
 * Given a list of service requests, return the completion order of all cars.
 */

public class CarServiceScheduler {

    static class ServiceRequest {
        String carId;
        String serviceType;
        int arrivalTime;
        int duration;

        public ServiceRequest(String carId, String serviceType, int arrivalTime, int duration) {
            this.carId = carId;
            this.serviceType = serviceType;
            this.arrivalTime = arrivalTime;
            this.duration = duration;
        }
    }

    static class Completion {
        int time;
        String carId;
        Completion(int time, String carId) {
            this.time = time;
            this.carId = carId;
        }
    }

    public List<String> getCompletionOrder(List<ServiceRequest> requests) {

        List<ServiceRequest> sorted = new ArrayList<>(requests);
        sorted.sort(Comparator.comparingInt(a -> a.arrivalTime));

        Map<String, Integer> serviceAvailableAt = new HashMap<>();

        List<Completion> completions = new ArrayList<>();

        for(ServiceRequest req: sorted) {
            int availableAt = serviceAvailableAt.getOrDefault(req.serviceType, 0);
            int startTime = Math.max(req.arrivalTime, availableAt);
            int completionTime = startTime + req.duration;

            serviceAvailableAt.put(req.serviceType, completionTime);
            completions.add(new Completion(completionTime, req.carId));
        }

        completions.sort((a, b) -> {
            if(a.time != b.time) return a.time - b.time;
            return a.carId.compareTo(b.carId);
        });

        return completions.stream().map(c -> c.carId).toList();
    }

    public static void main(String[] args) {
        CarServiceScheduler serviceScheduler = new CarServiceScheduler();
        ServiceRequest request1 = new ServiceRequest("car1", "oil_change", 0, 3);
        ServiceRequest request2 = new ServiceRequest("car2", "tire_rotation", 1, 2);
        ServiceRequest request3 = new ServiceRequest("car3", "oil_change", 2, 2);
        ServiceRequest request4 = new ServiceRequest("car4", "tire_rotation", 2, 1);

        System.out.println(serviceScheduler.getCompletionOrder(List.of(request1, request2, request3, request4)));
    }
}
