# Principal-Level Code Review & Refactoring Guide

## The Interview Format

At Principal level, you'll often see code like your `LegacyChatBot` - intentionally messy code where you need to:
1. **Identify problems** (code smells, bugs, design flaws)
2. **Prioritize** which issues matter most
3. **Propose solutions** with trade-offs
4. **Implement** key improvements (time permitting)

---

## The 5-Step Framework for Code Review

### Step 1: Quick Scan (30 seconds)
Look for obvious red flags:
- [ ] Static/global state
- [ ] Giant methods (> 20 lines)
- [ ] Deep nesting (> 3 levels)
- [ ] Long if-else chains
- [ ] Magic strings/numbers
- [ ] No error handling

### Step 2: Identify Code Smells (1-2 minutes)
```
┌─────────────────────────────────────────────────────────────────┐
│                    CODE SMELL CHECKLIST                          │
├─────────────────────────────────────────────────────────────────┤
│ STRUCTURAL                                                       │
│ □ God Method - does too many things                             │
│ □ Long Parameter List                                           │
│ □ Feature Envy - method uses other class's data more than own  │
│ □ Primitive Obsession - using primitives instead of objects    │
│                                                                  │
│ COUPLING                                                         │
│ □ Tight Coupling - hard dependencies on concrete classes       │
│ □ Hidden Dependencies - dependencies not visible in signature  │
│ □ Inappropriate Intimacy - classes know too much about each other│
│                                                                  │
│ CHANGE PREVENTION                                                │
│ □ Shotgun Surgery - one change requires many file edits        │
│ □ Divergent Change - one class changed for many reasons        │
│ □ Parallel Inheritance - adding subclass requires adding another│
└─────────────────────────────────────────────────────────────────┘
```

### Step 3: SOLID Violations Analysis
```java
// S - Single Responsibility Principle
//     "A class should have only one reason to change"
//
// In LegacyChatBot.receive():
// - Parsing messages (reason 1)
// - Routing to handlers (reason 2)
// - Executing business logic (reason 3)
// - Formatting responses (reason 4)
// ALL IN ONE METHOD!

// O - Open/Closed Principle
//     "Open for extension, closed for modification"
//
// To add a new command like "@Calendar":
// BAD:  Edit receive(), add another else-if
// GOOD: Create CalendarHandler implements CommandHandler

// L - Liskov Substitution Principle
//     "Subtypes must be substitutable for base types"
//
// If CommandHandler has execute(args), ALL handlers must honor that contract

// I - Interface Segregation Principle
//     "Clients shouldn't depend on methods they don't use"
//
// CommandHandler is lean: just execute(args). Good!

// D - Dependency Inversion Principle
//     "Depend on abstractions, not concretions"
//
// BAD:  new GoogleMeetService() inside MeetHandler
// GOOD: Pass MeetingService interface via constructor
```

### Step 4: Propose Design Patterns

**For Command/Message Routing (like ChatBot):**

| Pattern | When to Use | Example |
|---------|-------------|---------|
| **Command** | Actions that can be triggered by name/key | `Map<String, CommandHandler>` |
| **Strategy** | Same operation with different algorithms | `CompressionStrategy` |
| **Observer** | React to events without coupling | `ChatObserver.onMessage()` |
| **Chain of Responsibility** | Multiple handlers, first match wins | Middleware, filters |
| **Factory** | Create objects without specifying class | `CommandFactory.create()` |

### Step 5: Articulate Trade-offs

Always discuss trade-offs when proposing changes:
```
"I'd use the Command pattern here because:
 + Adding new commands is O(1) - just add to registry
 + Each handler is testable in isolation
 + Follows Open/Closed principle

 Trade-offs:
 - More files/classes to manage
 - Slight indirection (map lookup)
 - May be overkill for 2-3 commands"
```

---

## LegacyChatBot Deep Dive: Finding All Issues

