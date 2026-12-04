package com.alchin.shortlink.link;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;

@Service
public class QrCodeService {
    private BitMatrix matrix(String content, int size, QrStyle style) {
        try {
            return new QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size,
                    Map.of(EncodeHintType.ERROR_CORRECTION, style.errorCorrection(), EncodeHintType.MARGIN, style.margin()));
        } catch (WriterException e) {
            throw new IllegalStateException("Could not encode QR code", e);
        }
    }

    public byte[] png(String content, int size) {
        return png(content, size, QrStyle.DEFAULT);
    }

    public byte[] png(String content, int size, QrStyle style) {
        BitMatrix m = matrix(content, size, style);
        int dark = 0xFF000000 | style.foreground();
        int light = 0xFF000000 | style.background();
        BufferedImage image = new BufferedImage(m.getWidth(), m.getHeight(), BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < m.getWidth(); x++) {
            for (int y = 0; y < m.getHeight(); y++) {
                image.setRGB(x, y, m.get(x, y) ? dark : light);
            }
        }
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public String svg(String content) {
        return svg(content, QrStyle.DEFAULT);
    }

    public String svg(String content, QrStyle style) {
        BitMatrix m = matrix(content, 0, style); // size 0: one unit per module
        StringBuilder path = new StringBuilder();
        for (int y = 0; y < m.getHeight(); y++) {
            for (int x = 0; x < m.getWidth(); x++) {
                if (m.get(x, y)) path.append('M').append(x).append(',').append(y).append("h1v1h-1z");
            }
        }
        return "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 " + m.getWidth() + " " + m.getHeight()
                + "\" shape-rendering=\"crispEdges\"><rect width=\"100%\" height=\"100%\" fill=\"" + style.backgroundHex() + "\"/>"
                + "<path fill=\"" + style.foregroundHex() + "\" d=\"" + path + "\"/></svg>";
    }
}
