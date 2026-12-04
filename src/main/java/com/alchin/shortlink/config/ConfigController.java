package com.alchin.shortlink.config;

import com.alchin.shortlink.mail.Mailer;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Public feature flags the frontend needs before showing optional features. */
@RestController
@Tag(name = "Configuration")
public class ConfigController {
    public record ClientConfig(boolean emailEnabled) {}

    private final Mailer mailer;

    public ConfigController(Mailer mailer) {
        this.mailer = mailer;
    }

    @GetMapping("/api/config")
    @Operation(summary = "Features enabled on this server")
    public ClientConfig config() {
        return new ClientConfig(mailer.isEnabled());
    }
}
