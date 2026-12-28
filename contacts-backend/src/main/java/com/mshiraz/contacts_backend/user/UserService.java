package com.mshiraz.contacts_backend.user;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mshiraz.contacts_backend.auth.AuthResponse;
import com.mshiraz.contacts_backend.auth.JwtService;
import com.mshiraz.contacts_backend.exception.BadRequestException;
import com.mshiraz.contacts_backend.exception.ResourceNotFoundException;

@Service
public class UserService {

	private static final Logger log = LoggerFactory.getLogger(UserService.class);

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtService jwtService;

	public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder,
			JwtService jwtService) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.jwtService = jwtService;
	}

	@Transactional(readOnly = true)
	public UserResponse getProfile(Long userId) {
		return userRepository.findById(userId)
				.map(UserResponse::from)
				.orElseThrow(() -> new ResourceNotFoundException("User not found"));
	}

	/** Logs out every device. The one that asked for it gets a new token, so it can stay logged in. */
	@Transactional
	public AuthResponse changePassword(Long userId, ChangePasswordRequest request) {
		// locked, otherwise two changes at once could both pass the check with the same old password
		User user = userRepository.findWithLockById(userId)
				.orElseThrow(() -> new ResourceNotFoundException("User not found"));
		// 400 and not 401 here: the login is still fine, and the frontend will treat 401 as "log in again"
		if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
			throw new BadRequestException("Current password is incorrect");
		}

		user.changePasswordHash(passwordEncoder.encode(request.newPassword()));
		log.info("User id={} changed their password", userId);
		return new AuthResponse(jwtService.createToken(userId, user.getTokenVersion()), UserResponse.from(user));
	}
}
