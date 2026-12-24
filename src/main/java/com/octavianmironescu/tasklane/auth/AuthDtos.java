package com.octavianmironescu.tasklane.auth;

import com.octavianmironescu.tasklane.common.MaxBytes;
import com.octavianmironescu.tasklane.user.UserResponse;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {
    }

    /** BCrypt can only hash 72 bytes, so the password limit is in bytes, not characters. */
    public record RegisterRequest(
            @NotBlank @Email @Size(max = 320) String email,
            @NotBlank @Size(max = 100) String displayName,
            @NotBlank @Size(min = 8) @MaxBytes(72) String password) {
    }

    public record LoginRequest(@NotBlank String email, @NotBlank String password) {
    }

    public record AuthResponse(String token, UserResponse user) {
    }
}
