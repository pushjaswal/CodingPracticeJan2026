package org.example.openai.cleanup.notification;

/**
 * Enum replaces magic strings like "email", "sms", "push"
 * Type-safe and IDE-friendly
 */
public enum NotificationType {
    EMAIL,
    SMS,
    PUSH
}
