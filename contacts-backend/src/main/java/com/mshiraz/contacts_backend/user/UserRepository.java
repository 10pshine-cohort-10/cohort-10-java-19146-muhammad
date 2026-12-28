package com.mshiraz.contacts_backend.user;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import jakarta.persistence.LockModeType;

public interface UserRepository extends JpaRepository<User, Long> {

	Optional<User> findByEmail(String email);

	Optional<User> findByPhone(String phone);

	boolean existsByEmail(String email);

	boolean existsByPhone(String phone);

	boolean existsByIdAndTokenVersionAndCreatedAtBefore(Long id, Integer tokenVersion, Instant createdBefore);

	/** Locks the row until the transaction ends, so two updates of the same user run one after the other. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<User> findWithLockById(Long id);
}
