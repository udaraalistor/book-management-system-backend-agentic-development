package com.lolctech.book_manager_ai.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class BookRequestTest {

	private static ValidatorFactory factory;

	private static Validator validator;

	@BeforeAll
	static void createValidator() {
		factory = Validation.buildDefaultValidatorFactory();
		validator = factory.getValidator();
	}

	@AfterAll
	static void closeValidator() {
		factory.close();
	}

	@Test
	void normalisesValuesWhenBuilt() {
		BookRequest request = new BookRequest("  Clean Code ", "   ", " Robert C. Martin ", " 978-0-13-235088-4 ",
				new BigDecimal("39.99"));

		assertThat(request.title()).isEqualTo("Clean Code");
		assertThat(request.description()).isNull();
		assertThat(request.author()).isEqualTo("Robert C. Martin");
		assertThat(request.isbn()).isEqualTo("9780132350884");
	}

	@Test
	void upperCasesTheIsbn10CheckCharacter() {
		assertThat(valid().withIsbn("0-8044-2957-x").build().isbn()).isEqualTo("080442957X");
	}

	@Test
	void acceptsAValidRequest() {
		assertThat(validator.validate(valid().build())).isEmpty();
	}

	@ParameterizedTest
	@ValueSource(strings = { "9780132350884", "978-0-13-235088-4", "080442957X", "0-8044-2957-x" })
	void acceptsValidIsbns(String isbn) {
		assertThat(messagesFor(valid().withIsbn(isbn))).isEmpty();
	}

	@ParameterizedTest
	@ValueSource(strings = { "9780132350885", "12345", "ISBN 9780132350884", "97801323508840", "08044295X7" })
	void rejectsInvalidIsbns(String isbn) {
		assertThat(messagesFor(valid().withIsbn(isbn))).containsExactly("ISBN must be a valid ISBN-10 or ISBN-13.");
	}

	@Test
	void reportsEachRuleWithItsMessage() {
		assertThat(messagesFor(valid().withTitle("   "))).containsExactly("Title is required.");
		assertThat(messagesFor(valid().withTitle("x".repeat(256)))).containsExactly("Title must be 255 characters or fewer.");
		assertThat(messagesFor(valid().withDescription("x".repeat(1001))))
			.containsExactly("Description must be 1,000 characters or fewer.");
		assertThat(messagesFor(valid().withAuthor(null))).containsExactly("Author is required.");
		assertThat(messagesFor(valid().withAuthor("x".repeat(256)))).containsExactly("Author must be 255 characters or fewer.");
		assertThat(messagesFor(valid().withIsbn(" - "))).containsExactly("ISBN is required.");
		assertThat(messagesFor(valid().withPrice(null))).containsExactly("Price is required.");
		assertThat(messagesFor(valid().withPrice(new BigDecimal("-1")))).containsExactly("Price cannot be negative.");
		assertThat(messagesFor(valid().withPrice(new BigDecimal("1.234"))))
			.containsExactly("Price must be at most 99,999,999.99 with up to 2 decimal places.");
		assertThat(messagesFor(valid().withPrice(new BigDecimal("100000000"))))
			.containsExactly("Price must be at most 99,999,999.99 with up to 2 decimal places.");
	}

	@Test
	void allowsTheBoundaryValues() {
		assertThat(messagesFor(valid().withPrice(BigDecimal.ZERO))).isEmpty();
		assertThat(messagesFor(valid().withPrice(new BigDecimal("99999999.99")))).isEmpty();
		assertThat(messagesFor(valid().withTitle("x".repeat(255)).withDescription("x".repeat(1000)))).isEmpty();
		assertThat(messagesFor(valid().withDescription(null))).isEmpty();
	}

	private static List<String> messagesFor(Builder builder) {
		Set<ConstraintViolation<BookRequest>> violations = validator.validate(builder.build());
		return violations.stream().map(ConstraintViolation::getMessage).distinct().toList();
	}

	private static Builder valid() {
		return new Builder();
	}

	/** Small helper to vary one field of an otherwise valid request. */
	private static final class Builder {

		private String title = "Clean Code";

		private String description = "A handbook of agile software craftsmanship.";

		private String author = "Robert C. Martin";

		private String isbn = "9780132350884";

		private BigDecimal price = new BigDecimal("39.99");

		Builder withTitle(String value) {
			title = value;
			return this;
		}

		Builder withDescription(String value) {
			description = value;
			return this;
		}

		Builder withAuthor(String value) {
			author = value;
			return this;
		}

		Builder withIsbn(String value) {
			isbn = value;
			return this;
		}

		Builder withPrice(BigDecimal value) {
			price = value;
			return this;
		}

		BookRequest build() {
			return new BookRequest(title, description, author, isbn, price);
		}

	}

}
