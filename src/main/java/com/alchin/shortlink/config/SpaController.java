package com.alchin.shortlink.config;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Serves the React single-page app for its client-side routes. */
@Controller
public class SpaController {
    @GetMapping({"/login", "/register", "/dashboard", "/links/{id:\\d+}", "/settings", "/unlock/{code}", "/forgot-password", "/reset-password", "/verify-email", "/about", "/privacy", "/terms"})
    public String app() {
        return "forward:/index.html";
    }
}
