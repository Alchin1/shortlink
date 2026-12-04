package com.alchin.shortlink.config;

import com.alchin.shortlink.web.AppShell;
import com.alchin.shortlink.web.PageMeta;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Serves the React single-page app for its client-side routes, with page-specific head tags. */
@Controller
public class SpaController {
    private final AppShell shell;

    public SpaController(AppShell shell) {
        this.shell = shell;
    }

    @GetMapping({"/", "/login", "/register", "/dashboard", "/links/{id:\\d+}", "/settings", "/unlock/{code}",
            "/forgot-password", "/reset-password", "/verify-email", "/about", "/privacy", "/terms"})
    public ResponseEntity<String> app(HttpServletRequest request) {
        String path = request.getRequestURI();
        return ResponseEntity.ok()
                .contentType(new MediaType(MediaType.TEXT_HTML, java.nio.charset.StandardCharsets.UTF_8))
                .cacheControl(CacheControl.noCache())
                .body(shell.render(path, PageMeta.of(path)));
    }
}
