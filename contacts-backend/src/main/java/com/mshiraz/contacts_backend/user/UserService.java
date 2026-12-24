package com.mshiraz.contacts_backend.user;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mshiraz.contacts_backend.exception.BadRequestException;
import com.mshiraz.contacts_backend.exception.ResourceNotFoundException;

@Service
public class UserService {

	private static final Logger log = LoggerFactory.getLogger(UserService.class);

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;

	public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
	}

	@Transactional(readOnly = true)
	public UserResponse getProfile(Long userId) {
		return UserResponse.from(findUser(userId));
	}

	@Transactional
	public void changePassword(Long userId, ChangePasswordRequest request) {
		User user = findUser(userId);
		// 400 and not 401 here: the login is still fine, and the frontend will treat 401 as "log in again"
		if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
			throw new BadRequestException("Current password is incorrect");
		}

		user.changePasswordHash(passwordEncoder.encode(request.newPassword()));
		log.info("User id={} changed their password", userId);
	}

	private User findUser(Long userId) {
		return userRepository.findById(userId)
				.orElseThrow(() -> new ResourceNotFoundException("User not found"));
	}
}
