# NotificationService Refactoring Notes

## Legacy Code Problems

### 1. God Method
The original `notify()` method did everything:
- Input validation
- Sending notifications (3 different types)
- Logging
- Metrics collection

**Violation:** Single Responsibility Principle (SRP)

### 2. If/Else Chain on Type String
```java
if (type.equals("email")) { ... }
else if (type.equals("sms")) { ... }
else if (type.equals("push")) { ... }
```

**Problems:**
- Adding new notification type requires modifying existing code
- Violates Open/Closed Principle (OCP)
- Easy to mistype strings ("emial" vs "email")

### 3. Duplicated Code
Every branch had identical patterns:
```java
// Log it
System.out.println("[LOG] X sent to " + userId + " at " + System.currentTimeMillis());
// Update metrics
System.out.println("[METRIC] x_count++");
```

**Violation:** DRY (Don't Repeat Yourself)

### 4. Magic Strings
```java
type.equals("email")  // What if someone passes "Email" or "EMAIL"?
```

**Problem:** No compile-time safety, easy to introduce bugs

### 5. No Extensibility
- Can't add new notification types without modifying the class
- Can't add new observers (audit logging, alerting) without modifying the class
- Tightly coupled

---

## Refactored Solution

### Pattern 1: Strategy Pattern (NotificationChannel)

**Interface:**
```java
public interface NotificationChannel {
    void send(String userId, String message);
    NotificationType getType();
}
```

**Implementations:**
- `EmailChannel` - handles email-specific logic
- `SmsChannel` - handles SMS (with 160 char truncation)
- `PushChannel` - handles push notifications

**Benefits:**
- Each channel is testable in isolation
- Adding new channel = new class, no modification to existing code
- Open/Closed Principle satisfied

### Pattern 2: Observer Pattern (NotificationObserver)

**Interface:**
```java
public interface NotificationObserver {
    void onNotificationSent(NotificationType type, String userId);
}
```

**Implementations:**
- `LoggingObserver` - logs all notifications
- `MetricsObserver` - tracks counts per type

**Benefits:**
- Cross-cutting concerns separated from business logic
- Can add new observers without modifying NotificationService
- Thread-safe with CopyOnWriteArrayList

### Pattern 3: Enum Instead of Strings

```java
public enum NotificationType {
    EMAIL, SMS, PUSH
}
```

**Benefits:**
- Compile-time type safety
- IDE autocomplete
- No typos possible
- Can add methods to enum if needed

### Pattern 4: Dependency Injection

```java
public NotificationService(List<NotificationChannel> channelList) {
    // Channels injected, not created inside
}
```

**Benefits:**
- Testable (can inject mock channels)
- Configurable (choose which channels at runtime)
- Loose coupling

### Pattern 5: Fail-Fast Validation

```java
Objects.requireNonNull(type, "type cannot be null");
Objects.requireNonNull(userId, "userId cannot be null");
Objects.requireNonNull(message, "message cannot be null");
```

**Benefits:**
- Fails immediately with clear message
- No NullPointerException deep in the code
- Documents expectations

---

## File Structure

```
notification/
├── LegacyNotificationService.java   # Original (reference)
├── NotificationType.java            # Enum
├── NotificationChannel.java         # Strategy interface
├── EmailChannel.java                # Strategy impl
├── SmsChannel.java                  # Strategy impl
├── PushChannel.java                 # Strategy impl
├── NotificationObserver.java        # Observer interface
├── LoggingObserver.java             # Observer impl
├── MetricsObserver.java             # Observer impl
├── NotificationService.java         # Refactored service
└── REFACTORING_NOTES.md             # This file
```

---

## Interview Talking Points

1. **"Walk me through the problems with this code"**
   - SRP violation (one method doing everything)
   - OCP violation (if/else chain)
   - DRY violation (repeated logging/metrics)
   - Type safety issues (magic strings)

2. **"How would you refactor it?"**
   - Strategy pattern for notification types
   - Observer pattern for cross-cutting concerns
   - Enum for type safety
   - Dependency injection for testability

3. **"Why Strategy over Command pattern here?"**
   - Strategy: choosing between algorithms for the same operation
   - Command: encapsulating actions for later execution, undo, queuing
   - Here we're choosing HOW to send, not queuing actions

4. **"Why Observer over Filter chain here?"**
   - Observers react AFTER the event (notification sent)
   - Filters decide WHETHER to proceed (pre-processing)
   - Logging/metrics are post-processing concerns

5. **"How is this more testable?"**
   - Each channel can be unit tested independently
   - Can inject mock channels to test NotificationService
   - Observers can be tested in isolation

---

## Before/After Comparison

| Aspect | Legacy | Refactored |
|--------|--------|------------|
| Lines in main class | 50+ | 40 |
| Number of classes | 1 | 10 |
| Testability | Low | High |
| Adding new type | Modify existing | Add new class |
| Adding new observer | Modify existing | Add new class |
| Type safety | None | Compile-time |
| SRP | Violated | Satisfied |
| OCP | Violated | Satisfied |
