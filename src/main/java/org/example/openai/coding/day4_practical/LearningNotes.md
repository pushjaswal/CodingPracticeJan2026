# Day 4: Practical Systems (Resumable Code) 📂

> **The "Real World" Question:**
> "Write a script to walk a petabyte-scale file system. It takes days. The machine might crash. Ensure when it restarts, it resumes **exactly** where it left off (don't re-scan completed files)."
>
> This kills Recursive DFS. You cannot serialize `java.lang.StackFrame`.
> You must implement **Iterative DFS** using your own `Stack` data structure.

---

## 1. Recursion vs. State Object

### The Recursive Trap ❌
```java
void walk(File dir) {
    for (File f : dir.listFiles()) {
        if (f.isDirectory()) walk(f); // State is hidden in JVM Stack!
        else process(f);
    }
}
```
If you crash inside `walk(child)`, you lose the loop index of `parent`.

### The Iterative Solution ✅
We explicitly manage the "Todo List".
```java
Stack<File> stack = new Stack<>();
stack.push(root);

while (!stack.isEmpty()) {
    File current = stack.pop();
    // Logic...
}
```
Now `stack` **IS** your state. You can serialize it to JSON/Disk at any moment.

---

## 2. The Iterator Pattern
For "Resumable" jobs, the best interface is an `Iterator`.

```java
class FileCrawler implements Iterator<File> {
    Stack<File> stack;
    
    public File next() {
        // Pop stack
        // If dir, push children (reverse order to maintain order)
        // Return file
    }
}
```

## 3. Serialization
To "Pause", you just verify the `Stack` contains `Serializable` objects (Strings/Paths).
To "Resume", you load the list back into the Stack.
