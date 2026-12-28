package com.mshiraz.contacts_backend.user;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mshiraz.contacts_backend.auth.AuthResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/users")
public class UserController {

	private final UserService userService;

	public UserController(UserService userService) {
		this.userService = userService;
	}

	@GetMapping("/me")
	public UserResponse me(@AuthenticationPrincipal Long userId) {
		return userService.getProfile(userId);
	}

	@PutMapping("/me/password")
	public AuthResponse changePassword(@AuthenticationPrincipal Long userId,
			@Valid @RequestBody ChangePasswordRequest request) {
		return userService.changePassword(userId, request);
	}
}
