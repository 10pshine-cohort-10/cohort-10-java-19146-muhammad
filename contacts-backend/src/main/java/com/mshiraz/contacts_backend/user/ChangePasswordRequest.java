package com.mshiraz.contacts_backend.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(
		@NotBlank(message = "Current password is required")
		String currentPassword,

		// keep in sync with RegisterRequest
		@NotBlank(message = "New password is required")
		@Size(min = 8, max = 128, message = "New password must be between 8 and 128 characters")
		String newPassword) {
}