```java
public class LegacyChatBot {

    // 🚨 ISSUE 1: Static mutable state
    // - Not thread-safe
    // - Shared across all instances
    // - Makes testing hard (state leaks between tests)
    // - Breaks encapsulation
    public static int msgCount = 0;  // ❌

    public String receive(String message) {
        msgCount++;  // 🚨 Side effect on static state

        // 🚨 ISSUE 2: Giant if-else chain
        // - Violates Open/Closed (must modify to extend)
        // - Hard to test individual branches
        // - Will grow unbounded

        if (message.startsWith("@Meet")) {
            // 🚨 ISSUE 3: Parsing mixed with business logic
            String[] parts = message.split(" ");

            // 🚨 ISSUE 4: Poor error handling
            // What if parts[1] doesn't exist? ArrayIndexOutOfBounds!
            if (parts.length < 2) {
                return "Error: Who is this for?";
            }
            String user = parts[1];

            // 🚨 ISSUE 5: Tight coupling to System.out
            // - Can't test without capturing stdout
            // - Can't redirect to logger
            System.out.println("Calling Google API...");

            // 🚨 ISSUE 6: Magic string (URL prefix)
            return "https://meet.google.com/abc-123-" + user;

        } else if (message.startsWith("/remind")) {
            String[] parts = message.split(" ");

            // 🚨 ISSUE 7: No try-catch for parseInt
            // NumberFormatException will crash!
            int time = Integer.parseInt(parts[1]);

            // 🚨 ISSUE 8: String concatenation in loop
            // O(n²) - creates n intermediate strings
            String text = "";
            for (int i = 2; i < parts.length; i++) {
                text += parts[i] + " ";  // ❌ Use StringBuilder
            }

            System.out.println("Setting timer...");
            return "Reminder set: " + text;

        } else if (message.contains("urgent")) {
            // 🚨 ISSUE 9: Different matching strategy (contains vs startsWith)
            // - Inconsistent behavior
            // - "urgent" in middle of message triggers this
            // - Should this be a command or a filter/observer?
            return "!! URGENT MESSAGE RECEIVED !!";

        } else if (message.equals("!stats")) {
            // Using static state - see Issue 1
            return "Messages processed: " + msgCount;
        }

        // 🚨 ISSUE 10: Poor default response
        // - "Unknown command" even for regular chat messages
        // - No help/usage information
        return "Unknown command";
    }
}
```

**Issue Summary Table:**

| # | Issue | Severity | SOLID | Fix |
|---|-------|----------|-------|-----|
| 1 | Static mutable state | HIGH | S,D | Instance field + inject |
| 2 | Giant if-else | HIGH | O,S | Command pattern |
| 3 | Mixed concerns | HIGH | S | Separate parsing/execution |
| 4 | Missing bounds check | MEDIUM | - | Validate array access |
| 5 | System.out coupling | MEDIUM | D | Inject Logger |
| 6 | Magic strings | LOW | - | Constants/config |
| 7 | Missing try-catch | HIGH | - | Handle NumberFormatException |
| 8 | String concat in loop | MEDIUM | - | StringBuilder |
| 9 | Inconsistent matching | MEDIUM | S | Observer pattern for filters |
| 10 | Poor UX | LOW | - | Better default message |

---

## The Refactored Solution Explained

### Pattern 1: Command Pattern
```java
// BEFORE: If-else nightmare
if (message.startsWith("@Meet")) { ... }
else if (message.startsWith("/remind")) { ... }

// AFTER: Registry-based dispatch
public interface CommandHandler {
    String execute(String args);
}

Map<String, CommandHandler> commands = new HashMap<>();
commands.put("@Meet", new MeetHandler());
commands.put("/remind", new RemindHandler());

// Routing is now O(1) lookup
CommandHandler handler = commands.get(commandKey);
if (handler != null) return handler.execute(arguments);
```

**Benefits:**
- Add new command = add one line + one class
- Each handler testable in isolation
- Single Responsibility: Bot routes, Handlers execute

