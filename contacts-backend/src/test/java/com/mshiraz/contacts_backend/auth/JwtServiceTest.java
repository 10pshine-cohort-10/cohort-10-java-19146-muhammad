package com.mshiraz.contacts_backend.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;

import org.junit.jupiter.api.Test;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.security.SignatureException;
import io.jsonwebtoken.security.WeakKeyException;

class JwtServiceTest {

	private static final String SECRET = "a-secret-that-is-long-enough-for-hs256";

	private final JwtService jwtService = new JwtService(SECRET, Duration.ofHours(1));

	@Test
	void tokenCarriesTheUserId() {
		assertThat(jwtService.extractUserId(jwtService.createToken(42L))).isEqualTo(42L);
	}

	@Test
	void rejectsExpiredToken() {
		String expired = new JwtService(SECRET, Duration.ofMinutes(-1)).createToken(42L);

		assertThatThrownBy(() -> jwtService.extractUserId(expired)).isInstanceOf(ExpiredJwtException.class);
	}

	@Test
	void rejectsTokenSignedWithAnotherSecret() {
		String forged = new JwtService("some-other-secret-that-is-also-long-enough", Duration.ofHours(1))
				.createToken(42L);

		assertThatThrownBy(() -> jwtService.extractUserId(forged)).isInstanceOf(SignatureException.class);
	}

	@Test
	void rejectsGarbage() {
		assertThatThrownBy(() -> jwtService.extractUserId("not-a-token")).isInstanceOf(JwtException.class);
	}

	@Test
	void refusesShortSecret() {
		assertThatThrownBy(() -> new JwtService("short", Duration.ofHours(1))).isInstanceOf(WeakKeyException.class);
	}
}
