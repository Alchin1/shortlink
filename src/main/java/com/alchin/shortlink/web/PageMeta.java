package com.alchin.shortlink.web;

/** Title, description and indexing rule of one page, rendered into the HTML head by the server. */
public record PageMeta(String title, String description, boolean indexable) {
    public static final String DEFAULT_TITLE = "Shortlink: short links, QR codes and click analytics";
    public static final String DEFAULT_DESCRIPTION =
            "Shorten long URLs, choose custom aliases, generate QR codes and see who clicks, with privacy-friendly analytics.";

    public static final PageMeta UNAVAILABLE = new PageMeta("Link unavailable · Shortlink",
            "This short link is unavailable. It may have expired, been paused or never existed.", false);

    public static PageMeta of(String path) {
        return switch (path) {
            case "/" -> new PageMeta(DEFAULT_TITLE, DEFAULT_DESCRIPTION, true);
            case "/about" -> new PageMeta("About · Shortlink",
                    "What Shortlink is, how it works and how it handles your data.", true);
            case "/privacy" -> new PageMeta("Privacy Policy · Shortlink",
                    "What Shortlink collects when you create or click a short link, and what it never stores.", true);
            case "/terms" -> new PageMeta("Terms of Service · Shortlink",
                    "The rules for using Shortlink, including what links are not allowed.", true);
            case "/register" -> new PageMeta("Create a free account · Shortlink",
                    "Sign up to manage your short links, choose custom aliases and see click analytics.", true);
            case "/login" -> new PageMeta("Sign in · Shortlink", "Sign in to your Shortlink dashboard.", true);
            default -> new PageMeta("Shortlink", DEFAULT_DESCRIPTION, false);
        };
    }
}
