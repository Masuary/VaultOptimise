package com.dog.vaultoptimise.crash;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CrashAlertsTest {

    @Test
    void acceptsTheUrlDiscordCopies() {
        assertTrue(CrashAlerts.isValidWebhookUrl("https://discord.com/api/webhooks/123456789012345678/abc_DEF-123"));
    }

    @Test
    void rejectsEmptyAndOtherUrls() {
        assertFalse(CrashAlerts.isValidWebhookUrl(""));
        assertFalse(CrashAlerts.isValidWebhookUrl("http://discord.com/api/webhooks/1/abc"));
        assertFalse(CrashAlerts.isValidWebhookUrl("https://example.com/api/webhooks/1/abc"));
        assertFalse(CrashAlerts.isValidWebhookUrl(" https://discord.com/api/webhooks/1/abc"));
    }

    @Test
    void escapesMessageContentForJson() {
        assertEquals("{\"content\":\"line \\\"one\\\"\\nback\\\\slash\"}", CrashAlerts.toJsonContent("line \"one\"\nback\\slash"));
    }
}
