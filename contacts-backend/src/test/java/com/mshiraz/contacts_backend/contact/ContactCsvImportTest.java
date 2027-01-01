package com.mshiraz.contacts_backend.contact;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.mshiraz.contacts_backend.auth.AuthService;
import com.mshiraz.contacts_backend.auth.RegisterRequest;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ContactCsvImportTest {

	private static final String CSV = """
			First Name,Last Name,E-mail 1 - Label,E-mail 1 - Value,Phone 1 - Label,Phone 1 - Value
			Grace,Hopper,Work,grace@example.com,Mobile,+923001234567
			,Nameless,Work,not-an-email,Mobile,12
			grace,HOPPER,Home,Grace@example.com,Home,+92 300 1234567
			""";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private AuthService authService;

	private String ownerToken;
	private String strangerToken;

	@BeforeEach
	void setUp() {
		ownerToken = authService.register(
				new RegisterRequest("Ada", "Lovelace", "ada@example.com", null, "password123")).token();
		strangerToken = authService.register(
				new RegisterRequest("Eve", "Stranger", "eve@example.com", null, "password123")).token();
	}

	private ResultActions importFile(String csv) throws Exception {
		return mockMvc.perform(multipart("/api/contacts/import")
				.file(new MockMultipartFile("file", "contacts.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8)))
				.header("Authorization", "Bearer " + ownerToken));
	}

	private String export(String token) throws Exception {
		return mockMvc.perform(get("/api/contacts/export").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(content().contentType("text/csv;charset=UTF-8"))
				.andExpect(header().string("Content-Disposition", "attachment; filename=\"contacts.csv\""))
				.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
	}

	@Test
	void savesGoodRowsAndReportsTheOthers() throws Exception {
		importFile(CSV)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.imported").value(1))
				.andExpect(jsonPath("$.duplicateRows[0]").value(4))
				.andExpect(jsonPath("$.rejectedRows.length()").value(1))
				.andExpect(jsonPath("$.rejectedRows[0].row").value(3))
				.andExpect(jsonPath("$.rejectedRows[0].reasons.length()").value(3));

		assertThat(export(ownerToken)).contains("Grace,Hopper,,Work,grace@example.com,Mobile,+923001234567");
	}

	@Test
	void importingTheSameFileAgainAddsNothing() throws Exception {
		importFile(CSV);
		importFile(CSV).andExpect(jsonPath("$.imported").value(0)).andExpect(jsonPath("$.duplicateRows.length()").value(2));
	}

	@Test
	void exportOnlyHasOwnContacts() throws Exception {
		importFile(CSV);
		assertThat(export(strangerToken)).doesNotContain("Grace").contains("First Name,Last Name");
	}

	@Test
	void badUploadsGetACleanError() throws Exception {
		importFile("nope").andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").exists());
		mockMvc.perform(post("/api/contacts/import").header("Authorization", "Bearer " + ownerToken))
				.andExpect(status().isBadRequest());
		mockMvc.perform(multipart("/api/contacts/import").header("Authorization", "Bearer " + ownerToken))
				.andExpect(status().isBadRequest());
		mockMvc.perform(get("/api/contacts/export")).andExpect(status().isUnauthorized());
	}
}
