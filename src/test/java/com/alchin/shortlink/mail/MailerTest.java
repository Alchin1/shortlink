package com.alchin.shortlink.mail;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MailerTest {
    private static final MailMessage MESSAGE = new MailMessage("a@example.com", "Hi", "text", null);

    private static MailTransport transport(boolean enabled, List<MailMessage> sink, boolean fail) {
        return new MailTransport() {
            public boolean isEnabled() { return enabled; }
            public void deliver(MailMessage message) throws Exception {
                if (fail) throw new Exception("SMTP down");
                sink.add(message);
            }
        };
    }

    @Test
    void deliversWhenEnabled() {
        List<MailMessage> sent = new ArrayList<>();
        Mailer mailer = new Mailer(transport(true, sent, false));
        assertTrue(mailer.isEnabled());
        mailer.send(MESSAGE);
        assertEquals(List.of(MESSAGE), sent);
    }

    @Test
    void skipsWhenNotConfigured() {
        List<MailMessage> sent = new ArrayList<>();
        Mailer mailer = new Mailer(transport(false, sent, false));
        assertFalse(mailer.isEnabled());
        mailer.send(MESSAGE);
        assertTrue(sent.isEmpty());
    }

    @Test
    void deliveryFailuresDoNotPropagate() {
        assertDoesNotThrow(() -> new Mailer(transport(true, new ArrayList<>(), true)).send(MESSAGE));
    }
}
