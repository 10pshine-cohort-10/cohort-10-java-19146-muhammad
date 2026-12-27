package com.mshiraz.contacts_backend.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.mshiraz.contacts_backend.auth.AuthResponse;
import com.mshiraz.contacts_backend.auth.JwtService;
import com.mshiraz.contacts_backend.exception.BadRequestException;
import com.mshiraz.contacts_backend.exception.ResourceNotFoundException;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

	private static final Long USER_ID = 1L;

	@Mock
	private UserRepository userRepository;

	@Mock
	private PasswordEncoder passwordEncoder;

	@Mock
	private JwtService jwtService;

	@InjectMocks
	private UserService userService;

	private final User user = new User("Ada", "Lovelace", "ada@example.com", null, "old-hash");

	@Test
	void changePasswordStoresTheNewHash() {
		when(userRepository.findWithLockById(USER_ID)).thenReturn(Optional.of(user));
		when(passwordEncoder.matches("password123", "old-hash")).thenReturn(true);
		when(passwordEncoder.encode("new-password")).thenReturn("new-hash");
		when(jwtService.createToken(USER_ID, 1)).thenReturn("new-token");

		AuthResponse response = userService.changePassword(USER_ID,
				new ChangePasswordRequest("password123", "new-password"));

		assertThat(user.getPasswordHash()).isEqualTo("new-hash");
		assertThat(response.token()).isEqualTo("new-token");
	}

	@Test
	void changePasswordRejectsWrongCurrentPassword() {
		when(userRepository.findWithLockById(USER_ID)).thenReturn(Optional.of(user));
		when(passwordEncoder.matches("wrong", "old-hash")).thenReturn(false);

		assertThatThrownBy(() -> userService.changePassword(USER_ID,
				new ChangePasswordRequest("wrong", "new-password")))
				.isInstanceOf(BadRequestException.class);
		assertThat(user.getPasswordHash()).isEqualTo("old-hash");
		verify(passwordEncoder, never()).encode(any());
	}

	@Test
	void changePasswordFailsForMissingUser() {
		when(userRepository.findWithLockById(USER_ID)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> userService.changePassword(USER_ID,
				new ChangePasswordRequest("password123", "new-password")))
				.isInstanceOf(ResourceNotFoundException.class);
	}
}
