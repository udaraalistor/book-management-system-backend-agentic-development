package com.lolctech.book_manager_ai.exception;

/** Another book already has the ISBN. Becomes a 409. */
public class DuplicateIsbnException extends RuntimeException {

	private final String isbn;

	public DuplicateIsbnException(String isbn) {
		super("A book with ISBN " + isbn + " already exists");
		this.isbn = isbn;
	}

	public String getIsbn() {
		return isbn;
	}

}
