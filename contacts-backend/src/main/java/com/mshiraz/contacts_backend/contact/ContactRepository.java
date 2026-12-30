package com.mshiraz.contacts_backend.contact;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;

public interface ContactRepository extends JpaRepository<Contact, Long> {

	// always look up by owner too, plain findById would let users read each other's contacts
	Optional<Contact> findByIdAndUserId(Long id, Long userId);

	/** For changes. Locks the row, so two saves of the same contact run one after the other. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<Contact> findWithLockByIdAndUserId(Long id, Long userId);

	/**
	 * Matches on the full name, so "grace", "hopper" and "grace hop" all work. An empty search returns everything.
	 * The escape part makes % and _ count as normal characters.
	 */
	@Query("""
			select c from Contact c
			where c.user.id = :userId
			and lower(concat(c.firstName, ' ', c.lastName))
			like lower(concat('%', :#{escape(#search)}, '%')) escape :#{escapeCharacter()}
			order by lower(c.firstName), lower(c.lastName), c.id
			""")
	Page<Contact> search(Long userId, String search, Pageable pageable);
}
