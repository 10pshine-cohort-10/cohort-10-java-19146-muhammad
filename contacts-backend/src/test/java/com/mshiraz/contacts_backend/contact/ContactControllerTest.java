package com.mshiraz.contacts_backend.contact;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import com.mshiraz.contacts_backend.auth.AuthResponse;
import com.mshiraz.contacts_backend.auth.AuthService;
import com.mshiraz.contacts_backend.auth.RegisterRequest;

import jakarta.persistence.EntityManager;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ContactControllerTest {

	private static final String UPDATED_BODY = """
			{"firstName":"Grace","lastName":"Hopper","title":"Admiral",
			 "emails":[{"label":"personal","email":"new@example.com"}],
			 "phones":[{"label":"home","phone":"5559876543"}]}
			""";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private AuthService authService;

	@Autowired
	private ContactService contactService;

	@Autowired
	private EntityManager entityManager;

	private String ownerToken;
	private String strangerToken;
	private Long contactId;

	@BeforeEach
	void setUp() {
		AuthResponse owner = authService.register(
				new RegisterRequest("Ada", "Lovelace", "ada@example.com", null, "password123"));
		ownerToken = owner.token();
		strangerToken = authService.register(
				new RegisterRequest("Eve", "Stranger", "eve@example.com", null, "password123")).token();
		contactId = contactService.create(owner.user().id(), new ContactRequest("Grace", "Hopper", null,
				List.of(new EmailDto("work", "grace@example.com"), new EmailDto("personal", "g@example.com")),
				List.of(new PhoneDto("work", "+15551234567")))).id();
		syncWithDatabase();
	}

	// the test shares one transaction, without this we would only be reading back cached entities
	private void syncWithDatabase() {
		entityManager.flush();
		entityManager.clear();
	}

	private ResultActions call(MockHttpServletRequestBuilder request, String token) throws Exception {
		ResultActions result = mockMvc.perform(request.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON));
		syncWithDatabase();
		return result;
	}

	@Test
	void createReturnsTheNewContact() throws Exception {
		call(post("/api/contacts").content(UPDATED_BODY), ownerToken)
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").exists())
				.andExpect(jsonPath("$.title").value("Admiral"))
				.andExpect(jsonPath("$.emails[0].label").value("personal"));
	}

	@Test
	void getReturnsAllEmailsAndPhones() throws Exception {
		call(get("/api/contacts/{id}", contactId), ownerToken)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.emails.length()").value(2))
				.andExpect(jsonPath("$.emails[0].email").value("grace@example.com"))
				.andExpect(jsonPath("$.phones[0].phone").value("+15551234567"));
	}

	@Test
	void listReturnsPageWithMetadata() throws Exception {
		call(get("/api/contacts"), ownerToken)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(1))
				.andExpect(jsonPath("$.content[0].emails.length()").value(2))
				.andExpect(jsonPath("$.page.number").value(0))
				.andExpect(jsonPath("$.page.size").value(20))
				.andExpect(jsonPath("$.page.totalElements").value(1));
		call(get("/api/contacts"), strangerToken)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content").isEmpty());
	}

	@Test
	void listFiltersBySearch() throws Exception {
		call(get("/api/contacts").param("search", " hopp "), ownerToken)
				.andExpect(jsonPath("$.content[0].id").value(contactId));
		call(get("/api/contacts").param("search", "nobody"), ownerToken)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content").isEmpty());
	}

	@Test
	void listRejectsBadPaging() throws Exception {
		call(get("/api/contacts").param("page", "-1").param("size", "101"), ownerToken)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors.page").value("Page must be 0 or more"))
				.andExpect(jsonPath("$.fieldErrors.size").value("Size must be at most 100"));
		call(get("/api/contacts").param("page", "abc"), ownerToken).andExpect(status().isBadRequest());
	}

	// Postgres can't store this character, H2 can, so check that it never gets that far
	@Test
	void nulCharacterIsRejected() throws Exception {
		for (String value : List.of("Grace", "Admiral", "personal")) {
			String body = UPDATED_BODY.replace(value, "\\u0000" + value);
			call(post("/api/contacts").content(body), ownerToken).andExpect(status().isBadRequest());
			call(put("/api/contacts/{id}", contactId).content(body), ownerToken).andExpect(status().isBadRequest());
		}
		call(get("/api/contacts").param("search", "\0"), ownerToken)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors.search").exists());
	}

	@Test
	void updateIsPersisted() throws Exception {
		call(put("/api/contacts/{id}", contactId).content(UPDATED_BODY), ownerToken).andExpect(status().isOk());

		call(get("/api/contacts/{id}", contactId), ownerToken)
				.andExpect(jsonPath("$.title").value("Admiral"))
				.andExpect(jsonPath("$.emails.length()").value(1))
				.andExpect(jsonPath("$.emails[0].email").value("new@example.com"));
	}

	@Test
	void deleteRemovesContactWithItsEmailsAndPhones() throws Exception {
		call(delete("/api/contacts/{id}", contactId), ownerToken).andExpect(status().isNoContent());

		call(get("/api/contacts/{id}", contactId), ownerToken).andExpect(status().isNotFound());
		assertThat(entityManager.createQuery("select count(e) from ContactEmail e", Long.class).getSingleResult())
				.isZero();
		assertThat(entityManager.createQuery("select count(p) from ContactPhone p", Long.class).getSingleResult())
				.isZero();
	}

	@Test
	void otherUsersGetNotFoundAndChangeNothing() throws Exception {
		call(get("/api/contacts/{id}", contactId), strangerToken).andExpect(status().isNotFound());
		call(put("/api/contacts/{id}", contactId).content(UPDATED_BODY), strangerToken)
				.andExpect(status().isNotFound());
		call(delete("/api/contacts/{id}", contactId), strangerToken).andExpect(status().isNotFound());

		call(get("/api/contacts/{id}", contactId), ownerToken)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.emails[0].email").value("grace@example.com"));
	}

	@Test
	void invalidInputReturnsFieldErrors() throws Exception {
		call(post("/api/contacts").content("""
				{"firstName":"","lastName":"Hopper","emails":[{"label":"work","email":"nope"}],"phones":[]}
				"""), ownerToken)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors.firstName").exists())
				.andExpect(jsonPath("$.fieldErrors['emails[0].email']").value("Email is not valid"))
				.andExpect(jsonPath("$.fieldErrors.phones").value("At least one phone number is required"));
	}

	@Test
	void nullListEntryIsRejected() throws Exception {
		call(post("/api/contacts").content("""
				{"firstName":"Grace","lastName":"Hopper","emails":[null],"phones":[{"label":"home","phone":"5559876543"}]}
				"""), ownerToken)
				.andExpect(status().isBadRequest());
	}

	@Test
	void nonNumericIdIsBadRequest() throws Exception {
		call(get("/api/contacts/abc"), ownerToken).andExpect(status().isBadRequest());
	}

	@Test
	void contactsNeedAToken() throws Exception {
		mockMvc.perform(get("/api/contacts/{id}", contactId)).andExpect(status().isUnauthorized());
	}
}
