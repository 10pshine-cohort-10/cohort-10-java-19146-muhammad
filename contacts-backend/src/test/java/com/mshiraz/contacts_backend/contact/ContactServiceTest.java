package com.mshiraz.contacts_backend.contact;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.mshiraz.contacts_backend.exception.ResourceNotFoundException;
import com.mshiraz.contacts_backend.user.User;
import com.mshiraz.contacts_backend.user.UserRepository;

@ExtendWith(MockitoExtension.class)
class ContactServiceTest {

	private static final Long USER_ID = 1L;
	private static final Long CONTACT_ID = 10L;

	@Mock
	private ContactRepository contactRepository;

	@Mock
	private UserRepository userRepository;

	@InjectMocks
	private ContactService contactService;

	private final User owner = new User("Ada", "Lovelace", "ada@example.com", null, "hashed");

	private static ContactRequest request(String firstName, String title) {
		return new ContactRequest(firstName, "Hopper", title,
				List.of(new EmailDto(" work ", "grace@navy.example")),
				List.of(new PhoneDto("home", "+15551234567")));
	}

	@Test
	void createTrimsInputAndKeepsLabels() {
		when(userRepository.getReferenceById(USER_ID)).thenReturn(owner);
		when(contactRepository.save(any(Contact.class))).thenAnswer(inv -> inv.getArgument(0));

		ContactResponse response = contactService.create(USER_ID, request(" Grace ", "  "));

		assertThat(response.firstName()).isEqualTo("Grace");
		assertThat(response.title()).isNull();
		assertThat(response.emails()).containsExactly(new EmailDto("work", "grace@navy.example"));
		assertThat(response.phones()).containsExactly(new PhoneDto("home", "+15551234567"));
	}

	@Test
	void updateReplacesEmailsAndPhones() {
		Contact contact = new Contact(owner, "Old", "Name", null);
		contact.addEmail("personal", "old@example.com");
		contact.addPhone("work", "1234567");
		when(contactRepository.findWithLockByIdAndUserId(CONTACT_ID, USER_ID)).thenReturn(Optional.of(contact));

		ContactResponse response = contactService.update(USER_ID, CONTACT_ID, request("Grace", "Admiral"));

		assertThat(response.title()).isEqualTo("Admiral");
		assertThat(response.emails()).extracting(EmailDto::email).containsExactly("grace@navy.example");
		assertThat(response.phones()).extracting(PhoneDto::phone).containsExactly("+15551234567");
	}

	@Test
	void deleteDoesNothingWhenContactIsNotOwned() {
		when(contactRepository.findWithLockByIdAndUserId(CONTACT_ID, USER_ID)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> contactService.delete(USER_ID, CONTACT_ID))
				.isInstanceOf(ResourceNotFoundException.class);
		verify(contactRepository, never()).delete(any());
	}
}
