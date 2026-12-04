package com.alchin.shortlink.link;

import com.alchin.shortlink.common.ApiException;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Visual options for a QR code. Colors are validated as 6-digit hex (they are embedded in SVG
 * markup) and must contrast enough with each other for phone cameras to scan the code reliably.
 */
public record QrStyle(int foreground, int background, int margin, ErrorCorrectionLevel errorCorrection) {
    public static final QrStyle DEFAULT = new QrStyle(0x0B1220, 0xFFFFFF, 2, ErrorCorrectionLevel.M);
    /** Below this contrast ratio many scanners fail; dark modules must also be darker than the background. */
    static final double MIN_CONTRAST = 4.0;
    private static final Pattern HEX = Pattern.compile("^#?([0-9a-fA-F]{6})$");

    public static QrStyle parse(String fg, String bg, Integer margin, String ecc) {
        int foreground = fg == null || fg.isBlank() ? DEFAULT.foreground : color(fg, "fg");
        int background = bg == null || bg.isBlank() ? DEFAULT.background : color(bg, "bg");
        int m = margin == null ? DEFAULT.margin : margin;
        if (m < 0 || m > 8) throw ApiException.badRequest("Margin must be between 0 and 8 modules.");
        ErrorCorrectionLevel level;
        try {
            level = ecc == null || ecc.isBlank() ? DEFAULT.errorCorrection : ErrorCorrectionLevel.valueOf(ecc.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("Error correction must be L, M, Q or H.");
        }
        if (luminance(foreground) >= luminance(background)) {
            throw ApiException.badRequest("The QR color must be darker than the background so scanners can read it.");
        }
        if (contrast(foreground, background) < MIN_CONTRAST) {
            throw ApiException.badRequest("The QR and background colors are too similar to scan reliably. Pick a darker color.");
        }
        return new QrStyle(foreground, background, m, level);
    }

    private static int color(String value, String name) {
        var matcher = HEX.matcher(value.trim());
        if (!matcher.matches()) throw ApiException.badRequest(name + " must be a hex color such as 0b1220.");
        return Integer.parseInt(matcher.group(1), 16);
    }

    public String foregroundHex() { return "#%06x".formatted(foreground); }
    public String backgroundHex() { return "#%06x".formatted(background); }

    /** WCAG relative luminance. */
    static double luminance(int rgb) {
        return 0.2126 * channel(rgb >> 16) + 0.7152 * channel(rgb >> 8) + 0.0722 * channel(rgb);
    }

    private static double channel(int value) {
        double c = (value & 0xFF) / 255.0;
        return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    static double contrast(int a, int b) {
        double la = luminance(a), lb = luminance(b);
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }
}
