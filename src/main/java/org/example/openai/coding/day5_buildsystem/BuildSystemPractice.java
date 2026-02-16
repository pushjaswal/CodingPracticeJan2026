package org.example.openai.coding.day5_buildsystem;

import java.util.*;
import java.util.Map.Entry;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Day 5: In-Memory Build System (Mock Interview) Task: Execute a target task
 * and its dependencies in parallel.
 */
public class BuildSystemPractice {

    static class Task {

        String id;
        List<String> dependencies = new ArrayList<>();
        Runnable action;

        public Task(String id, Runnable action) {
            this.id = id;
            this.action = action;
        }

        public void addDependency(String depId) {
            dependencies.add(depId);
        }
    }

    static class BuildSystem {

        Map<String, Task> tasks = new HashMap<>();

        public void addTask(Task t) {
            tasks.put(t.id, t);
        }

        public void build(String targetId) {
            Map<String, List<String>> reverseGraph = new HashMap<>();
            Map<String, AtomicInteger> inDegree = new HashMap<>();

            for(Task task: tasks.values()) {
                for(String dependency: task.dependencies) {
                    reverseGraph.computeIfAbsent(dependency, k -> new ArrayList<>()).add(task.id);
                    inDegree.computeIfAbsent(task.id, k -> new AtomicInteger(0)).incrementAndGet();
                }
            }

            Queue<String> queue = new LinkedList<>();
            for(Task task: tasks.values()) {
                int count = inDegree.containsKey(task.id) ? inDegree.get(task.id).get() : 0;
                if(count == 0) queue.add(task.id);
            }

            ExecutorService executor = Executors.newCachedThreadPool();
            CountDownLatch latch = new CountDownLatch(1);
            for(String taskId: queue) {
                runTask(taskId, executor, reverseGraph, inDegree, latch, targetId);
            }
            try {
                latch.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            executor.shutdown();
        }

        private void runTask(String id,
                             ExecutorService executor,
                             Map<String, List<String>> reverseGraph,
                             Map<String, AtomicInteger> inDegree,
                             CountDownLatch latch,
                             String targetId) {
            executor.submit(() -> {
                try {
                    tasks.get(id).action.run();

                    if (reverseGraph.containsKey(id)) {
                        for(String dependentId: reverseGraph.get(id)) {
                            if (inDegree.get(dependentId).decrementAndGet() == 0) {
                                runTask(dependentId, executor, reverseGraph, inDegree, latch, targetId);
                            }
                         }
                    }

                    if (id.equals(targetId)) {
                        latch.countDown();
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            });

        }
    }

    // --- Simulation ---
    public static void main(String[] args) {
        BuildSystem system = new BuildSystem();

        system.addTask(new Task("D", () -> sleep(500, "Compiling Core D")));

        Task b = new Task("B", () -> sleep(500, "Compiling Module B"));
        b.addDependency("D");
        system.addTask(b);

        Task c = new Task("C", () -> sleep(1000, "Compiling Module C"));
        c.addDependency("D");
        system.addTask(c);

        Task a = new Task("A", () -> sleep(100, "Linking App A"));
        a.addDependency("B");
        a.addDependency("C");
        system.addTask(a);

        System.out.println("--- Starting Build (Target: A) ---");
        long start = System.currentTimeMillis();
        system.build("A");
        System.out.println("--- Build Complete in " + (System.currentTimeMillis() - start) + "ms ---");
    }

    static void sleep(int ms, String msg) {
        System.out.println("[" + System.currentTimeMillis() % 10000 + "] Start: " + msg);
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
        }
        System.out.println("[" + System.currentTimeMillis() % 10000 + "] Done:  " + msg);
    }
}
