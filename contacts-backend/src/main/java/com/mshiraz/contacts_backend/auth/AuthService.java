package com.mshiraz.contacts_backend.auth;

import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mshiraz.contacts_backend.exception.DuplicateResourceException;
import com.mshiraz.contacts_backend.user.User;
import com.mshiraz.contacts_backend.user.UserRepository;
import com.mshiraz.contacts_backend.user.UserResponse;

@Service
public class AuthService {

	private static final Logger log = LoggerFactory.getLogger(AuthService.class);

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtService jwtService;

	public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
			JwtService jwtService) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.jwtService = jwtService;
	}

	@Transactional
	public AuthResponse register(RegisterRequest request) {
		boolean usesEmail = request.email() != null && !request.email().isBlank();
		String email = usesEmail ? normalizeEmail(request.email()) : null;
		String phone = usesEmail ? null : request.phone().trim();

		// check first so we can give a nice message, the unique constraint is the real safety net
		if (usesEmail && userRepository.existsByEmail(email)) {
			throw new DuplicateResourceException("An account with this email already exists");
		}
		if (!usesEmail && userRepository.existsByPhone(phone)) {
			throw new DuplicateResourceException("An account with this phone number already exists");
		}

		User user = new User(request.firstName().trim(), request.lastName().trim(), email, phone,
				passwordEncoder.encode(request.password()));
		User saved = userRepository.save(user);

		// todo: welcome email maybe? not in the requirments so leaving it for now
		log.info("Registered new user id={} via {}", saved.getId(), usesEmail ? "email" : "phone");
		return toAuthResponse(saved);
	}

	@Transactional(readOnly = true)
	public AuthResponse login(LoginRequest request) {
		boolean usesEmail = request.email() != null && !request.email().isBlank();
		Optional<User> found = usesEmail
				? userRepository.findByEmail(normalizeEmail(request.email()))
				: userRepository.findByPhone(request.phone().trim());

		// same error for unknown user and wrong password, so nobody can tell which one it was
		User user = found
				.filter(candidate -> passwordEncoder.matches(request.password(), candidate.getPasswordHash()))
				.orElseThrow(() -> new BadCredentialsException("Invalid credentials"));

		log.info("User id={} logged in via {}", user.getId(), usesEmail ? "email" : "phone");
		return toAuthResponse(user);
	}

	private AuthResponse toAuthResponse(User user) {
		return new AuthResponse(jwtService.createToken(user.getId()), UserResponse.from(user));
	}

	private static String normalizeEmail(String email) {
		return email.trim().toLowerCase();
	}
}
