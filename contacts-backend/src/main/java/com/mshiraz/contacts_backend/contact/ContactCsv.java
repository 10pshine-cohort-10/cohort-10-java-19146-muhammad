package com.mshiraz.contacts_backend.contact;

import java.io.IOException;
import java.io.StringReader;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;

import com.mshiraz.contacts_backend.exception.BadRequestException;

/**
 * Reads and writes the CSV format of Google Contacts, so files can be moved between the two apps.
 * Columns we don't know are ignored.
 */
final class ContactCsv {

	static final int MAX_ROWS = 2000;

	private static final String FIRST_NAME = "First Name";
	private static final String LAST_NAME = "Last Name";
	private static final String TITLE = "Organization Title";
	private static final String EMAIL = "E-mail";
	private static final String PHONE = "Phone";
	private static final String LABEL_SUFFIX = " - Label";
	private static final String VALUE_SUFFIX = " - Value";
	private static final int NO_COLUMN = -1;

	private static final String BYTE_ORDER_MARK = "\uFEFF";
	private static final String DEFAULT_LABEL = "Other";
	// Google puts values with the same label into one cell, and marks the main one with a star
	private static final String VALUE_SEPARATOR = ":::";
	private static final String MAIN_ENTRY_MARK = "* ";

	private static final Pattern PHONE_PUNCTUATION = Pattern.compile("[\\s().-]");
	private static final Pattern PHONE_NUMBER = Pattern.compile("\\+?\\d+");
	private static final Pattern NEEDS_ESCAPE = Pattern.compile("'*([=+\\-@]|\\* ).*", Pattern.DOTALL);

	/** One line of the file. The number is the one a spreadsheet shows, the header is row 1. */
	record Row(int number, ContactRequest contact) {
	}

	/** Where to find the values in a row. */
	private record Columns(int firstName, int lastName, int title, List<EntryColumn> emails,
			List<EntryColumn> phones) {
	}

	private record EntryColumn(int label, int value) {
	}

	private ContactCsv() {
	}

	static byte[] write(List<Contact> contacts) {
		int emailColumns = contacts.stream().mapToInt(contact -> contact.getEmails().size()).max().orElse(1);
		int phoneColumns = contacts.stream().mapToInt(contact -> contact.getPhones().size()).max().orElse(1);

		// Excel only reads the file as UTF-8 when it starts with this mark
		StringBuilder csv = new StringBuilder(BYTE_ORDER_MARK);
		try (CSVPrinter printer = new CSVPrinter(csv, CSVFormat.RFC4180)) {
			List<String> header = new ArrayList<>(List.of(FIRST_NAME, LAST_NAME, TITLE));
			addEntryHeaders(header, EMAIL, emailColumns);
			addEntryHeaders(header, PHONE, phoneColumns);
			printer.printRecord(header);

			for (Contact contact : contacts) {
				List<String> cells = new ArrayList<>();
				cells.add(escape(contact.getFirstName()));
				cells.add(escape(contact.getLastName()));
				cells.add(contact.getTitle() == null ? "" : escape(contact.getTitle()));
				contact.getEmails().forEach(e -> cells.addAll(entryCells(e.getLabel(), e.getEmail())));
				cells.addAll(emptyEntries(emailColumns - contact.getEmails().size()));
				contact.getPhones().forEach(p -> cells.addAll(entryCells(p.getLabel(), p.getPhone())));
				cells.addAll(emptyEntries(phoneColumns - contact.getPhones().size()));
				printer.printRecord(cells);
			}
		} catch (IOException ex) {
			throw new UncheckedIOException(ex); // can't happen, we write to memory
		}
		return csv.toString().getBytes(StandardCharsets.UTF_8);
	}

	private static List<String> entryCells(String label, String value) {
		// a phone starting with + stays as it is, it only has digits after that and can't be a formula
		boolean isPhone = PHONE_NUMBER.matcher(value).matches();
		return List.of(escape(label), isPhone ? value : escape(value));
	}

	/** Keeps the phones below the phone headers when a contact has fewer emails than others. */
	private static List<String> emptyEntries(int count) {
		return Collections.nCopies(count * 2, "");
	}

	/** Only reads the rows, their values are not validated yet. */
	static List<Row> read(byte[] file) {
		// empty lines are kept, otherwise the row numbers would not match the file
		CSVFormat format = CSVFormat.RFC4180.builder().setIgnoreEmptyLines(false).get();
		try (CSVParser parser = CSVParser.parse(new StringReader(decode(file)), format)) {
			Iterator<CSVRecord> records = parser.iterator();
			if (!records.hasNext()) {
				throw new BadRequestException("The file is empty");
			}
			Columns columns = readHeader(records.next());

			List<Row> rows = new ArrayList<>();
			while (records.hasNext()) {
				CSVRecord row = records.next();
				if (row.stream().allMatch(String::isBlank)) {
					continue;
				}
				if (rows.size() == MAX_ROWS) {
					throw new BadRequestException("The file has too many contacts, " + MAX_ROWS + " is the limit");
				}
				rows.add(new Row((int) row.getRecordNumber(), toRequest(row, columns)));
			}
			return rows;
		} catch (IOException | UncheckedIOException _) {
			throw new BadRequestException("The file is not a valid CSV file");
		}
	}

