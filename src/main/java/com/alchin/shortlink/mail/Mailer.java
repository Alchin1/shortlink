package com.alchin.shortlink.mail;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * Sends email in the background so requests never wait for (or reveal timing of) SMTP delivery.
 * Failures are logged, never shown to the user.
 */
@Service
public class Mailer {
    private static final Logger log = LoggerFactory.getLogger(Mailer.class);
    private final MailTransport transport;

    public Mailer(MailTransport transport) {
        this.transport = transport;
    }

    public boolean isEnabled() {
        return transport.isEnabled();
    }

    @Async("mailExecutor")
    public void send(MailMessage message) {
        if (!transport.isEnabled()) {
            log.info("Email is not configured; not sending \"{}\"", message.subject());
            return;
        }
        try {
            transport.deliver(message);
        } catch (Exception e) {
            log.warn("Could not send \"{}\": {}", message.subject(), e.getMessage());
        }
    }
}
