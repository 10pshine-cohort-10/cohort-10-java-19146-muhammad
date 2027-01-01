package com.mshiraz.contacts_backend.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.SQLException;
import java.util.Optional;

import org.hibernate.exception.ConstraintViolationException;
import org.hibernate.exception.ConstraintViolationException.ConstraintKind;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.mshiraz.contacts_backend.exception.DuplicateResourceException;
import com.mshiraz.contacts_backend.user.User;
import com.mshiraz.contacts_backend.user.UserRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

	@Mock
	private UserRepository userRepository;

	@Mock
	private PasswordEncoder passwordEncoder;

	@Mock
	private JwtService jwtService;

	@Mock
	private RevokedTokenRepository revokedTokenRepository;

	@InjectMocks
	private AuthService authService;

	@Test
	void registersWithEmailAndHashesPassword() {
		when(userRepository.existsByEmail("sam@example.com")).thenReturn(false);
		when(passwordEncoder.encode("secret123")).thenReturn("hashed");
		when(userRepository.saveAndFlush(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

		AuthResponse response = authService.register(
				new RegisterRequest("Sam", "Lee", "  Sam@Example.com ", null, "secret123"));

		ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
		verify(userRepository).saveAndFlush(captor.capture());
		assertThat(captor.getValue().getPasswordHash()).isEqualTo("hashed");
		assertThat(captor.getValue().getPhone()).isNull();
		assertThat(response.user().email()).isEqualTo("sam@example.com");
	}

	@Test
	void registersWithPhone() {
		when(userRepository.existsByPhone("+923001234567")).thenReturn(false);
		when(passwordEncoder.encode("secret123")).thenReturn("hashed");
		when(userRepository.saveAndFlush(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

		AuthResponse response = authService.register(
				new RegisterRequest("Sam", "Lee", null, "+923001234567", "secret123"));

		assertThat(response.user().phone()).isEqualTo("+923001234567");
		assertThat(response.user().email()).isNull();
	}

	@Test
	void rejectsDuplicateEmail() {
		when(userRepository.existsByEmail("sam@example.com")).thenReturn(true);

		assertThatThrownBy(() -> authService.register(
				new RegisterRequest("Sam", "Lee", "sam@example.com", null, "secret123")))
				.isInstanceOf(DuplicateResourceException.class);
		verify(userRepository, never()).saveAndFlush(any());
	}

	@Test
	void rejectsDuplicateThatSlipsPastTheCheck() {
		when(userRepository.saveAndFlush(any(User.class))).thenThrow(violation(ConstraintKind.UNIQUE));

		assertThatThrownBy(() -> authService.register(
				new RegisterRequest("Sam", "Lee", "sam@example.com", null, "secret123")))
				.isInstanceOf(DuplicateResourceException.class);
	}

	@Test
	void otherDatabaseErrorsAreNotReportedAsDuplicates() {
		when(userRepository.saveAndFlush(any(User.class))).thenThrow(violation(ConstraintKind.NOT_NULL));
		RegisterRequest request = new RegisterRequest("Sam", "Lee", "sam@example.com", null, "secret123");

		assertThatThrownBy(() -> authService.register(request))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	private static DataIntegrityViolationException violation(ConstraintKind kind) {
		return new DataIntegrityViolationException("rejected",
				new ConstraintViolationException("rejected", new SQLException(), kind, "some_constraint"));
	}

	@Test
	void logsInWithEmailIgnoringCase() {
		User user = new User("Sam", "Lee", "sam@example.com", null, "hashed");
		when(userRepository.findByEmail("sam@example.com")).thenReturn(Optional.of(user));
		when(passwordEncoder.matches("secret123", "hashed")).thenReturn(true);
		when(jwtService.createToken(user.getId(), user.getTokenVersion())).thenReturn("a-token");

		AuthResponse response = authService.login(new LoginRequest("Sam@Example.com", null, "secret123"));

		assertThat(response.token()).isEqualTo("a-token");
		assertThat(response.user().email()).isEqualTo("sam@example.com");
	}

	@Test
	void rejectsWrongPassword() {
		User user = new User("Sam", "Lee", null, "+923001234567", "hashed");
		when(userRepository.findByPhone("+923001234567")).thenReturn(Optional.of(user));
		when(passwordEncoder.matches("wrong", "hashed")).thenReturn(false);
		LoginRequest request = new LoginRequest(null, "+923001234567", "wrong");

		assertThatThrownBy(() -> authService.login(request))
				.isInstanceOf(BadCredentialsException.class);
		verify(jwtService, never()).createToken(any(), anyInt());
	}
}
