package com.lolctech.book_manager_ai.dto;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;

/** A book as the API returns it (spec §4.2). {@code description} is {@code null} when absent. */
@JsonPropertyOrder({ "id", "title", "description", "author", "isbn", "price" })
public record BookResponse(Long id, String title, String description, String author, String isbn,
		BigDecimal price) {
}
