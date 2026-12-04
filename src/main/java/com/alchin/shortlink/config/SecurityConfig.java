package com.alchin.shortlink.config;

import com.alchin.shortlink.auth.JwtAuthFilter;
import com.alchin.shortlink.auth.SessionVersions;
import com.alchin.shortlink.auth.TokenService;
import com.alchin.shortlink.common.JsonErrors;
import com.alchin.shortlink.ratelimit.RateLimitFilter;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.CrossOriginOpenerPolicyHeaderWriter;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;

import java.util.Set;

@Configuration
public class SecurityConfig {
    /** The app needs none of these browser features; deny them to any injected or framed content. */
    static final String PERMISSIONS_POLICY =
            "camera=(), microphone=(), geolocation=(), payment=(), usb=(), browsing-topics=()";

    private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "OPTIONS", "TRACE");
    private static final String CSP = String.join("; ",
            "default-src 'self'",
            "script-src 'self'",
            "style-src 'self' 'unsafe-inline'",
            "img-src 'self' data: blob:",
            "font-src 'self' data:",
            "connect-src 'self'",
            "object-src 'none'",
            "base-uri 'self'",
            "form-action 'self'",
            "frame-ancestors 'none'");

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }

    /** Users authenticate through AuthService; this disables Spring Boot's generated default user. */
    @Bean
    public UserDetailsService userDetailsService() {
        return username -> {
            throw new UsernameNotFoundException(username);
        };
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, TokenService tokens, SessionVersions sessionVersions,
                                                   AppProperties properties) throws Exception {
        String sessionCookie = properties.jwt().cookieName();
        CookieCsrfTokenRepository csrfRepository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        csrfRepository.setCookieCustomizer(c -> c.sameSite("Lax").secure(properties.jwt().cookieSecure()).path("/"));

        http
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfRepository)
                        .csrfTokenRequestHandler(new SpaCsrfTokenRequestHandler())
                        // CSRF only matters when the browser sends ambient credentials (the session cookie).
                        .requireCsrfProtectionMatcher(request -> requiresCsrf(request, sessionCookie)))
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .addFilterBefore(new JwtAuthFilter(tokens, sessionVersions, sessionCookie), UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(new RateLimitFilter(properties.rateLimit()), UsernamePasswordAuthenticationFilter.class)
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) ->
                                JsonErrors.write(res, HttpStatus.UNAUTHORIZED, "Please sign in to continue."))
                        .accessDeniedHandler((req, res, ex) -> JsonErrors.write(res, HttpStatus.FORBIDDEN,
                                ex instanceof CsrfException
                                        ? "Your security token is missing or expired. Refresh the page and try again."
                                        : "You don't have access to this resource.")))
                .headers(h -> h
                        .contentSecurityPolicy(csp -> csp.policyDirectives(CSP))
                        .referrerPolicy(r -> r.policy(ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                        .frameOptions(f -> f.deny())
                        .permissionsPolicyHeader(p -> p.policy(PERMISSIONS_POLICY))
                        .crossOriginOpenerPolicy(c -> c.policy(
                                CrossOriginOpenerPolicyHeaderWriter.CrossOriginOpenerPolicy.SAME_ORIGIN)))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/links").permitAll()
                        .requestMatchers("/api/links", "/api/links/**", "/api/stats/**", "/api/auth/me", "/api/auth/password", "/api/auth/verify-email/send").authenticated()
                        .anyRequest().permitAll());
        return http.build();
    }

    static boolean requiresCsrf(HttpServletRequest request, String sessionCookie) {
        if (SAFE_METHODS.contains(request.getMethod())) return false;
        if (request.getHeader(HttpHeaders.AUTHORIZATION) != null) return false;
        Cookie[] cookies = request.getCookies();
        if (cookies == null) return false;
        for (Cookie cookie : cookies) {
            if (sessionCookie.equals(cookie.getName()) && !cookie.getValue().isBlank()) return true;
        }
        return false;
    }
}
