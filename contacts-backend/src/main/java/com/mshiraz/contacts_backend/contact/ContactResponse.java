package com.mshiraz.contacts_backend.contact;

import java.time.Instant;
import java.util.List;

public record ContactResponse(
		Long id,
		String firstName,
		String lastName,
		String title,
		List<EmailDto> emails,
		List<PhoneDto> phones,
		Instant createdAt,
		Instant updatedAt) {

	public static ContactResponse from(Contact contact) {
		return new ContactResponse(
				contact.getId(),
				contact.getFirstName(),
				contact.getLastName(),
				contact.getTitle(),
				contact.getEmails().stream().map(e -> new EmailDto(e.getLabel(), e.getEmail())).toList(),
				contact.getPhones().stream().map(p -> new PhoneDto(p.getLabel(), p.getPhone())).toList(),
				contact.getCreatedAt(),
				contact.getUpdatedAt());
	}
}
