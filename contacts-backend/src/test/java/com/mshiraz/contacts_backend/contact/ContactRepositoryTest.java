package com.mshiraz.contacts_backend.contact;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import com.mshiraz.contacts_backend.user.User;
import com.mshiraz.contacts_backend.user.UserRepository;

// NONE = use the H2 url from application.properties, the default one is not in postgres mode
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ContactRepositoryTest {

	@Autowired
	private ContactRepository contactRepository;

	@Autowired
	private UserRepository userRepository;

	private User owner;

	@BeforeEach
	void setUp() {
		owner = userRepository.save(new User("Ada", "Lovelace", "ada@example.com", null, "hashed"));
		User stranger = userRepository.save(new User("Eve", "Stranger", "eve@example.com", null, "hashed"));

		// saved out of order on purpose. naming fake people is the hardest part of this project
		save(owner, "Grace", "Hopper");
		save(owner, "alan", "Turing");
		save(owner, "Alan", "Kay");
		save(owner, "100%", "Real_Name");
		save(stranger, "Grace", "Kelly");
	}

	private void save(User user, String firstName, String lastName) {
		contactRepository.save(new Contact(user, firstName, lastName, null));
	}

	private List<String> search(String text) {
		return names(contactRepository.search(owner.getId(), text, PageRequest.of(0, 20)));
	}

	private static List<String> names(Page<Contact> page) {
		return page.map(c -> c.getFirstName() + " " + c.getLastName()).getContent();
	}

	@Test
	void emptySearchReturnsOnlyOwnContactsSortedByName() {
		assertThat(search("")).containsExactly("100% Real_Name", "Alan Kay", "alan Turing", "Grace Hopper");
	}

	@Test
	void searchMatchesFirstLastAndFullNameIgnoringCase() {
		assertThat(search("ALAN")).containsExactly("Alan Kay", "alan Turing");
		assertThat(search("hop")).containsExactly("Grace Hopper");
		assertThat(search("grace hop")).containsExactly("Grace Hopper");
		assertThat(search("kelly")).isEmpty();
	}

	@Test
	void wildcardsAreTreatedAsNormalCharacters() {
		assertThat(search("%")).containsExactly("100% Real_Name");
		assertThat(search("_")).containsExactly("100% Real_Name");
		assertThat(search("\\")).isEmpty();
	}

	@Test
	void pagesKeepTheOrderAndTheTotal() {
		Page<Contact> first = contactRepository.search(owner.getId(), "", PageRequest.of(0, 3));
		Page<Contact> second = contactRepository.search(owner.getId(), "", PageRequest.of(1, 3));

		assertThat(names(first)).containsExactly("100% Real_Name", "Alan Kay", "alan Turing");
		assertThat(names(second)).containsExactly("Grace Hopper");
		assertThat(first.getTotalElements()).isEqualTo(4);
		assertThat(first.getTotalPages()).isEqualTo(2);
	}
}
