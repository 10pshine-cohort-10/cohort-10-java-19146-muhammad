package com.mshiraz.contacts_backend.contact;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "contact_emails")
public class ContactEmail {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "contact_id", nullable = false, updatable = false)
	private Contact contact;

	@Column(nullable = false)
	private String label;

	@Column(nullable = false)
	private String email;

	protected ContactEmail() {
		// needed by JPA
	}

	ContactEmail(Contact contact, String label, String email) {
		this.contact = contact;
		this.label = label;
		this.email = email;
	}

	public String getLabel() {
		return label;
	}

	public String getEmail() {
		return email;
	}
}
