package com.mshiraz.contacts_backend.contact;

import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mshiraz.contacts_backend.exception.ResourceNotFoundException;
import com.mshiraz.contacts_backend.user.User;
import com.mshiraz.contacts_backend.user.UserRepository;

@Service
public class ContactService {

	private static final Logger log = LoggerFactory.getLogger(ContactService.class);

	private final ContactRepository contactRepository;
	private final UserRepository userRepository;

	public ContactService(ContactRepository contactRepository, UserRepository userRepository) {
		this.contactRepository = contactRepository;
		this.userRepository = userRepository;
	}

	@Transactional(readOnly = true)
	public Page<ContactResponse> search(Long userId, String search, int page, int size) {
		return contactRepository.search(userId, search.strip(), PageRequest.of(page, size))
				.map(ContactResponse::from);
	}

	@Transactional(readOnly = true)
	public ContactResponse get(Long userId, Long contactId) {
		return ContactResponse.from(orNotFound(contactRepository.findByIdAndUserId(contactId, userId)));
	}

	@Transactional
	public ContactResponse create(Long userId, ContactRequest request) {
		Contact saved = contactRepository.save(newContact(userRepository.getReferenceById(userId), request));
		log.info("User id={} created contact id={}", userId, saved.getId());
		return ContactResponse.from(saved);
	}

	@Transactional
	public ContactResponse update(Long userId, Long contactId, ContactRequest request) {
		Contact contact = orNotFound(contactRepository.findWithLockByIdAndUserId(contactId, userId));
		contact.updateDetails(request.firstName().strip(), request.lastName().strip(), cleanTitle(request.title()));

		// simplest thing that works: drop the old emails/phones and add what came in. no diffing, too lazy for that
		contact.clearEmailsAndPhones();
		addEmailsAndPhones(contact, request);

		log.info("User id={} updated contact id={}", userId, contactId);
		return ContactResponse.from(contact);
	}

	@Transactional
	public void delete(Long userId, Long contactId) {
		contactRepository.delete(orNotFound(contactRepository.findWithLockByIdAndUserId(contactId, userId)));
		log.info("User id={} deleted contact id={}", userId, contactId);
	}

	/** Not saved yet. The CSV import uses it too, so both clean up the values the same way. */
	static Contact newContact(User user, ContactRequest request) {
		Contact contact = new Contact(user,
				request.firstName().strip(), request.lastName().strip(), cleanTitle(request.title()));
		addEmailsAndPhones(contact, request);
		return contact;
	}

	/** Someone else's contact gives the same 404 as a missing one, so ids can't be probed. */
	private static Contact orNotFound(Optional<Contact> contact) {
		return contact.orElseThrow(() -> new ResourceNotFoundException("Contact not found"));
	}

	private static void addEmailsAndPhones(Contact contact, ContactRequest request) {
		request.emails().forEach(e -> contact.addEmail(e.label().strip(), e.email()));
		request.phones().forEach(p -> contact.addPhone(p.label().strip(), p.phone()));
	}

	private static String cleanTitle(String title) {
		return title == null || title.isBlank() ? null : title.strip();
	}
}
