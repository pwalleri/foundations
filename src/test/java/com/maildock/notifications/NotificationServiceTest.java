package com.maildock.notifications;

import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.*;

public class NotificationServiceTest {

    @Test
    void nextAttemptUsesBackoffAndIncreases() {
        OffsetDateTime n1 = NotificationService.nextAttempt(0);
        OffsetDateTime n2 = NotificationService.nextAttempt(1);
        OffsetDateTime n3 = NotificationService.nextAttempt(2);

        assertTrue(n2.isAfter(n1));
        assertTrue(n3.isAfter(n2));
    }
}
