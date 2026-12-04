package com.alchin.shortlink.link;

import com.alchin.shortlink.common.ApiException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

@RestController
@Tag(name = "QR codes")
public class QrController {
    private final LinkCache cache;
    private final QrCodeService qr;
    private final PublicUrls urls;

    public QrController(LinkCache cache, QrCodeService qr, PublicUrls urls) {
        this.cache = cache;
        this.qr = qr;
        this.urls = urls;
    }

    @GetMapping("/api/qr/{code}")
    @Operation(summary = "QR code for a short link (PNG or SVG)")
    public ResponseEntity<byte[]> qrCode(@PathVariable String code,
                                         @RequestParam(defaultValue = "png") String format,
                                         @RequestParam(defaultValue = "512") int size,
                                         @RequestParam(defaultValue = "false") boolean download,
                                         @Parameter(description = "Module color, 6-digit hex (default 0b1220)") @RequestParam(required = false) String fg,
                                         @Parameter(description = "Background color, 6-digit hex (default ffffff)") @RequestParam(required = false) String bg,
                                         @Parameter(description = "Quiet zone in modules, 0-8 (default 2)") @RequestParam(required = false) Integer margin,
                                         @Parameter(description = "Error correction: L, M, Q or H (default M)") @RequestParam(required = false) String ecc) {
        QrStyle style = QrStyle.parse(fg, bg, margin, ecc);
        if (cache.resolve(code).isEmpty()) throw ApiException.notFound("Short link not found.");
        String target = urls.shortUrl(code);
        byte[] body;
        MediaType type;
        switch (format.toLowerCase()) {
            case "png" -> {
                if (size < 128 || size > 2048) throw ApiException.badRequest("Size must be between 128 and 2048 pixels.");
                body = qr.png(target, size, style);
                type = MediaType.IMAGE_PNG;
            }
            case "svg" -> {
                body = qr.svg(target, style).getBytes(StandardCharsets.UTF_8);
                type = MediaType.valueOf("image/svg+xml");
            }
            default -> throw ApiException.badRequest("Format must be png or svg.");
        }
        ResponseEntity.BodyBuilder response = ResponseEntity.ok()
                .contentType(type)
                .cacheControl(CacheControl.maxAge(Duration.ofDays(1)).cachePublic());
        if (download) {
            response.header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                    .filename("shortlink-" + code + "." + format.toLowerCase()).build().toString());
        }
        return response.body(body);
    }
}
