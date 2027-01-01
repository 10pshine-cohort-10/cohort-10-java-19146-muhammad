package com.mshiraz.contacts_backend.contact;

import java.io.IOException;

import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/contacts")
public class ContactController {

	private final ContactService contactService;
	private final ContactCsvService contactCsvService;

	public ContactController(ContactService contactService, ContactCsvService contactCsvService) {
		this.contactService = contactService;
		this.contactCsvService = contactCsvService;
	}

	/** Pages start at 0. PagedModel keeps the JSON stable, plain Page is not meant to be serialized. */
	@GetMapping
	public PagedModel<ContactResponse> list(@AuthenticationPrincipal Long userId,
			@RequestParam(defaultValue = "")
			@Size(max = 101, message = "Search must be at most 101 characters")
			@Pattern(regexp = "[^\\x00]*", message = "Search has a character that is not allowed") String search,
			@RequestParam(defaultValue = "0")
			@Min(value = 0, message = "Page must be 0 or more")
			@Max(value = 1_000_000, message = "Page is too large") int page,
			@RequestParam(defaultValue = "20")
			@Min(value = 1, message = "Size must be at least 1")
			@Max(value = 100, message = "Size must be at most 100") int size) {
		return new PagedModel<>(contactService.search(userId, search, page, size));
	}

	@GetMapping("/{id}")
	public ContactResponse get(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
		return contactService.get(userId, id);
	}

	@GetMapping(value = "/export", produces = "text/csv;charset=UTF-8")
	public ResponseEntity<byte[]> exportCsv(@AuthenticationPrincipal Long userId) {
		return ResponseEntity.ok()
				.header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"contacts.csv\"")
				.body(contactCsvService.exportAll(userId));
	}

	@PostMapping("/import")
	public ImportResult importCsv(@AuthenticationPrincipal Long userId, @RequestParam MultipartFile file)
			throws IOException {
		return contactCsvService.importAll(userId, file.getBytes());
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
