package org.example.waymo.stacks;

import java.util.Map;
import java.util.Stack;

public class ValidParenthesis {

    Map<Character, Character> map = Map.of(
            ')', '(',
            '}', '{',
            ']', '['
    );

    public boolean isValid(String s) {

        if(s == null || s.isBlank()) return true;

        Stack<Character> stack = new Stack<>();

        for(int i = 0; i < s.length(); i++) {
            char curr = s.charAt(i);
            if(curr == '(' || curr == '[' || curr == '{') stack.push(curr);
            else {
                if (stack.isEmpty() || stack.peek() != map.get(curr)) return false;
                else stack.pop();
            }
        }
        return stack.isEmpty();
    }

    public static void main(String[] args) {
        ValidParenthesis solution = new ValidParenthesis();

        System.out.println("Test 1: " + solution.isValid("()"));       // true
        System.out.println("Test 2: " + solution.isValid("()[]{}"));   // true
        System.out.println("Test 3: " + solution.isValid("(]"));       // false
        System.out.println("Test 4: " + solution.isValid("([])"));     // true
        System.out.println("Test 5: " + solution.isValid("([)]"));     // false
        System.out.println("Test 6: " + solution.isValid("{[]}"));     // true
        System.out.println("Test 7: " + solution.isValid("("));        // false
        System.out.println("Test 8: " + solution.isValid(")"));        // false
        System.out.println("Test 9: " + solution.isValid("(("));       // false

    }

}
