package com.alchin.shortlink.mail;

/** A transactional email with a plain-text body and an optional HTML alternative. */
public record MailMessage(String to, String subject, String text, String html) {}
