package com.lolctech.book_manager_ai.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.lolctech.book_manager_ai.entity.Book;

public interface BookRepository extends JpaRepository<Book, Long> {

	/** Whether any book already uses this (normalised) ISBN. */
	boolean existsByIsbn(String isbn);

	/** Whether a book other than {@code id} already uses this (normalised) ISBN. */
	boolean existsByIsbnAndIdNot(String isbn, Long id);

}
