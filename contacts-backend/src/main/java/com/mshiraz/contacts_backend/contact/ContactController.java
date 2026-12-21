package com.mshiraz.contacts_backend.contact;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/contacts")
public class ContactController {

	private final ContactService contactService;

	public ContactController(ContactService contactService) {
		this.contactService = contactService;
	}

	@GetMapping("/{id}")
	public ContactResponse get(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
		return contactService.get(userId, id);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public ContactResponse create(@AuthenticationPrincipal Long userId, @Valid @RequestBody ContactRequest request) {
		return contactService.create(userId, request);
	}

	@PutMapping("/{id}")
	public ContactResponse update(@AuthenticationPrincipal Long userId, @PathVariable Long id,
			@Valid @RequestBody ContactRequest request) {
		return contactService.update(userId, id, request);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
		contactService.delete(userId, id);
	}
}
