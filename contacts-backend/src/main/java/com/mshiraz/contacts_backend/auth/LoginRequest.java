package com.mshiraz.contacts_backend.auth;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;

/**
 * Same Email/Phone toggle as registration, so exactly one of the two is sent.
 */
public record LoginRequest(
		String email,

		String phone,

		@NotBlank(message = "Password is required")
		String password) {

	@AssertTrue(message = "Provide either an email or a phone number, not both")
	public boolean isExactlyOneIdentifier() {
		boolean hasEmail = email != null && !email.isBlank();
		boolean hasPhone = phone != null && !phone.isBlank();
		return hasEmail != hasPhone;
	}
}