### Pattern 2: Observer Pattern
```java
// BEFORE: "urgent" detection mixed with commands
else if (message.contains("urgent")) { ... }

// AFTER: Cross-cutting concern as Observer
public interface ChatObserver {
    void onMessage(String message);
}

public class KeywordAlertObserver implements ChatObserver {
    @Override
    public void onMessage(String message) {
        if (message.toLowerCase().contains("urgent")) {
            System.out.println("ALERT!");
        }
    }
}

// In ChatBot:
for (ChatObserver observer : observers) {
    observer.onMessage(message);  // All observers notified
}
```

**Benefits:**
- Separates "observation" from "command handling"
- Can add multiple observers (logging, metrics, alerts)
- Observers don't interfere with command response

### Pattern 3: Proper Error Handling
```java
// BEFORE: Crash on bad input
int time = Integer.parseInt(parts[1]);  // 💥

// AFTER: Graceful degradation
try {
    int seconds = Integer.parseInt(parts[0]);
    return "Reminder set for " + seconds + "s: " + message;
} catch (NumberFormatException e) {
    return "Error: Seconds must be a number!";
}
```

### Pattern 4: Instance State (not static)
```java
// BEFORE: Global state
public static int msgCount = 0;

// AFTER: Instance state, encapsulated
private final List<String> history;  // Track actual messages
```

---

## Interview Communication Template

### When asked "What would you change?"

```
"Looking at this code, I see several categories of issues:

**Critical (must fix):**
1. Static mutable state - thread-unsafe, untestable
2. No error handling on parseInt - will crash
3. Missing array bounds checks

**Architectural:**
1. Single method doing parsing + routing + execution
2. If-else chain violates Open/Closed
3. Different matching strategies mixed together

**My approach would be:**
1. First, add error handling to prevent crashes
2. Extract the Command pattern to make it extensible
3. Move the 'urgent' detection to an Observer
4. Replace static state with instance state

This gives us: testability, extensibility, and separation of concerns."
```

---

## Common OpenAI Question Variations

### Variation 1: "Add a new feature"
"Add a `/weather` command that takes a city name"

**Good Answer:**
```java
// 1. Create handler
public class WeatherHandler implements CommandHandler {
    private final WeatherService weatherService;  // Dependency injection!

    public WeatherHandler(WeatherService service) {
        this.weatherService = service;
    }

    @Override
    public String execute(String args) {
        if (args == null || args.isBlank()) {
            return "Usage: /weather <city>";
        }
        return weatherService.getWeather(args.trim());
    }
}

// 2. Register it
commands.put("/weather", new WeatherHandler(new OpenWeatherService()));
```

### Variation 2: "Make it thread-safe"
```java
// Use ConcurrentHashMap for commands
private final Map<String, CommandHandler> commands = new ConcurrentHashMap<>();

// Use CopyOnWriteArrayList for observers (if modified rarely)
private final List<ChatObserver> observers = new CopyOnWriteArrayList<>();

// Use AtomicInteger for counters
private final AtomicInteger messageCount = new AtomicInteger(0);

// Or use synchronized history
private final List<String> history = Collections.synchronizedList(new ArrayList<>());
```

### Variation 3: "Add logging/metrics"
```java
// Observer pattern shines here!
public class MetricsObserver implements ChatObserver {
    private final MetricsClient metrics;

    @Override
    public void onMessage(String message) {
        metrics.increment("chat.messages.received");
        metrics.recordHistogram("chat.message.length", message.length());
    }
}

// Just add to the bot
bot.addObserver(new MetricsObserver(statsD));
```

### Variation 4: "What if commands need async execution?"
```java
// Evolve the interface
public interface CommandHandler {
    CompletableFuture<String> executeAsync(String args);
}

// Or use Result type for better error handling
public interface CommandHandler {
    Result<String, CommandError> execute(String args);
}
```

---

## Additional Patterns You Should Know

