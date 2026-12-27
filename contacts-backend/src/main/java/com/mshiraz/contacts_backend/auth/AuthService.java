package com.mshiraz.contacts_backend.auth;

import java.time.Instant;
import java.util.Locale;
import java.util.Optional;

import org.hibernate.exception.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mshiraz.contacts_backend.exception.DuplicateResourceException;
import com.mshiraz.contacts_backend.user.User;
import com.mshiraz.contacts_backend.user.UserRepository;
import com.mshiraz.contacts_backend.user.UserResponse;

import io.jsonwebtoken.Claims;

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
		String phone = usesEmail ? null : request.phone().strip();

		// check first so we can give a nice message, the unique constraint is the real safety net
		if (usesEmail && userRepository.existsByEmail(email)) {
			throw new DuplicateResourceException("An account with this email already exists");
		}
		if (!usesEmail && userRepository.existsByPhone(phone)) {
			throw new DuplicateResourceException("An account with this phone number already exists");
		}

		User user = new User(request.firstName().strip(), request.lastName().strip(), email, phone,
				passwordEncoder.encode(request.password()));
		User saved = saveNewUser(user);

		// todo: welcome email maybe? not in the requirments so leaving it for now
		log.info("Registered new user id={} via {}", saved.getId(), usesEmail ? "email" : "phone");
		return toAuthResponse(saved);
	}

	@Transactional(readOnly = true)
	public AuthResponse login(LoginRequest request) {
		boolean usesEmail = request.email() != null && !request.email().isBlank();
		Optional<User> found = usesEmail
				? userRepository.findByEmail(normalizeEmail(request.email()))
				: userRepository.findByPhone(request.phone().strip());

		// same error for unknown user and wrong password, so nobody can tell which one it was
		User user = found
				.filter(candidate -> passwordEncoder.matches(request.password(), candidate.getPasswordHash()))
				.orElseThrow(() -> new BadCredentialsException("Invalid credentials"));

		log.info("User id={} logged in via {}", user.getId(), usesEmail ? "email" : "phone");
		return toAuthResponse(user);
	}

	/**
	 * Returns the id of the user the token belongs to.
	 *
	 * @throws io.jsonwebtoken.JwtException if the token is not valid
	 * @throws BadCredentialsException if the account is gone or newer than the token, or its password was changed
	 */
	@Transactional(readOnly = true)
	public Long authenticate(String token) {
		Claims claims = jwtService.parse(token);
		Long userId = Long.valueOf(claims.getSubject());

		// ids can be reused after the database is rebuilt, and an old token must not open someone else's account.
		// the token time has no fractions of a second, so give it one second
		Instant issuedAt = claims.getIssuedAt().toInstant();
		if (!userRepository.existsByIdAndTokenVersionAndCreatedAtBefore(userId, jwtService.versionOf(claims),
				issuedAt.plusSeconds(1))) {
			throw new BadCredentialsException("Token does not match an account");
		}
		return userId;
	}

	/** Two people can pass the exists checks at the same moment, then the unique constraint stops the second one. */
	private User saveNewUser(User user) {
		try {
			return userRepository.saveAndFlush(user);
		} catch (DataIntegrityViolationException ex) {
			if (ex.getCause() instanceof ConstraintViolationException violation
					&& violation.getKind() == ConstraintViolationException.ConstraintKind.UNIQUE) {
				throw new DuplicateResourceException("An account with this email or phone number already exists");
			}
			throw ex;
		}
	}

	private AuthResponse toAuthResponse(User user) {
		return new AuthResponse(jwtService.createToken(user.getId(), user.getTokenVersion()), UserResponse.from(user));
	}

	private static String normalizeEmail(String email) {
		return email.strip().toLowerCase(Locale.ROOT);
	}
}
