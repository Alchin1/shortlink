package com.alchin.shortlink.mail;

/** Delivers email. The default implementation uses SMTP when it is configured. */
public interface MailTransport {
    boolean isEnabled();

    void deliver(MailMessage message) throws Exception;
}
