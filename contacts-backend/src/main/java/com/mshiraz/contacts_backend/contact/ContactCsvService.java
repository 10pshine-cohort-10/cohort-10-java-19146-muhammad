package com.mshiraz.contacts_backend.contact;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mshiraz.contacts_backend.exception.ResourceNotFoundException;
import com.mshiraz.contacts_backend.user.User;
import com.mshiraz.contacts_backend.user.UserRepository;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

@Service
public class ContactCsvService {

	private static final Logger log = LoggerFactory.getLogger(ContactCsvService.class);

	private final ContactRepository contactRepository;
	private final UserRepository userRepository;
	private final Validator validator;

	public ContactCsvService(ContactRepository contactRepository, UserRepository userRepository,
			Validator validator) {
		this.contactRepository = contactRepository;
		this.userRepository = userRepository;
		this.validator = validator;
	}

	@Transactional(readOnly = true)
	public byte[] exportAll(Long userId) {
		List<Contact> contacts = findAll(userId);
		log.info("User id={} exported {} contacts", userId, contacts.size());
		return ContactCsv.write(contacts);
	}

	/** Saves the good rows and reports the others, so one typo doesn't block the whole file. */
	@Transactional
	public ImportResult importAll(Long userId, byte[] file) {
		List<ContactCsv.Row> rows = ContactCsv.read(file);

		// locked, otherwise the same file sent twice at once would be saved twice
		User user = userRepository.findWithLockById(userId)
				.orElseThrow(() -> new ResourceNotFoundException("User not found"));
		Set<Identity> known = findAll(userId).stream().map(Identity::of).collect(Collectors.toCollection(HashSet::new));

		List<Contact> accepted = new ArrayList<>();
		List<Integer> duplicateRows = new ArrayList<>();
		List<ImportResult.RejectedRow> rejectedRows = new ArrayList<>();
		for (ContactCsv.Row row : rows) {
			List<String> reasons = validator.validate(row.contact()).stream()
					.map(ConstraintViolation::getMessage).distinct().sorted().toList();
			if (!reasons.isEmpty()) {
				rejectedRows.add(new ImportResult.RejectedRow(row.number(), reasons));
				continue;
			}
			Contact contact = ContactService.newContact(user, row.contact());
			if (known.add(Identity.of(contact))) {
				accepted.add(contact);
			} else {
				duplicateRows.add(row.number());
			}
		}
		contactRepository.saveAll(accepted);

		log.info("User id={} imported {} contacts, {} duplicates, {} rejected",
				userId, accepted.size(), duplicateRows.size(), rejectedRows.size());
		return new ImportResult(accepted.size(), duplicateRows, rejectedRows);
	}

	private List<Contact> findAll(Long userId) {
		return contactRepository.search(userId, "", Pageable.unpaged()).getContent();
	}

	/** Two contacts are the same when the name, all emails and all phones match. Labels and the title don't count. */
	private record Identity(String firstName, String lastName, Set<String> emails, Set<String> phones) {

		static Identity of(Contact contact) {
			return new Identity(
					contact.getFirstName().toLowerCase(Locale.ROOT),
					contact.getLastName().toLowerCase(Locale.ROOT),
					contact.getEmails().stream().map(e -> e.getEmail().toLowerCase(Locale.ROOT))
							.collect(Collectors.toSet()),
					contact.getPhones().stream().map(ContactPhone::getPhone).collect(Collectors.toSet()));
		}
	}
}
