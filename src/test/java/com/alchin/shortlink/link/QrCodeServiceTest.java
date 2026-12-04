package com.alchin.shortlink.link;

import com.alchin.shortlink.common.ApiException;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;

import static org.junit.jupiter.api.Assertions.*;

class QrCodeServiceTest {
    private final QrCodeService service = new QrCodeService();

    private static String decode(byte[] png) throws Exception {
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(png));
        int[] pixels = image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
        var source = new RGBLuminanceSource(image.getWidth(), image.getHeight(), pixels);
        return new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(source))).getText();
    }

    @Test
    void defaultPngDecodesToTheShortUrl() throws Exception {
        assertEquals("https://sl.example/abc1234", decode(service.png("https://sl.example/abc1234", 256)));
    }

    @Test
    void customColorsStayScannable() throws Exception {
        QrStyle style = QrStyle.parse("1d4ed8", "fef3c7", 4, "H");
        byte[] png = service.png("https://sl.example/brand", 300, style);
        assertEquals("https://sl.example/brand", decode(png));
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(png));
        assertEquals(0xfef3c7, image.getRGB(0, 0) & 0xFFFFFF, "quiet zone uses the background color");
    }

    @Test
    void svgUsesTheValidatedColors() {
        String svg = service.svg("https://sl.example/x", QrStyle.parse("#065f46", "ffffff", 0, "l"));
        assertTrue(svg.contains("fill=\"#065f46\""));
        assertTrue(svg.contains("fill=\"#ffffff\""));
    }

    @Test
    void parsesDefaults() {
        assertEquals(QrStyle.DEFAULT, QrStyle.parse(null, "", null, null));
        assertEquals(ErrorCorrectionLevel.Q, QrStyle.parse(null, null, null, "q").errorCorrection());
    }

    @ParameterizedTest
    @CsvSource(nullValues = "null", value = {
            "red,null,null,null",              // not hex
            "\"/><script>,null,null,null",      // markup injection attempt
            "12345,null,null,null",            // too short
            "ffffff,000000,null,null",         // inverted: light modules on dark background
            "777777,888888,null,null",         // too little contrast
            "null,null,9,null",                // margin too large
            "null,null,-1,null",
            "null,null,null,X"                 // unknown error correction
    })
    void rejectsInvalidOrUnscannableStyles(String fg, String bg, Integer margin, String ecc) {
        assertThrows(ApiException.class, () -> QrStyle.parse(fg, bg, margin, ecc));
    }
}
