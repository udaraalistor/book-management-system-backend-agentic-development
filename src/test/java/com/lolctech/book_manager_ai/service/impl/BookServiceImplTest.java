package com.lolctech.book_manager_ai.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;

import com.lolctech.book_manager_ai.dto.BookRequest;
import com.lolctech.book_manager_ai.dto.BookResponse;
import com.lolctech.book_manager_ai.entity.Book;
import com.lolctech.book_manager_ai.exception.BookNotFoundException;
import com.lolctech.book_manager_ai.exception.DuplicateIsbnException;
import com.lolctech.book_manager_ai.mapper.BookMapper;
import com.lolctech.book_manager_ai.repository.BookRepository;

@ExtendWith(MockitoExtension.class)
class BookServiceImplTest {

	private static final String CLEAN_CODE_ISBN = "9780132350884";

	private static final String DUNE_ISBN = "9780441172719";

	@Mock
	private BookRepository bookRepository;

	private BookServiceImpl bookService;

	@BeforeEach
	void createService() {
		bookService = new BookServiceImpl(bookRepository, new BookMapper());
	}

	@Test
	void findAllReturnsEveryBookSortedById() {
		when(bookRepository.findAll(Sort.by("id")))
			.thenReturn(List.of(book(1L, "Clean Code", CLEAN_CODE_ISBN), book(2L, "Dune", DUNE_ISBN)));

		List<BookResponse> books = bookService.findAll();

		assertThat(books).extracting(BookResponse::id, BookResponse::title)
			.containsExactly(tuple(1L, "Clean Code"), tuple(2L, "Dune"));
	}

	@Test
	void findAllReturnsAnEmptyListWhenThereAreNoBooks() {
		when(bookRepository.findAll(Sort.by("id"))).thenReturn(List.of());

		assertThat(bookService.findAll()).isEmpty();
	}

	@Test
	void createSavesTheBookAndReturnsItWithItsId() {
		when(bookRepository.existsByIsbn(CLEAN_CODE_ISBN)).thenReturn(false);
		when(bookRepository.saveAndFlush(any(Book.class))).thenAnswer(invocation -> {
			Book saved = invocation.getArgument(0);
			ReflectionTestUtils.setField(saved, "id", 1L);
			return saved;
		});

		BookResponse created = bookService.create(
				new BookRequest("Clean Code", null, "Robert C. Martin", CLEAN_CODE_ISBN, new BigDecimal("39.9")));

		assertThat(created).isEqualTo(new BookResponse(1L, "Clean Code", null, "Robert C. Martin", CLEAN_CODE_ISBN,
				new BigDecimal("39.90")));
	}

	@Test
	void createRejectsAnIsbnThatIsAlreadyTaken() {
		when(bookRepository.existsByIsbn(CLEAN_CODE_ISBN)).thenReturn(true);

		assertThatThrownBy(() -> bookService.create(request("Another title", CLEAN_CODE_ISBN)))
			.isInstanceOf(DuplicateIsbnException.class)
			.hasMessage("A book with ISBN 9780132350884 already exists");
		verify(bookRepository, never()).saveAndFlush(any());
	}

	@Test
	void createTurnsARaceOnTheUniqueIsbnIndexIntoADuplicate() {
		when(bookRepository.existsByIsbn(CLEAN_CODE_ISBN)).thenReturn(false);
		when(bookRepository.saveAndFlush(any(Book.class))).thenThrow(new DataIntegrityViolationException(
				"could not execute statement", new SQLIntegrityConstraintViolationException(
						"Duplicate entry '9780132350884' for key 'books.uk_books_isbn'")));

		assertThatThrownBy(() -> bookService.create(request("Clean Code", CLEAN_CODE_ISBN)))
			.isInstanceOf(DuplicateIsbnException.class)
			.hasMessage("A book with ISBN 9780132350884 already exists");
	}

