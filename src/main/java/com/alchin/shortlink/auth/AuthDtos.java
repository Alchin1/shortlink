package com.alchin.shortlink.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank(message = "Please enter your name.") @Size(max = 80, message = "Name must be at most 80 characters.") String name,
            @NotBlank(message = "Please enter your email.") @Email(message = "Please enter a valid email address.")
            @Size(max = 254, message = "Email is too long.") String email,
            @NotBlank(message = "Please choose a password.") @Size(min = 8, max = 72, message = "Password must be 8 to 72 characters.") String password) {}

    public record LoginRequest(
            @NotBlank(message = "Please enter your email.") String email,
            @NotBlank(message = "Please enter your password.") String password) {}

    public record ChangePasswordRequest(
            @NotBlank(message = "Please enter your current password.") String currentPassword,
            @NotBlank(message = "Please choose a new password.") @Size(min = 8, max = 72, message = "Password must be 8 to 72 characters.") String newPassword) {}

    public record ForgotPasswordRequest(
            @NotBlank(message = "Please enter your email.") @Email(message = "Please enter a valid email address.")
            @Size(max = 254, message = "Email is too long.") String email) {}

    public record ResetPasswordRequest(
            @NotBlank(message = "The reset link is incomplete.") @Size(max = 100) String token,
            @NotBlank(message = "Please choose a new password.") @Size(min = 8, max = 72, message = "Password must be 8 to 72 characters.") String password) {}

    public record VerifyEmailRequest(@NotBlank(message = "The verification link is incomplete.") @Size(max = 100) String token) {}

    public record DeleteAccountRequest(@NotBlank(message = "Please confirm with your password.") String password) {}

    public record UserResponse(Long id, String name, String email, Instant createdAt, boolean emailVerified) {
        static UserResponse from(User user) {
            return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getCreatedAt(), user.isEmailVerified());
        }
    }

    public record TokenResponse(String accessToken, String tokenType, long expiresIn) {}
}
