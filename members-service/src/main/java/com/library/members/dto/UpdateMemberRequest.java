package com.library.members.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateMemberRequest(
        @NotBlank @Size(max = 100) String fullName,
        @Pattern(regexp = PhoneRule.REGEX, message = PhoneRule.MESSAGE) String phone
) {
}
