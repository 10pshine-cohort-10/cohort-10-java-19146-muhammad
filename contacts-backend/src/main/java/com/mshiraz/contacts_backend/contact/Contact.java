package com.mshiraz.contacts_backend.contact;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.annotations.BatchSize;

import com.mshiraz.contacts_backend.user.User;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

@Entity
@Table(name = "contacts")
public class Contact {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false, updatable = false)
	private User user;

	@Column(name = "first_name", nullable = false)
	private String firstName;

	@Column(name = "last_name", nullable = false)
	private String lastName;

	private String title;

	@OneToMany(mappedBy = "contact", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("id")
	@BatchSize(size = 100) // loads the emails of a whole page in one query instead of one per contact
	private List<ContactEmail> emails = new ArrayList<>();

	@OneToMany(mappedBy = "contact", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("id")
	@BatchSize(size = 100)
	private List<ContactPhone> phones = new ArrayList<>();

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected Contact() {
		// needed by JPA
	}

	public Contact(User user, String firstName, String lastName, String title) {
		this.user = user;
		this.createdAt = Instant.now();
		updateDetails(firstName, lastName, title);
	}

	/** Also bumps updatedAt. Not done with @PreUpdate because that is skipped when only emails or phones change. */
	public void updateDetails(String firstName, String lastName, String title) {
		this.firstName = firstName;
		this.lastName = lastName;
		this.title = title;
		this.updatedAt = Instant.now();
	}

	public void addEmail(String label, String email) {
		emails.add(new ContactEmail(this, label, email));
	}

	public void addPhone(String label, String phone) {
		phones.add(new ContactPhone(this, label, phone));
	}

	public void clearEmailsAndPhones() {
		emails.clear();
		phones.clear();
	}

	public Long getId() {
		return id;
	}

	public String getFirstName() {
		return firstName;
	}

	public String getLastName() {
		return lastName;
	}

	public String getTitle() {
		return title;
	}

	public List<ContactEmail> getEmails() {
		return emails;
	}

	public List<ContactPhone> getPhones() {
		return phones;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}
}
