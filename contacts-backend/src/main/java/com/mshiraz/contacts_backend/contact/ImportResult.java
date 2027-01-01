package com.mshiraz.contacts_backend.contact;

import java.util.List;

/** Row numbers are the ones a spreadsheet shows, so the first contact is in row 2. */
public record ImportResult(int imported, List<Integer> duplicateRows, List<RejectedRow> rejectedRows) {

	public record RejectedRow(int row, List<String> reasons) {
	}
}