### Factory Pattern (for complex command creation)
```java
public class CommandFactory {
    private final WeatherService weatherService;
    private final CalendarService calendarService;

    public CommandHandler create(String type) {
        return switch(type) {
            case "weather" -> new WeatherHandler(weatherService);
            case "calendar" -> new CalendarHandler(calendarService);
            default -> throw new IllegalArgumentException("Unknown: " + type);
        };
    }
}
```

### Chain of Responsibility (for filters/middleware)
```java
public interface MessageFilter {
    Optional<String> process(String message, FilterChain chain);
}

public class RateLimitFilter implements MessageFilter {
    @Override
    public Optional<String> process(String message, FilterChain chain) {
        if (isRateLimited()) {
            return Optional.of("Rate limited. Try again later.");
        }
        return chain.proceed(message);  // Pass to next filter
    }
}
```

### Builder Pattern (for complex configuration)
```java
ChatBot bot = ChatBot.builder()
    .withCommand("@Meet", new MeetHandler())
    .withCommand("/remind", new RemindHandler())
    .withObserver(new LoggingObserver())
    .withObserver(new MetricsObserver())
    .withRateLimiting(100, Duration.ofMinutes(1))
    .build();
```

---

## Practice Exercises

### Exercise 1: Spot All Issues (Timed - 5 minutes)
Look at `LegacyChatBot.java` and list every issue you can find.
Target: 8+ issues in 5 minutes.

### Exercise 2: Verbal Walkthrough (10 minutes)
Explain out loud how you would refactor it. Practice articulating:
- What you're changing
- Why you're changing it
- What pattern you're using
- What the trade-offs are

### Exercise 3: Implement from Scratch (30 minutes)
Without looking at `RefactoredChatBot.java`, implement your own clean version.

### Exercise 4: Add Features
1. Add a `/help` command that lists all available commands
2. Add a `SpamDetectorObserver` that flags repeated messages
3. Make the command prefix configurable (@ vs / vs !)

### Exercise 5: Make it Production-Ready
1. Add proper logging (not System.out)
2. Add metrics/timing
3. Make it thread-safe
4. Add input validation/sanitization

---

## Key Phrases for the Interview

**When identifying issues:**
- "This violates Single Responsibility because..."
- "Adding a new command requires modifying existing code, which breaks Open/Closed"
- "This isn't testable because of the hard dependency on..."

**When proposing solutions:**
- "I'd use the Command pattern here to make it extensible"
- "This is a cross-cutting concern, so Observer pattern fits well"
- "We should inject this dependency rather than instantiate it"

**When discussing trade-offs:**
- "The trade-off is more classes, but better testability"
- "For just 3 commands this might be overkill, but it scales better"
- "This adds indirection but decouples the components"

---

## Quick Reference: Pattern Selection

```
┌─────────────────────────────────────────────────────────────────┐
│                  WHEN TO USE WHICH PATTERN                       │
├─────────────────────────────────────────────────────────────────┤
│                                                                  │
│  "I need to dispatch by name/key"     → COMMAND                 │
│  "I need multiple strategies"         → STRATEGY                │
│  "I need to notify multiple things"   → OBSERVER                │
│  "I need to create complex objects"   → FACTORY / BUILDER       │
│  "I need sequential processing"       → CHAIN OF RESPONSIBILITY │
│  "I need undo/redo"                   → MEMENTO                 │
│  "I need to add behavior dynamically" → DECORATOR               │
│  "I need one global instance"         → SINGLETON (use rarely!) │
│                                                                  │
└─────────────────────────────────────────────────────────────────┘
```

---

## Final Checklist Before Interview

- [ ] Can identify 8+ code smells in under 5 minutes
- [ ] Can explain SOLID with examples
- [ ] Know Command, Strategy, Observer, Factory patterns cold
- [ ] Can articulate trade-offs for each decision
- [ ] Can write clean refactored code quickly
- [ ] Practice verbal communication while coding
