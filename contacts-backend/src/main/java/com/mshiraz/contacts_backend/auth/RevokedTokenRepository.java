package com.mshiraz.contacts_backend.auth;

import java.time.Instant;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface RevokedTokenRepository extends JpaRepository<RevokedToken, String> {

	/** Does nothing if the token is already in there, so logging out twice at once is fine. */
	@Modifying
	@Query(value = "insert into revoked_tokens (id, expires_at) values (:id, :expiresAt) on conflict do nothing",
			nativeQuery = true)
	void revoke(String id, Instant expiresAt);

	@Modifying
	@Query("delete from RevokedToken t where t.expiresAt < :now")
	void deleteExpired(Instant now);
}
