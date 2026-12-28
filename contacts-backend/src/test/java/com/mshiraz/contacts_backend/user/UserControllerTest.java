package com.mshiraz.contacts_backend.user;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;
import com.mshiraz.contacts_backend.auth.AuthService;
import com.mshiraz.contacts_backend.auth.LoginRequest;
import com.mshiraz.contacts_backend.auth.RegisterRequest;

import jakarta.persistence.EntityManager;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class UserControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private AuthService authService;

	@Autowired
	private EntityManager entityManager;

	private String token;

	@BeforeEach
	void registerUser() {
		token = authService.register(
				new RegisterRequest("Ada", "Lovelace", "ada@example.com", null, "password123")).token();
	}

	private ResultActions changePassword(String currentPassword, String newPassword) throws Exception {
		ResultActions result = mockMvc.perform(put("/api/users/me/password")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"currentPassword":"%s","newPassword":"%s"}
						""".formatted(currentPassword, newPassword)));
		// make sure the new hash really went to the database
		entityManager.flush();
		entityManager.clear();
		return result;
	}

	private ResultActions login(String password) throws Exception {
		return mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
				{"email":"ada@example.com","password":"%s"}
				""".formatted(password)));
	}

	@Test
	void onlyTheNewPasswordWorksAfterAChange() throws Exception {
		changePassword("password123", "new-password").andExpect(status().isOk());

		login("new-password").andExpect(status().isOk());
		login("password123").andExpect(status().isUnauthorized());
	}

	private ResultActions me(String withToken) throws Exception {
		return mockMvc.perform(get("/api/users/me").header("Authorization", "Bearer " + withToken));
	}

	@Test
	void passwordChangeLogsOutEveryOtherDevice() throws Exception {
		String otherDevice = authService.login(new LoginRequest("ada@example.com", null, "password123")).token();

		String body = changePassword("password123", "new-password").andReturn().getResponse().getContentAsString();
		String newToken = JsonPath.read(body, "$.token");

		me(otherDevice).andExpect(status().isUnauthorized());
		me(token).andExpect(status().isUnauthorized());
		me(newToken).andExpect(status().isOk());
	}

	@Test
	void failedPasswordChangeKeepsTheLogin() throws Exception {
		changePassword("wrong-password", "new-password").andExpect(status().isBadRequest());

		me(token).andExpect(status().isOk());
	}

	@Test
	void wrongCurrentPasswordIsRejected() throws Exception {
		changePassword("wrong-password", "new-password")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Current password is incorrect"));

		login("password123").andExpect(status().isOk());
	}

	@Test
	void shortNewPasswordIsRejected() throws Exception {
		changePassword("password123", "short")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors.newPassword").exists());
	}

	@Test
	void changingPasswordNeedsALogin() throws Exception {
		mockMvc.perform(put("/api/users/me/password").contentType(MediaType.APPLICATION_JSON).content("""
				{"currentPassword":"password123","newPassword":"new-password"}
				""")).andExpect(status().isUnauthorized());
	}
}
