
package com.example.memorizer.api;

import jakarta.validation.constraints.NotBlank;

public record ApiLoginRequest(
        @NotBlank String username,
        @NotBlank String password
) {
}
