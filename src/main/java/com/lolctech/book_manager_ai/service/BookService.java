package com.lolctech.book_manager_ai.service;

import java.util.List;

import com.lolctech.book_manager_ai.dto.BookRequest;
import com.lolctech.book_manager_ai.dto.BookResponse;

/**
 * The book service contract. It speaks DTOs only, so the JPA entity never reaches the
 * controller (architecture.md §3.4).
 */
public interface BookService {

	/** All books, sorted by id. */
	List<BookResponse> findAll();

	/** @throws com.lolctech.book_manager_ai.exception.DuplicateIsbnException if the ISBN is taken */
	BookResponse create(BookRequest request);

	/**
	 * Replaces every field of the book except its id.
	 * @throws com.lolctech.book_manager_ai.exception.BookNotFoundException if no book has the id
	 * @throws com.lolctech.book_manager_ai.exception.DuplicateIsbnException if another book has the ISBN
	 */
	BookResponse update(Long id, BookRequest request);

	/** @throws com.lolctech.book_manager_ai.exception.BookNotFoundException if no book has the id */
	void delete(Long id);

}
