package com.alchin.shortlink.auth;

import com.alchin.shortlink.mail.MailMessage;
import org.springframework.web.util.HtmlUtils;

/** Text and HTML bodies of account emails. */
final class AccountEmails {
    private AccountEmails() {}

    static MailMessage passwordReset(User user, String link) {
        String text = """
                Hi %s,

                Someone asked to reset the password of your Shortlink account. If it was you, open this link within one hour:

                %s

                If you didn't ask for this, you can ignore this email; your password won't change.
                """.formatted(user.getName(), link);
        return new MailMessage(user.getEmail(), "Reset your Shortlink password", text,
                html(user, "Someone asked to reset the password of your Shortlink account. If it was you, use the button below within one hour.",
                        "Reset password", link, "If you didn't ask for this, you can ignore this email; your password won't change."));
    }

    static MailMessage verifyEmail(User user, String link) {
        String text = """
                Hi %s,

                Please confirm that this is your email address for Shortlink by opening this link within 24 hours:

                %s

                If you didn't create a Shortlink account, you can ignore this email.
                """.formatted(user.getName(), link);
        return new MailMessage(user.getEmail(), "Confirm your email for Shortlink", text,
                html(user, "Please confirm that this is your email address for Shortlink. The link is valid for 24 hours.",
                        "Confirm email", link, "If you didn't create a Shortlink account, you can ignore this email."));
    }

    private static String html(User user, String intro, String action, String link, String footer) {
        String href = HtmlUtils.htmlEscape(link);
        return """
                <!doctype html><html><body style="margin:0;background:#f8fafc;font-family:-apple-system,Segoe UI,Roboto,sans-serif;color:#0f172a">
                <div style="max-width:480px;margin:32px auto;background:#fff;border:1px solid #e2e8f0;border-radius:12px;padding:32px">
                <p style="margin:0 0 24px;font-weight:600;font-size:18px">Shortlink</p>
                <p>Hi %s,</p><p>%s</p>
                <p style="margin:28px 0"><a href="%s" style="background:#047857;color:#fff;text-decoration:none;padding:12px 20px;border-radius:8px;font-weight:600">%s</a></p>
                <p style="font-size:13px;color:#475569">Or copy this link into your browser:<br><span style="word-break:break-all">%s</span></p>
                <p style="font-size:13px;color:#475569">%s</p>
                </div></body></html>""".formatted(HtmlUtils.htmlEscape(user.getName()), intro, href, action, href, footer);
    }
}
