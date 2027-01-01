package com.mshiraz.contacts_backend.auth;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {

	private static final String VERSION_CLAIM = "ver";

	private final SecretKey key;
	private final Duration expiration;

	public JwtService(@Value("${app.jwt.secret}") String secret,
			@Value("${app.jwt.expiration}") Duration expiration) {
		// throws if the secret is shorter than 32 bytes, so a weak one never makes it past startup
		this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
		this.expiration = expiration;
	}

	public String createToken(Long userId, int tokenVersion) {
		Instant now = Instant.now();
		return Jwts.builder()
				.id(UUID.randomUUID().toString())
				.subject(String.valueOf(userId))
				.claim(VERSION_CLAIM, tokenVersion)
				.issuedAt(Date.from(now))
				.expiration(Date.from(now.plus(expiration)))
				.signWith(key)
				.compact();
	}

	/** Null for tokens from before versions existed, those don't match any account. */
	public Integer versionOf(Claims claims) {
		return claims.get(VERSION_CLAIM, Integer.class);
	}

	/**
	 * Checks the token and returns what is inside it. The subject is the user id.
	 *
	 * @throws io.jsonwebtoken.JwtException if the token is expired, tampered with or not a JWT
	 */
	public Claims parse(String token) {
		return Jwts.parser()
				.verifyWith(key)
				.build()
				.parseSignedClaims(token)
				.getPayload();
	}
}
