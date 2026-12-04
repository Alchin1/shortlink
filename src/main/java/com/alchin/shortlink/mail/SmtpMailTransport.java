package com.alchin.shortlink.mail;

import jakarta.mail.internet.InternetAddress;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;

@Component
public class SmtpMailTransport implements MailTransport {
    private final JavaMailSender sender;
    private final String from;

    public SmtpMailTransport(ObjectProvider<JavaMailSender> sender,
                             @Value("${spring.mail.host:}") String host,
                             @Value("${app.mail.from:}") String from,
                             @Value("${spring.mail.username:}") String username) {
        this.sender = StringUtils.hasText(host) ? sender.getIfAvailable() : null;
        this.from = StringUtils.hasText(from) ? from : username;
    }

    @Override
    public boolean isEnabled() {
        return sender != null && StringUtils.hasText(from);
    }

    @Override
    public void deliver(MailMessage message) throws Exception {
        var mime = sender.createMimeMessage();
        var helper = new MimeMessageHelper(mime, message.html() != null, StandardCharsets.UTF_8.name());
        helper.setFrom(new InternetAddress(from, "Shortlink", StandardCharsets.UTF_8.name()));
        helper.setTo(message.to());
        helper.setSubject(message.subject());
        if (message.html() != null) helper.setText(message.text(), message.html());
        else helper.setText(message.text());
        sender.send(mime);
    }
}
