package com.alchin.shortlink.web;

import com.alchin.shortlink.link.PublicUrls;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Serves the single-page app's index.html with page-specific head tags (title, description,
 * robots, canonical URL, Open Graph and Twitter cards) so crawlers and link previews that do not
 * run JavaScript still see meaningful metadata.
 */
@Component
public class AppShell {
    static final String START = "<!--sl:meta";
    static final String END = "<!--/sl:meta-->";
    private static final String FALLBACK = """
            <!doctype html><html lang="en"><head><meta charset="utf-8">
            <!--sl:meta--><title>Shortlink</title><!--/sl:meta--></head>
            <body><h1>Shortlink</h1><p><a href="/">Go to Shortlink</a></p></body></html>""";

    private final PublicUrls urls;
    private volatile String template;

    public AppShell(PublicUrls urls) {
        this.urls = urls;
    }

    public String render(String path, PageMeta meta) {
        String html = template();
        int start = html.indexOf(START);
        int end = html.indexOf(END);
        if (start < 0 || end < start) return html;
        return html.substring(0, start) + head(path, meta) + html.substring(end + END.length());
    }

    String head(String path, PageMeta meta) {
        String base = urls.base();
        String url = esc(base + path);
        String title = esc(meta.title());
        String description = esc(meta.description());
        String image = esc(base + "/og-image.png");
        StringBuilder head = new StringBuilder()
                .append("<title>").append(title).append("</title>\n")
                .append("    <meta name=\"description\" content=\"").append(description).append("\" />\n")
                .append("    <meta name=\"robots\" content=\"").append(meta.indexable() ? "index, follow" : "noindex, nofollow").append("\" />\n");
        if (meta.indexable()) head.append("    <link rel=\"canonical\" href=\"").append(url).append("\" />\n");
        head.append("    <meta property=\"og:title\" content=\"").append(title).append("\" />\n")
                .append("    <meta property=\"og:description\" content=\"").append(description).append("\" />\n")
                .append("    <meta property=\"og:url\" content=\"").append(url).append("\" />\n")
                .append("    <meta property=\"og:image\" content=\"").append(image).append("\" />\n")
                .append("    <meta property=\"og:image:width\" content=\"1200\" />\n")
                .append("    <meta property=\"og:image:height\" content=\"630\" />\n")
                .append("    <meta property=\"og:image:alt\" content=\"Shortlink: short links that show you what happens next\" />\n")
                .append("    <meta name=\"twitter:title\" content=\"").append(title).append("\" />\n")
                .append("    <meta name=\"twitter:description\" content=\"").append(description).append("\" />\n")
                .append("    <meta name=\"twitter:image\" content=\"").append(image).append("\" />");
        if ("/".equals(path)) {
            // Structured data is not executed, so the CSP's script-src does not apply to it.
            head.append("\n    <script type=\"application/ld+json\">")
                    .append(("{\"@context\":\"https://schema.org\",\"@type\":\"WebApplication\",\"name\":\"Shortlink\","
                            + "\"url\":\"%s\",\"description\":\"%s\",\"applicationCategory\":\"UtilitiesApplication\","
                            + "\"operatingSystem\":\"Any\",\"offers\":{\"@type\":\"Offer\",\"price\":\"0\",\"priceCurrency\":\"USD\"}}")
                            .formatted(json(base + "/"), json(meta.description())))
                    .append("</script>");
        }
        return head.toString();
    }

    private String template() {
        String html = template;
        if (html == null) {
            try (InputStream in = new ClassPathResource("static/index.html").getInputStream()) {
                html = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            } catch (IOException e) {
                html = FALLBACK;
            }
            template = html;
        }
        return html;
    }

    private static String esc(String value) {
        return HtmlUtils.htmlEscape(value, StandardCharsets.UTF_8.name());
    }

    private static String json(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"").replace("<", "\\u003c");
    }
}
