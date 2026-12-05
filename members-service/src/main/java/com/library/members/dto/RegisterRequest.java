package com.library.members.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Size(max = 100) String fullName,
        @NotBlank @Email String email,
        // BCrypt uses only the first 72 bytes of a password.
        @NotBlank @Size(min = 8, max = 72) String password,
        @Pattern(regexp = PhoneRule.REGEX, message = PhoneRule.MESSAGE) String phone
) {
}
