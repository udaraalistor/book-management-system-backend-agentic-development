package com.lolctech.book_manager_ai.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.Locale;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import com.lolctech.book_manager_ai.entity.Book;

@DataJpaTest
class BookRepositoryTest {

	@Autowired
	private BookRepository bookRepository;

	@Test
	void findsBooksByIsbn() {
		Book saved = bookRepository.saveAndFlush(book("9780132350884"));

		assertThat(bookRepository.existsByIsbn("9780132350884")).isTrue();
		assertThat(bookRepository.existsByIsbn("9780441172719")).isFalse();
		assertThat(bookRepository.existsByIsbnAndIdNot("9780132350884", saved.getId())).isFalse();
		assertThat(bookRepository.existsByIsbnAndIdNot("9780132350884", saved.getId() + 1)).isTrue();
	}

	@Test
	void uniqueIndexRejectsADuplicateIsbnAndNamesTheConstraint() {
		bookRepository.saveAndFlush(book("9780132350884"));

		assertThatThrownBy(() -> bookRepository.saveAndFlush(book("9780132350884")))
			.isInstanceOf(DataIntegrityViolationException.class)
			.satisfies(ex -> assertThat(((DataIntegrityViolationException) ex).getMostSpecificCause()
				.getMessage()
				.toLowerCase(Locale.ROOT)).contains(Book.ISBN_UNIQUE_CONSTRAINT));
	}

	private static Book book(String isbn) {
		return new Book("Clean Code", null, "Robert C. Martin", isbn, new BigDecimal("39.99"));
	}

}
