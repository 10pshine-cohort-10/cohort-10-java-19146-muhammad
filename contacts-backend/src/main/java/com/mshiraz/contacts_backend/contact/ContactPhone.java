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
@Table(name = "contact_phones")
public class ContactPhone {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "contact_id", nullable = false, updatable = false)
	private Contact contact;

	@Column(nullable = false)
	private String label;

	@Column(nullable = false)
	private String phone;

	protected ContactPhone() {
		// needed by JPA
	}

	ContactPhone(Contact contact, String label, String phone) {
		this.contact = contact;
		this.label = label;
		this.phone = phone;
	}

	public String getLabel() {
		return label;
	}

	public String getPhone() {
		return phone;
	}
}
