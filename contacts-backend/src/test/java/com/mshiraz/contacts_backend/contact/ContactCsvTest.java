package com.mshiraz.contacts_backend.contact;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.mshiraz.contacts_backend.exception.BadRequestException;

class ContactCsvTest {

	private static final String HEADER = "First Name,Last Name,Organization Title,"
			+ "E-mail 1 - Label,E-mail 1 - Value,Phone 1 - Label,Phone 1 - Value\r\n";

	private static List<ContactCsv.Row> read(String csv) {
		return ContactCsv.read(csv.getBytes(StandardCharsets.UTF_8));
	}

	@Test
	void exportedFileCanBeReadBack() {
		Contact contact = new Contact(null, "Zoë \"Zo\"", "O'Neil, Jr.", "=1+1");
		contact.addEmail("work", "zoe@example.com");
		contact.addEmail("'-home", "+zo@example.com");
		contact.addPhone("mobile", "+923001234567");
		Contact plain = new Contact(null, "Ali", "Khan", null);
		plain.addEmail("work", "ali@example.com");
		plain.addPhone("home", "0421234567");

		byte[] file = ContactCsv.write(List.of(contact, plain));

		assertThat(new String(file, StandardCharsets.UTF_8))
				.startsWith("\uFEFFFirst Name,Last Name,Organization Title,E-mail 1 - Label,E-mail 1 - Value,E-mail 2")
				.contains("'=1+1", "''-home", "'+zo@example.com", ",+923001234567");
		assertThat(ContactCsv.read(file)).extracting(ContactCsv.Row::contact).containsExactly(
				new ContactRequest("Zoë \"Zo\"", "O'Neil, Jr.", "=1+1",
						List.of(new EmailDto("work", "zoe@example.com"), new EmailDto("'-home", "+zo@example.com")),
						List.of(new PhoneDto("mobile", "+923001234567"))),
				new ContactRequest("Ali", "Khan", "", List.of(new EmailDto("work", "ali@example.com")),
						List.of(new PhoneDto("home", "0421234567"))));
	}

	@Test
	void keepsValuesThatLookLikeGoogleSyntax() {
		Contact contact = new Contact(null, "Ada", "Lovelace", null);
		contact.addEmail("* Home", "\"a:::b\"@example.com");
		contact.addEmail("'* Work", "\"a\\\" ::: b\"@example.com");
		contact.addPhone("*", "0421234567");

		assertThat(ContactCsv.read(ContactCsv.write(List.of(contact)))).extracting(ContactCsv.Row::contact)
				.containsExactly(new ContactRequest("Ada", "Lovelace", "",
						List.of(new EmailDto("* Home", "\"a:::b\"@example.com"),
								new EmailDto("'* Work", "\"a\\\" ::: b\"@example.com")),
						List.of(new PhoneDto("*", "0421234567"))));
	}

	@Test
	void splitsGoogleValuesAroundAQuotedAddress() {
		assertThat(read(HEADER + "Ada,Lovelace,,* '* Home,\"\"\"a:::b\"\"@example.com ::: '+c@example.com\",,123\n"))
				.first().extracting(row -> row.contact().emails()).isEqualTo(List.of(
						new EmailDto("* Home", "\"a:::b\"@example.com"), new EmailDto("* Home", "+c@example.com")));
	}

	@Test
	void readsEveryNumberedColumn() {
		assertThat(read("First Name,Last Name,E-mail 1 - Value,Phone 1 - Value,E-mail 25 - Label,E-mail 25 - Value\n"
				+ "Ada,Lovelace,ada@example.com,0421234567,Work,late@example.com\n"))
				.first().extracting(row -> row.contact().emails()).isEqualTo(List.of(
						new EmailDto("Other", "ada@example.com"), new EmailDto("Work", "late@example.com")));
	}

	@Test
	void readsAGoogleExport() {
		List<ContactCsv.Row> rows = read("""
				Nickname,Last Name,First Name,E-mail 1 - Label,E-mail 1 - Value,Phone 1 - Label,Phone 1 - Value
				Sunny,Khalid,Sana,* Work,sana@example.com ::: s@example.com,,+92 (300) 123-4567
				""");

		assertThat(rows).containsExactly(new ContactCsv.Row(2, new ContactRequest("Sana", "Khalid", "",
				List.of(new EmailDto("Work", "sana@example.com"), new EmailDto("Work", "s@example.com")),
				List.of(new PhoneDto("Other", "+923001234567")))));
	}

	@Test
	void rowNumbersMatchTheSpreadsheet() {
		assertThat(read(HEADER + "\r\nAda,\"Love\r\nlace\"\r\n,,,\r\nEve,Short\r\n"))
				.extracting(ContactCsv.Row::number).containsExactly(3, 5);
	}

	@Test
	void rejectsFilesItCannotRead() {
		assertThatThrownBy(() -> read("")).isInstanceOf(BadRequestException.class);
		assertThatThrownBy(() -> read("name;phone\nAda;123"))
				.isInstanceOf(BadRequestException.class).hasMessageContaining("First Name, Last Name, E-mail 1");
		assertThatThrownBy(() -> read(HEADER + "\"Ada,Lovelace"))
				.isInstanceOf(BadRequestException.class).hasMessageContaining("not a valid CSV");
		assertThatThrownBy(() -> read(HEADER + "A\0da,Lovelace"))
				.isInstanceOf(BadRequestException.class).hasMessageContaining("CSV UTF-8");
		assertThatThrownBy(() -> ContactCsv.read((HEADER + "Zoë,X").getBytes(StandardCharsets.ISO_8859_1)))
				.isInstanceOf(BadRequestException.class).hasMessageContaining("CSV UTF-8");
		assertThatThrownBy(() -> read(HEADER + "Ada,Lovelace\n".repeat(ContactCsv.MAX_ROWS + 1)))
				.isInstanceOf(BadRequestException.class).hasMessageContaining("2000");
	}
}
