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
		assertThat(jwtService.parse(jwtService.createToken(42L, 0)).getSubject()).isEqualTo("42");
	}

	@Test
	void tokenCarriesTheVersion() {
		assertThat(jwtService.versionOf(jwtService.parse(jwtService.createToken(42L, 3)))).isEqualTo(3);
	}

	@Test
	void rejectsExpiredToken() {
		String expired = new JwtService(SECRET, Duration.ofMinutes(-1)).createToken(42L, 0);

		assertThatThrownBy(() -> jwtService.parse(expired)).isInstanceOf(ExpiredJwtException.class);
	}

	@Test
	void rejectsTokenSignedWithAnotherSecret() {
		String forged = new JwtService("some-other-secret-that-is-also-long-enough", Duration.ofHours(1))
				.createToken(42L, 0);

		assertThatThrownBy(() -> jwtService.parse(forged)).isInstanceOf(SignatureException.class);
	}

	@Test
	void rejectsGarbage() {
		assertThatThrownBy(() -> jwtService.parse("not-a-token")).isInstanceOf(JwtException.class);
	}

	@Test
	void refusesShortSecret() {
		Duration expiration = Duration.ofHours(1);
		assertThatThrownBy(() -> new JwtService("short", expiration)).isInstanceOf(WeakKeyException.class);
	}
}
