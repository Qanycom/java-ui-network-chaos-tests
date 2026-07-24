package com.qanycom.networkchaos.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CheckoutRequest(
        @NotBlank @Email String email,
        @NotBlank @Pattern(regexp = "STARTER|PRO", message = "plan must be STARTER or PRO") String plan
) {
}
