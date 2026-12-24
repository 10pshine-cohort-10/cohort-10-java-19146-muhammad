package com.mshiraz.contacts_backend.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthControllerTest {

	@Autowired
	private MockMvc mockMvc;

	private String register(String body) throws Exception {
		return mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
				.andReturn().getResponse().getContentAsString();
	}

	@Test
	void registerWithEmailReturnsCreatedAndNoPassword() throws Exception {
		mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
				{"firstName":"Ada","lastName":"Lovelace","email":"ada@example.com","password":"password123"}
				"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.token").isNotEmpty())
				.andExpect(jsonPath("$.user.id").exists())
				.andExpect(jsonPath("$.user.email").value("ada@example.com"))
				.andExpect(jsonPath("$.user.password").doesNotExist())
				.andExpect(jsonPath("$.user.passwordHash").doesNotExist());
	}

	@Test
	void registerWithPhoneWorks() throws Exception {
		mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
				{"firstName":"Ada","lastName":"Lovelace","phone":"+923001112222","password":"password123"}
				"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.user.phone").value("+923001112222"));
	}

	@Test
	void duplicateEmailReturnsConflict() throws Exception {
		String body = """
				{"firstName":"Ada","lastName":"Lovelace","email":"dup@example.com","password":"password123"}
				""";
		register(body);
		mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.message").value("An account with this email already exists"));
	}

	@Test
	void bothEmailAndPhoneIsRejected() throws Exception {
		mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
				{"firstName":"Ada","lastName":"Lovelace","email":"a@example.com","phone":"+923001112222","password":"password123"}
				"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors.exactlyOneIdentifier").exists());
	}

	@Test
	void invalidInputReturnsFieldErrors() throws Exception {
		mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
				{"firstName":"","lastName":"Lovelace","email":"not-an-email","password":"short"}
				"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors.firstName").exists())
				.andExpect(jsonPath("$.fieldErrors.email").exists())
				.andExpect(jsonPath("$.fieldErrors.password").exists());
	}
}
