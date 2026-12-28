package com.mshiraz.contacts_backend.auth;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * The register form has an Email/Phone toggle, so exactly one of the two is sent.
 */
public record RegisterRequest(
		@NotBlank(message = "First name is required")
		@Size(max = 50, message = "First name must be at most 50 characters")
		String firstName,

		@NotBlank(message = "Last name is required")
		@Size(max = 50, message = "Last name must be at most 50 characters")
		String lastName,

		@Email(message = "Email is not valid")
		@Size(max = 254, message = "Email is too long")
		String email,

		@Pattern(regexp = "^\\+?[0-9]{7,15}$", message = "Phone must be 7 to 15 digits, optionally starting with +")
		String phone,

		@NotBlank(message = "Password is required")
		@Size(min = 8, max = 128, message = "Password must be between 8 and 128 characters")
		String password) {

	@AssertTrue(message = "Provide either an email or a phone number, not both")
	public boolean isExactlyOneIdentifier() {
		boolean hasEmail = email != null && !email.isBlank();
		boolean hasPhone = phone != null && !phone.isBlank();
		return hasEmail != hasPhone;
	}
}
