package com.lolctech.book_manager_ai.dto;

import java.math.BigDecimal;
import java.util.Locale;

import org.hibernate.validator.constraints.ISBN;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Body of create and update requests (spec §4.2). Values are normalised when the record is
 * built, so validation sees exactly what will be saved (spec §4.1). Unknown properties, such
 * as an {@code id}, are ignored.
 * <p>
 * The ISBN needs both checks: {@code @Pattern} for the shape (10 or 13 characters) and
 * {@code @ISBN} for the check digit. {@code @ISBN} alone skips any character that isn't a digit
 * or {@code X}, so it would accept input that doesn't fit the column.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record BookRequest(

		@NotBlank(message = "Title is required.")
		@Size(max = 255, message = "Title must be 255 characters or fewer.")
		String title,

		@Size(max = 1000, message = "Description must be 1,000 characters or fewer.")
		String description,

		@NotBlank(message = "Author is required.")
		@Size(max = 255, message = "Author must be 255 characters or fewer.")
		String author,

		@NotBlank(message = "ISBN is required.")
		@Pattern(regexp = "\\d{9}[\\dX]|\\d{13}", message = "ISBN must be a valid ISBN-10 or ISBN-13.")
		@ISBN(type = ISBN.Type.ANY, message = "ISBN must be a valid ISBN-10 or ISBN-13.")
		String isbn,

		@NotNull(message = "Price is required.")
		@DecimalMin(value = "0.00", message = "Price cannot be negative.")
		@Digits(integer = 8, fraction = 2,
				message = "Price must be at most 99,999,999.99 with up to 2 decimal places.")
		BigDecimal price) {

	public BookRequest {
		title = strip(title);
		description = emptyToNull(strip(description));
		author = strip(author);
		isbn = emptyToNull(normaliseIsbn(isbn));
	}

	private static String strip(String value) {
		return value == null ? null : value.strip();
	}

	private static String emptyToNull(String value) {
		return value == null || value.isEmpty() ? null : value;
	}

	/** Removes spaces and hyphens and upper-cases a trailing {@code x}: "978-0-13-235088-4" → "9780132350884". */
	private static String normaliseIsbn(String value) {
		return value == null ? null : value.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
	}

}
