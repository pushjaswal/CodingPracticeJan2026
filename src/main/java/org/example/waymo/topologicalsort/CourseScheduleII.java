package org.example.waymo.topologicalsort;

import java.util.*;

/**
 * Course Schedule II (LC 210)
 * Problem Statement:
 * There are a total of numCourses courses you have to take, labeled from 0 to numCourses - 1.
 * You are given an array prerequisites where prerequisites[i] = [ai, bi]
 * indicates that you must take course bi first if you want to take course ai.
 * For example, the pair [0, 1] indicates that to take course 0 you have to
 * first take course 1.
 *
 * Return the ordering of courses you should take to finish all courses.
 * If there are many valid answers, return any of them. If it is impossible to
 * finish all courses, return an empty array.
 */
public class CourseScheduleII {

    public static int[] findOrder(int numCourses, int[][] prerequisites) {

        Map<Integer, List<Integer>> adj = new HashMap<>();
        int[] indegrees = new int[numCourses];

        for(int[] prereq: prerequisites) {
            int to = prereq[0];
            int from = prereq[1];
            adj.computeIfAbsent(from, k -> new ArrayList<>()).add(to);
            indegrees[to]++;
        }

        Queue<Integer> queue = new LinkedList<>();
        for(int i = 0; i < indegrees.length; i++) {
            if(indegrees[i] == 0) queue.offer(i);
        }

        int[] result = new int[numCourses];
        int index = 0;

        while(!queue.isEmpty()) {
            int course = queue.poll();
            result[index++] = course;

            for(int neighbor: adj.getOrDefault(course, Collections.emptyList())) {
                indegrees[neighbor]--;
                if (indegrees[neighbor] == 0) {
                    queue.offer(neighbor);
                }
            }
        }

        return numCourses == index ? result : new int[]{};

    }

    public static void main(String[] args) {

        System.out.println(Arrays.toString(
                findOrder(4, new int[][]{{1,0},{2,0},{3,1},{3,2}})
        ));

        System.out.println(Arrays.toString(
                findOrder(4, new int[][]{})
        ));

        System.out.println(Arrays.toString(
                findOrder(4, new int[][]{{1,0},{2,0},{3,1},{1,3},{3,2}})
        ));
    }
}
