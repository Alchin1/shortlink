package com.alchin.shortlink.support;

import com.alchin.shortlink.mail.MailMessage;
import com.alchin.shortlink.mail.MailTransport;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

/** Captures outgoing email in integration tests instead of sending it. */
public class RecordingMailTransport implements MailTransport {
    private final List<MailMessage> sent = new CopyOnWriteArrayList<>();

    @Override
    public boolean isEnabled() {
        return true;
    }

    @Override
    public void deliver(MailMessage message) {
        sent.add(message);
    }

    public List<MailMessage> sentTo(String to) {
        return sent.stream().filter(m -> m.to().equalsIgnoreCase(to)).toList();
    }

    public List<MailMessage> sentTo(String to, String subject) {
        return sentTo(to).stream().filter(m -> m.subject().equals(subject)).toList();
    }

    /** Waits for the asynchronous mailer to deliver a message to the address. */
    public Optional<MailMessage> awaitLatest(String to) {
        return awaitLatest(to, null);
    }

    /** Waits for a message to the address with the given subject (any subject when null). */
    public Optional<MailMessage> awaitLatest(String to, String subject) {
        Instant deadline = Instant.now().plus(Duration.ofSeconds(5));
        while (Instant.now().isBefore(deadline)) {
            List<MailMessage> messages = subject == null ? sentTo(to) : sentTo(to, subject);
            if (!messages.isEmpty()) return Optional.of(messages.getLast());
            try {
                Thread.sleep(25);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        return Optional.empty();
    }
}
