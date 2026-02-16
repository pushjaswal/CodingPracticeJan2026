package org.example.atlassian;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

class SnakeGame {

    public record Point(int row, int col){}
    private final Deque<Point> body;
    private final Set<Point> lookup;
    private final int width;
    private final int height;
    private final int[][] foods;
    private Point currLocation;
    private int foodIndex;
    private int currScore;

    public SnakeGame(int width, int height, int[][] foods) {
        this.width = width;
        this.height = height;
        this.foods = foods;
        foodIndex = 0;
        currScore = 0;
        body = new ArrayDeque<>();
        lookup = new HashSet<>();
        currLocation = new Point(0,0);
        body.offerLast(currLocation);
        lookup.add(currLocation);
    }

    public int move(String direction) {
        int newRow = currLocation.row;
        int newCol = currLocation.col;

        switch (direction.toLowerCase()) {
            case "u" -> newRow--;
            case "d" -> newRow++;
            case "l" -> newCol--;
            case "r" -> newCol++;
            default -> {return -1;}
        }

        if (newRow < 0 || newCol < 0 || newRow >= height || newCol >= width) return -1;

        return processMove(new Point(newRow, newCol));

    }

    private int processMove(Point point) {

        boolean isEating = foodIndex < foods.length &&
                point.row == foods[foodIndex][0] &&
                point.col == foods[foodIndex][1];

        if(isEating) {
            if(!lookup.add(point)) return -1;
            foodIndex++;
            currScore++;
        } else {
            lookup.remove(body.pollLast());
            if(!lookup.add(point)) return -1;
        }
        body.offerFirst(point);
        currLocation = point;
        return currScore;
    }
}
