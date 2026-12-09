package com.lolctech.book_manager_ai.exception;

/** No book has the requested id. Becomes a 404. */
public class BookNotFoundException extends RuntimeException {

	private final Long id;

	public BookNotFoundException(Long id) {
		super("Book with id " + id + " not found");
		this.id = id;
	}

	public Long getId() {
		return id;
	}

}