	private static String decode(byte[] file) {
		try {
			// new String(...) would quietly replace broken letters, this throws instead
			String text = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(file)).toString();
			// NUL never shows up in text, and postgres can't store it
			if (text.indexOf('\0') < 0) {
				return text.startsWith(BYTE_ORDER_MARK) ? text.substring(1) : text;
			}
		} catch (CharacterCodingException _) {
			// same message as below
		}
		throw new BadRequestException("The file could not be read. Save it as \"CSV UTF-8\" and try again");
	}

	private static Columns readHeader(CSVRecord header) {
		Map<String, Integer> byName = new HashMap<>();
		for (int i = 0; i < header.size(); i++) {
			byName.putIfAbsent(key(header.get(i)), i);
		}
		List<String> missing = Stream.of(FIRST_NAME, LAST_NAME, valueColumn(EMAIL, 1), valueColumn(PHONE, 1))
				.filter(name -> !byName.containsKey(key(name)))
				.toList();
		if (!missing.isEmpty()) {
			throw new BadRequestException("The first row must have these columns too: " + String.join(", ", missing));
		}
		return new Columns(byName.get(key(FIRST_NAME)), byName.get(key(LAST_NAME)),
				byName.getOrDefault(key(TITLE), NO_COLUMN),
				findEntryColumns(header, byName, EMAIL), findEntryColumns(header, byName, PHONE));
	}

	/** All of them, however many there are. A contact with too many entries is rejected later. */
	private static List<EntryColumn> findEntryColumns(CSVRecord header, Map<String, Integer> byName, String type) {
		Pattern valueColumn = Pattern.compile(key(type) + " \\d+" + VALUE_SUFFIX.toLowerCase(Locale.ROOT));
		List<EntryColumn> columns = new ArrayList<>();
		for (int i = 0; i < header.size(); i++) {
			String name = key(header.get(i));
			if (valueColumn.matcher(name).matches()) {
				String label = name.substring(0, name.length() - VALUE_SUFFIX.length()) + LABEL_SUFFIX.toLowerCase(Locale.ROOT);
				columns.add(new EntryColumn(byName.getOrDefault(label, NO_COLUMN), i));
			}
		}
		return columns;
	}

	private static ContactRequest toRequest(CSVRecord row, Columns columns) {
		return new ContactRequest(
				unescape(cell(row, columns.firstName())),
				unescape(cell(row, columns.lastName())),
				unescape(cell(row, columns.title())),
				readEntries(row, columns.emails(), EmailDto::new),
				readEntries(row, columns.phones(),
						(label, phone) -> new PhoneDto(label, PHONE_PUNCTUATION.matcher(phone).replaceAll(""))));
	}

	private static <T> List<T> readEntries(CSVRecord row, List<EntryColumn> columns,
			BiFunction<String, String, T> create) {
		List<T> entries = new ArrayList<>();
		for (EntryColumn column : columns) {
			if (column.value() >= row.size()) {
				break; // the row is shorter than the header, and the columns are in the order of the file
			}
			String label = readLabel(cell(row, column.label()));
			splitValues(cell(row, column.value())).stream()
					.filter(value -> !value.isBlank())
					.forEach(value -> entries.add(create.apply(label, unescape(value.strip()))));
		}
		return entries;
	}

	/** The star has to go first. A label of ours that starts with one is escaped, so it is kept. */
	private static String readLabel(String cell) {
		String label = cell.startsWith(MAIN_ENTRY_MARK) ? cell.substring(MAIN_ENTRY_MARK.length()).strip() : cell;
		return label.isEmpty() ? DEFAULT_LABEL : unescape(label);
	}

	/** Splits at the separators, but not inside quotes: "a:::b"@example.com is one valid address. */
	private static List<String> splitValues(String cell) {
		List<String> values = new ArrayList<>();
		boolean quoted = false;
		int start = 0;
		int i = 0;
		while (i < cell.length()) {
			if (!quoted && cell.startsWith(VALUE_SEPARATOR, i)) {
				values.add(cell.substring(start, i));
				i += VALUE_SEPARATOR.length();
				start = i;
			} else if (quoted && cell.charAt(i) == '\\') {
				i += 2; // the next character is escaped, so it can't end the quotes
			} else {
				quoted ^= cell.charAt(i) == '"';
				i++;
			}
		}
		values.add(cell.substring(start));
		return values;
	}

	/** Empty when the column is missing, or when the row is shorter than the header. */
	private static String cell(CSVRecord row, int column) {
		return column == NO_COLUMN || column >= row.size() ? "" : row.get(column).strip();
	}

	private static void addEntryHeaders(List<String> header, String type, int count) {
		for (int number = 1; number <= count; number++) {
			header.add(labelColumn(type, number));
			header.add(valueColumn(type, number));
		}
	}

	private static String labelColumn(String type, int number) {
		return type + " " + number + LABEL_SUFFIX;
	}

	private static String valueColumn(String type, int number) {
		return type + " " + number + VALUE_SUFFIX;
	}

	private static String key(String column) {
		return column.strip().toLowerCase(Locale.ROOT);
	}

	/**
	 * Puts a ' in front of a cell like "=1+1", which a spreadsheet would run as a formula, and of one that
	 * starts like Google's star. Cells that already have the ' get one more, so unescape gives back the original.
	 */
	private static String escape(String value) {
		return NEEDS_ESCAPE.matcher(value).matches() ? "'" + value : value;
	}

	private static String unescape(String value) {
		return value.startsWith("'") && NEEDS_ESCAPE.matcher(value).matches() ? value.substring(1) : value;
	}
}
