package com.mshiraz.contacts_backend.contact;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Used for both create and update. An update replaces the whole contact, including its emails and phones.
 */
public record ContactRequest(
		@NotBlank(message = "First name is required")
		@Size(max = 50, message = "First name must be at most 50 characters")
		String firstName,

		@NotBlank(message = "Last name is required")
		@Size(max = 50, message = "Last name must be at most 50 characters")
		String lastName,

		@Size(max = 100, message = "Title must be at most 100 characters")
		String title,

		@NotEmpty(message = "At least one email is required")
		@Size(max = 10, message = "At most 10 emails are allowed")
		List<@NotNull(message = "Email entry must not be null") @Valid EmailDto> emails,

		@NotEmpty(message = "At least one phone number is required")
		@Size(max = 10, message = "At most 10 phone numbers are allowed")
		List<@NotNull(message = "Phone entry must not be null") @Valid PhoneDto> phones) {
}
