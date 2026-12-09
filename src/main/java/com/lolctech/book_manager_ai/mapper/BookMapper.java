package com.lolctech.book_manager_ai.mapper;

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.springframework.stereotype.Component;

import com.lolctech.book_manager_ai.dto.BookRequest;
import com.lolctech.book_manager_ai.dto.BookResponse;
import com.lolctech.book_manager_ai.entity.Book;

/** Converts between the {@link Book} entity and the API's DTOs. Expects validated requests. */
@Component
public class BookMapper {

	public Book toEntity(BookRequest request) {
		return new Book(request.title(), request.description(), request.author(), request.isbn(),
				toMoney(request.price()));
	}

	public void updateEntity(Book book, BookRequest request) {
		book.setTitle(request.title());
		book.setDescription(request.description());
		book.setAuthor(request.author());
		book.setIsbn(request.isbn());
		book.setPrice(toMoney(request.price()));
	}

	public BookResponse toResponse(Book book) {
		return new BookResponse(book.getId(), book.getTitle(), book.getDescription(), book.getAuthor(),
				book.getIsbn(), book.getPrice());
	}

	/** Prices always carry two decimals, matching DECIMAL(10,2); validation already capped them at two. */
	private static BigDecimal toMoney(BigDecimal price) {
		return price.setScale(2, RoundingMode.UNNECESSARY);
	}

}
