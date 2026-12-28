package com.mshiraz.contacts_backend.contact;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EmailDto(
		@NotBlank(message = "Email label is required")
		@Size(max = 30, message = "Email label must be at most 30 characters")
		String label,

		@NotBlank(message = "Email is required")
		@Email(message = "Email is not valid")
		@Size(max = 254, message = "Email is too long")
		String email) {
}
