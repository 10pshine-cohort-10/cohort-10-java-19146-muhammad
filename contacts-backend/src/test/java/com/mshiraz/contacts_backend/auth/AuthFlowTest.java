package com.mshiraz.contacts_backend.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.OffsetDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/** Goes through the real filter chain: register, log in, then call a protected endpoint. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthFlowTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private AuthService authService;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@BeforeEach
	void registerUser() {
		authService.register(new RegisterRequest("Ada", "Lovelace", "ada@example.com", null, "password123"));
	}

	private ResultActions login(String body) throws Exception {
		return mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body));
	}

	@Test
	void loginReturnsTokenAndUser() throws Exception {
		login("""
				{"email":"ada@example.com","password":"password123"}
				""")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.token").isNotEmpty())
				.andExpect(jsonPath("$.user.firstName").value("Ada"));
	}

	@Test
	void wrongPasswordAndUnknownUserGetTheSameError() throws Exception {
		login("""
				{"email":"ada@example.com","password":"wrong-password"}
				""")
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("Invalid credentials"));
		login("""
				{"email":"nobody@example.com","password":"password123"}
				""")
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("Invalid credentials"));
	}

	@Test
	void loginWithoutIdentifierIsRejected() throws Exception {
		login("""
				{"password":"password123"}
				""")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors.exactlyOneIdentifier").exists());
	}

	@Test
	void validTokenOpensProtectedEndpoint() throws Exception {
		String token = authService.login(new LoginRequest("ada@example.com", null, "password123")).token();

		mockMvc.perform(get("/api/users/me").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value("ada@example.com"))
				.andExpect(jsonPath("$.passwordHash").doesNotExist());
	}

	@Test
	void bearerSchemeIsNotCaseSensitive() throws Exception {
		String token = authService.login(new LoginRequest("ada@example.com", null, "password123")).token();

		for (String scheme : List.of("bearer ", "BeArEr ")) {
			mockMvc.perform(get("/api/users/me").header("Authorization", scheme + token))
					.andExpect(status().isOk());
		}
	}

	/** What happens when the database is rebuilt and a new account gets the id of an old one. */
	@Test
	void tokenOlderThanTheAccountIsRejected() throws Exception {
		String token = authService.login(new LoginRequest("ada@example.com", null, "password123")).token();
		jdbcTemplate.update("UPDATE users SET created_at = ? WHERE email = ?",
				OffsetDateTime.now().plusMinutes(1), "ada@example.com");

		mockMvc.perform(get("/api/users/me").header("Authorization", "Bearer " + token))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void tokenOfDeletedAccountIsRejected() throws Exception {
		String token = authService.login(new LoginRequest("ada@example.com", null, "password123")).token();
		jdbcTemplate.update("DELETE FROM users WHERE email = ?", "ada@example.com");

		mockMvc.perform(get("/api/users/me").header("Authorization", "Bearer " + token))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void logoutEndsOnlyThisLogin() throws Exception {
		// both tokens are from the same second, they must still be different logins
		String phone = authService.login(new LoginRequest("ada@example.com", null, "password123")).token();
		String laptop = authService.login(new LoginRequest("ada@example.com", null, "password123")).token();
		jdbcTemplate.update("INSERT INTO revoked_tokens (id, expires_at) VALUES ('old', ?)",
				OffsetDateTime.now().minusMinutes(1));

		mockMvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + phone))
				.andExpect(status().isNoContent());

		mockMvc.perform(get("/api/users/me").header("Authorization", "Bearer " + phone))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(get("/api/users/me").header("Authorization", "Bearer " + laptop))
				.andExpect(status().isOk());
		// the expired one is cleaned up
		assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM revoked_tokens", Integer.class)).isEqualTo(1);
		mockMvc.perform(post("/api/auth/logout")).andExpect(status().isUnauthorized());
	}

	@Test
	void missingOrInvalidTokenReturnsCleanUnauthorizedJson() throws Exception {
		mockMvc.perform(get("/api/users/me"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.status").value(401))
				.andExpect(jsonPath("$.path").value("/api/users/me"));
		mockMvc.perform(get("/api/users/me").header("Authorization", "Bearer nope"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void corsOnlyAllowsTheFrontend() throws Exception {
		mockMvc.perform(options("/api/users/me").header("Origin", "http://localhost:5173")
				.header("Access-Control-Request-Method", "GET")
				.header("Access-Control-Request-Headers", "Authorization"))
				.andExpect(status().isOk())
				.andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
		mockMvc.perform(options("/api/users/me").header("Origin", "http://evil.example")
				.header("Access-Control-Request-Method", "GET"))
				.andExpect(status().isForbidden());
	}
}
