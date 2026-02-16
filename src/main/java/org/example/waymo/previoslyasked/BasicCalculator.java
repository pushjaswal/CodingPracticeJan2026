package org.example.waymo.previoslyasked;


import java.util.*;

/**
 * Q7 / LC 224: Basic Calculator (Waymo Question!)
 *
 * Stack pattern for handling parentheses
 * Key: Save state (result, sign) when entering parentheses
 */
public class BasicCalculator {

    public int calculate(String s) {
        Stack<Integer> stack = new Stack<>();
        int result = 0;
        int num = 0;
        int sign = 1;  // 1 for positive, -1 for negative

        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);

            if (Character.isDigit(c)) {
                // Build the number (might be multi-digit)
                num = num * 10 + (c - '0');
            }
            else if (c == '+') {
                // Add current number to result
                result += sign * num;
                num = 0;
                sign = 1;  // Next number is positive
            }
            else if (c == '-') {
                // Add current number to result
                result += sign * num;
                num = 0;
                sign = -1;  // Next number is negative
            }
            else if (c == '(') {
                // Save current result and sign
                stack.push(result);
                stack.push(sign);
                // Reset for the new sub-expression
                result = 0;
                sign = 1;
            }
            else if (c == ')') {
                // Complete current number
                result += sign * num;
                num = 0;

                // Pop previous sign
                int prevSign = stack.pop();
                // Pop previous result
                int prevResult = stack.pop();

                // Combine: prevResult + prevSign * (current result)
                result = prevResult + prevSign * result;
            }
            // Ignore spaces
        }

        // Add any remaining number
        result += sign * num;

        return result;
    }

    public static void main(String[] args) {
        BasicCalculator solution = new BasicCalculator();

        // Test 1
        System.out.println("Test 1: " + solution.calculate("1 + 1"));
        // Expected: 2

        // Test 2
        System.out.println("Test 2: " + solution.calculate(" 2-1 + 2 "));
        // Expected: 3

        // Test 3
        System.out.println("Test 3: " + solution.calculate("(1+(4+5+2)-3)+(6+8)"));
        // Expected: 23

        // Test 4
        System.out.println("Test 4: " + solution.calculate("2-(5-6)"));
        // Expected: 3

        // Test 5
        System.out.println("Test 5: " + solution.calculate("1-(2+3)"));
        // Expected: -4

        // Test 6
        System.out.println("Test 6: " + solution.calculate("(7)-(0)+(4)"));
        // Expected: 11

        // Test 7
        System.out.println("Test 7: " + solution.calculate("1-(5)"));
        // Expected: -4
    }
}