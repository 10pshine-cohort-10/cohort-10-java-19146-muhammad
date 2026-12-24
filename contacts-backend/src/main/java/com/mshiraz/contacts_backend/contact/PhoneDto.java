package com.mshiraz.contacts_backend.contact;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PhoneDto(
		@NotBlank(message = "Phone label is required")
		@Size(max = 30, message = "Phone label must be at most 30 characters")
		String label,

		@NotBlank(message = "Phone is required")
		@Pattern(regexp = "^\\+?[0-9]{7,15}$", message = "Phone must be 7 to 15 digits, optionally starting with +")
		String phone) {
}
