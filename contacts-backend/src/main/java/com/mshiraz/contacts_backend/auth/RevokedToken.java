package com.mshiraz.contacts_backend.auth;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** A login token that was logged out. Only its id is stored, never the token itself. */
@Entity
@Table(name = "revoked_tokens")
public class RevokedToken {

	@Id
	private String id;

	@Column(name = "expires_at", nullable = false)
	private Instant expiresAt;

	protected RevokedToken() {
		// needed by JPA
	}
}
