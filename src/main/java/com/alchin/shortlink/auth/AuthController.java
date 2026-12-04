package com.alchin.shortlink.auth;

import com.alchin.shortlink.auth.AuthDtos.*;
import com.alchin.shortlink.link.PublicUrls;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication")
public class AuthController {
    private final AuthService auth;
    private final TokenService tokens;
    private final AuthCookies cookies;
    private final PasswordResetService passwordReset;
    private final PublicUrls urls;
    private final EmailVerificationService verification;

    public AuthController(AuthService auth, TokenService tokens, AuthCookies cookies, PasswordResetService passwordReset,
                          PublicUrls urls, EmailVerificationService verification) {
        this.verification = verification;
        this.passwordReset = passwordReset;
        this.urls = urls;
        this.auth = auth;
        this.tokens = tokens;
        this.cookies = cookies;
    }

    @PostMapping("/register")
    @Operation(summary = "Create an account and start a cookie session")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request, HttpServletResponse response) {
        User user = auth.register(request);
        verification.sendAfterRegistration(user, urls.base());
        return withSession(HttpStatus.CREATED, user, response);
    }

    @PostMapping("/login")
    @Operation(summary = "Sign in and start a cookie session")
    public ResponseEntity<UserResponse> login(@Valid @RequestBody LoginRequest request, HttpServletResponse response) {
        User user = auth.authenticate(request.email(), request.password());
        return withSession(HttpStatus.OK, user, response);
    }

    @PostMapping("/token")
    @Operation(summary = "Exchange credentials for a bearer token (for API clients)")
    public TokenResponse token(@Valid @RequestBody LoginRequest request) {
        User user = auth.authenticate(request.email(), request.password());
        return new TokenResponse(tokens.issue(user), "Bearer", tokens.ttl().toSeconds());
    }

    @PostMapping("/logout")
    @Operation(summary = "End the cookie session")
    public ResponseEntity<Void> logout(HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE, cookies.cleared());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    @Operation(summary = "Get the signed-in user")
    public UserResponse me(@AuthenticationPrincipal AuthUser principal) {
        return UserResponse.from(auth.currentUser(principal));
    }

    @PutMapping("/password")
    @Operation(summary = "Change the password",
            description = "Signs out all other sessions and bearer tokens; the current browser session is renewed.")
    public ResponseEntity<UserResponse> changePassword(@AuthenticationPrincipal AuthUser principal,
                                                       @Valid @RequestBody ChangePasswordRequest request,
                                                       HttpServletResponse response) {
        User user = auth.changePassword(principal, request.currentPassword(), request.newPassword());
        return withSession(HttpStatus.OK, user, response);
    }

    @PostMapping("/verify-email/send")
    @Operation(summary = "Send (again) the email address verification link")
    public ResponseEntity<Void> resendVerification(@AuthenticationPrincipal AuthUser principal) {
        verification.resend(principal, urls.base());
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/verify-email")
    @Operation(summary = "Confirm the email address with the token from the verification email")
    public UserResponse verifyEmail(@Valid @RequestBody VerifyEmailRequest request) {
        return UserResponse.from(verification.verify(request.token()));
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Email a password reset link",
            description = "Always returns 202, whether or not an account exists for the email. 503 when email is not configured.")
    public ResponseEntity<Void> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        passwordReset.requestReset(request.email(), urls.base());
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Set a new password with the token from the reset email",
            description = "The token is single-use and valid for one hour. All existing sessions are signed out.")
    public ResponseEntity<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        passwordReset.reset(request.token(), request.password());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/me")
    @Operation(summary = "Permanently delete the account, its links and their analytics")
    public ResponseEntity<Void> deleteAccount(@AuthenticationPrincipal AuthUser principal,
                                              @Valid @RequestBody DeleteAccountRequest request,
                                              HttpServletResponse response) {
        auth.deleteAccount(principal, request.password());
        response.addHeader(HttpHeaders.SET_COOKIE, cookies.cleared());
        return ResponseEntity.noContent().build();
    }

    /**
     * Appends (rather than sets) the session cookie: setting Set-Cookie through ResponseEntity would
     * replace the XSRF-TOKEN cookie Spring Security has already added to this response.
     */
    private ResponseEntity<UserResponse> withSession(HttpStatus status, User user, HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE, cookies.session(tokens.issue(user), tokens.ttl()));
        return ResponseEntity.status(status).body(UserResponse.from(user));
    }
}
