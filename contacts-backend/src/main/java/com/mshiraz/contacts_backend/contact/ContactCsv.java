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

	// a contact can have 10, so a row with more still gets rejected. just stops a file with thousands of columns
	private static final int MAX_ENTRY_COLUMNS = 20;

	private static final String FIRST_NAME = "First Name";
	private static final String LAST_NAME = "Last Name";
	private static final String TITLE = "Organization Title";
	private static final String EMAIL = "E-mail";
	private static final String PHONE = "Phone";

	private static final String BYTE_ORDER_MARK = "\uFEFF";
	private static final String DEFAULT_LABEL = "Other";
	// Google puts values with the same label into one cell, and marks the main one with a star
	private static final String VALUE_SEPARATOR = ":::";
	private static final String MAIN_ENTRY_MARK = "* ";

	private static final Pattern PHONE_PUNCTUATION = Pattern.compile("[\\s().-]");
	private static final Pattern PHONE_NUMBER = Pattern.compile("\\+?\\d+");
	private static final Pattern FORMULA = Pattern.compile("'*[=+\\-@].*", Pattern.DOTALL);

	/** One line of the file. The number is the one a spreadsheet shows, the header is row 1. */
	record Row(int number, ContactRequest contact) {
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
				cells.add(escapeFormula(contact.getFirstName()));
				cells.add(escapeFormula(contact.getLastName()));
				cells.add(contact.getTitle() == null ? "" : escapeFormula(contact.getTitle()));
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
		return List.of(escapeFormula(label), isPhone ? value : escapeFormula(value));
	}

	/** Keeps the phones below the phone headers when a contact has fewer emails than others. */
	private static List<String> emptyEntries(int count) {
		return Collections.nCopies(count * 2, "");
	}

	/** Only reads the rows, their values are not validated yet. */
	static List<Row> read(byte[] file) {
		List<CSVRecord> records = parse(decode(file));
		if (records.isEmpty()) {
			throw new BadRequestException("The file is empty");
		}
		Map<String, Integer> columns = readHeader(records.getFirst());

		List<CSVRecord> filledRows = records.stream().skip(1)
				.filter(row -> row.stream().anyMatch(cell -> !cell.isBlank()))
				.toList();
		if (filledRows.size() > MAX_ROWS) {
			throw new BadRequestException("The file has too many contacts, " + MAX_ROWS + " is the limit");
		}
		return filledRows.stream()
				.map(row -> new Row((int) row.getRecordNumber(), toRequest(row, columns)))
				.toList();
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

	private static List<CSVRecord> parse(String text) {
		// empty lines are kept, otherwise the row numbers would not match the file
		CSVFormat format = CSVFormat.RFC4180.builder().setIgnoreEmptyLines(false).get();
		try (CSVParser parser = CSVParser.parse(new StringReader(text), format)) {
			return parser.getRecords();
		} catch (IOException | UncheckedIOException _) {
			throw new BadRequestException("The file is not a valid CSV file");
		}
	}

	private static Map<String, Integer> readHeader(CSVRecord header) {
		Map<String, Integer> columns = new HashMap<>();
		for (int i = 0; i < header.size(); i++) {
			columns.putIfAbsent(key(header.get(i).strip()), i);
		}
		List<String> missing = Stream.of(FIRST_NAME, LAST_NAME, valueColumn(EMAIL, 1), valueColumn(PHONE, 1))
				.filter(name -> !columns.containsKey(key(name)))
				.toList();
		if (!missing.isEmpty()) {
			throw new BadRequestException("The first row must have these columns too: " + String.join(", ", missing));
		}
		return columns;
	}

	private static ContactRequest toRequest(CSVRecord row, Map<String, Integer> columns) {
		return new ContactRequest(
				cell(row, columns, FIRST_NAME),
				cell(row, columns, LAST_NAME),
				cell(row, columns, TITLE),
				readEntries(row, columns, EMAIL, EmailDto::new),
				readEntries(row, columns, PHONE,
						(label, phone) -> new PhoneDto(label, PHONE_PUNCTUATION.matcher(phone).replaceAll(""))));
	}

	private static <T> List<T> readEntries(CSVRecord row, Map<String, Integer> columns, String type,
			BiFunction<String, String, T> create) {
		List<T> entries = new ArrayList<>();
		for (int number = 1; number <= MAX_ENTRY_COLUMNS; number++) {
			String label = cell(row, columns, labelColumn(type, number));
			if (label.startsWith(MAIN_ENTRY_MARK)) {
				label = label.substring(MAIN_ENTRY_MARK.length()).strip();
			}
			for (String value : cell(row, columns, valueColumn(type, number)).split(VALUE_SEPARATOR)) {
				if (!value.isBlank()) {
					entries.add(create.apply(label.isEmpty() ? DEFAULT_LABEL : label, value.strip()));
				}
			}
		}
		return entries;
	}

	/** Empty when the column is missing, or when the row is shorter than the header. */
	private static String cell(CSVRecord row, Map<String, Integer> columns, String column) {
		Integer index = columns.get(key(column));
		return index == null || index >= row.size() ? "" : unescapeFormula(row.get(index).strip());
	}

	private static void addEntryHeaders(List<String> header, String type, int count) {
		for (int number = 1; number <= count; number++) {
			header.add(labelColumn(type, number));
			header.add(valueColumn(type, number));
		}
	}

	private static String labelColumn(String type, int number) {
		return type + " " + number + " - Label";
	}

	private static String valueColumn(String type, int number) {
		return type + " " + number + " - Value";
	}

	private static String key(String column) {
		return column.toLowerCase(Locale.ROOT);
	}

	/** A spreadsheet runs a cell like "=1+1" as a formula, with a ' in front it stays text. */
	private static String escapeFormula(String value) {
		return FORMULA.matcher(value).matches() ? "'" + value : value;
	}

	private static String unescapeFormula(String value) {
		return value.startsWith("'") && FORMULA.matcher(value).matches() ? value.substring(1) : value;
	}
}
