package com.mshiraz.contacts_backend.contact;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ContactRepository extends JpaRepository<Contact, Long> {

	// always look up by owner too, plain findById would let users read each other's contacts
	Optional<Contact> findByIdAndUserId(Long id, Long userId);
}