	@Test
	void createLetsOtherIntegrityErrorsThrough() {
		when(bookRepository.existsByIsbn(CLEAN_CODE_ISBN)).thenReturn(false);
		DataIntegrityViolationException other = new DataIntegrityViolationException("could not execute statement",
				new SQLIntegrityConstraintViolationException("Column 'title' cannot be null"));
		when(bookRepository.saveAndFlush(any(Book.class))).thenThrow(other);

		assertThatThrownBy(() -> bookService.create(request("Clean Code", CLEAN_CODE_ISBN))).isSameAs(other);
	}

	@Test
	void updateReplacesEveryFieldExceptTheId() {
		Book existing = book(1L, "Clean Code", CLEAN_CODE_ISBN);
		when(bookRepository.findById(1L)).thenReturn(Optional.of(existing));
		when(bookRepository.existsByIsbnAndIdNot(DUNE_ISBN, 1L)).thenReturn(false);
		when(bookRepository.saveAndFlush(existing)).thenReturn(existing);

		BookResponse updated = bookService.update(1L,
				new BookRequest("Dune", "Desert planet.", "Frank Herbert", DUNE_ISBN, new BigDecimal("12.5")));

		assertThat(updated).isEqualTo(
				new BookResponse(1L, "Dune", "Desert planet.", "Frank Herbert", DUNE_ISBN, new BigDecimal("12.50")));
	}

	@Test
	void updateAllowsABookToKeepItsOwnIsbn() {
		Book existing = book(1L, "Clean Code", CLEAN_CODE_ISBN);
		when(bookRepository.findById(1L)).thenReturn(Optional.of(existing));
		when(bookRepository.existsByIsbnAndIdNot(CLEAN_CODE_ISBN, 1L)).thenReturn(false);
		when(bookRepository.saveAndFlush(existing)).thenReturn(existing);

		BookResponse updated = bookService.update(1L, request("Clean Code, 2nd printing", CLEAN_CODE_ISBN));

		assertThat(updated.title()).isEqualTo("Clean Code, 2nd printing");
		assertThat(updated.isbn()).isEqualTo(CLEAN_CODE_ISBN);
	}

	@Test
	void updateRejectsAnUnknownId() {
		when(bookRepository.findById(42L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> bookService.update(42L, request("Dune", DUNE_ISBN)))
			.isInstanceOf(BookNotFoundException.class)
			.hasMessage("Book with id 42 not found");
		verify(bookRepository, never()).saveAndFlush(any());
	}

	@Test
	void updateRejectsAnIsbnThatAnotherBookHas() {
		Book existing = book(1L, "Clean Code", CLEAN_CODE_ISBN);
		when(bookRepository.findById(1L)).thenReturn(Optional.of(existing));
		when(bookRepository.existsByIsbnAndIdNot(DUNE_ISBN, 1L)).thenReturn(true);

		assertThatThrownBy(() -> bookService.update(1L, request("Clean Code", DUNE_ISBN)))
			.isInstanceOf(DuplicateIsbnException.class);
		assertThat(existing.getIsbn()).isEqualTo(CLEAN_CODE_ISBN);
		verify(bookRepository, never()).saveAndFlush(any());
	}

	@Test
	void deleteRemovesAnExistingBook() {
		when(bookRepository.existsById(1L)).thenReturn(true);

		bookService.delete(1L);

		verify(bookRepository).deleteById(1L);
	}

	@Test
	void deleteRejectsAnUnknownId() {
		when(bookRepository.existsById(42L)).thenReturn(false);

		assertThatThrownBy(() -> bookService.delete(42L)).isInstanceOf(BookNotFoundException.class)
			.hasMessage("Book with id 42 not found");
		verify(bookRepository, never()).deleteById(any());
	}

	private static BookRequest request(String title, String isbn) {
		return new BookRequest(title, null, "Robert C. Martin", isbn, new BigDecimal("39.99"));
	}

	private static Book book(Long id, String title, String isbn) {
		Book book = new Book(title, null, "Some Author", isbn, new BigDecimal("10.00"));
		ReflectionTestUtils.setField(book, "id", id);
		return book;
	}

}
