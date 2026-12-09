package com.lolctech.book_manager_ai.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

import com.lolctech.book_manager_ai.dto.BookRequest;
import com.lolctech.book_manager_ai.dto.BookResponse;
import com.lolctech.book_manager_ai.exception.BookNotFoundException;
import com.lolctech.book_manager_ai.exception.DuplicateIsbnException;
import com.lolctech.book_manager_ai.service.BookService;

@WebMvcTest(BookController.class)
class BookControllerTest {

	private static final String CLEAN_CODE_JSON = """
			{"title": "Clean Code", "description": null, "author": "Robert C. Martin",
			 "isbn": "9780132350884", "price": 39.99}
			""";

	private static final BookResponse CLEAN_CODE = new BookResponse(1L, "Clean Code", null, "Robert C. Martin",
			"9780132350884", new BigDecimal("39.99"));

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private BookService bookService;

	@Test
	void getAllReturnsTheBooksInTheContractShape() throws Exception {
		when(bookService.findAll()).thenReturn(List.of(CLEAN_CODE));

		mockMvc.perform(get("/api/books"))
			.andExpect(status().isOk())
			.andExpect(content().contentType(MediaType.APPLICATION_JSON))
			.andExpect(content().json("""
					[{"id": 1, "title": "Clean Code", "description": null, "author": "Robert C. Martin",
					  "isbn": "9780132350884", "price": 39.99}]
					""", JsonCompareMode.STRICT));
	}

	@Test
	void getAllReturnsAnEmptyArrayWhenThereAreNoBooks() throws Exception {
		when(bookService.findAll()).thenReturn(List.of());

		mockMvc.perform(get("/api/books")).andExpect(status().isOk()).andExpect(content().json("[]"));
	}

	@Test
	void createReturns201WithTheLocationOfTheNewBook() throws Exception {
		when(bookService.create(any())).thenReturn(CLEAN_CODE);

		mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON).content(CLEAN_CODE_JSON))
			.andExpect(status().isCreated())
			.andExpect(header().string("Location", "http://localhost/api/books/1"))
			.andExpect(jsonPath("$.id").value(1))
			.andExpect(jsonPath("$.isbn").value("9780132350884"));
	}

	@Test
	void createPassesTheNormalisedRequestToTheServiceAndIgnoresAnId() throws Exception {
		when(bookService.create(any())).thenReturn(CLEAN_CODE);

		mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON).content("""
				{"id": 99, "title": "  Clean Code ", "description": "  ", "author": " Robert C. Martin ",
				 "isbn": "978-0-13-235088-4", "price": 39.99}
				""")).andExpect(status().isCreated());

		verify(bookService).create(new BookRequest("Clean Code", null, "Robert C. Martin", "9780132350884",
				new BigDecimal("39.99")));
	}

	@Test
	void invalidBodyReturns400WithOneMessagePerField() throws Exception {
		mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON).content("""
				{"title": "  ", "author": "Robert C. Martin", "isbn": "12345", "price": -1}
				"""))
			.andExpect(status().isBadRequest())
			.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(content().json("""
					{"type": "about:blank", "title": "Bad Request", "status": 400,
					 "detail": "Validation failed", "instance": "/api/books",
					 "errors": {"title": "Title is required.",
					            "isbn": "ISBN must be a valid ISBN-10 or ISBN-13.",
					            "price": "Price cannot be negative."}}
					""", JsonCompareMode.STRICT));
		verifyNoInteractions(bookService);
	}

	@Test
	void aFieldThatBreaksTwoRulesGetsTheFirstRulesMessage() throws Exception {
		mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON).content("""
				{"title": "Clean Code", "author": "Robert C. Martin", "isbn": "9780132350884", "price": -1.234}
				"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors.price").value("Price cannot be negative."));
	}

	@Test
	void malformedJsonReturns400() throws Exception {
		expectBadBody("{\"title\": ");
	}

	@Test
	void aFieldOfTheWrongTypeReturns400() throws Exception {
		expectBadBody("""
				{"title": "Clean Code", "author": "Robert C. Martin", "isbn": "9780132350884", "price": "abc"}
				""");
	}

	@Test
	void aNonNumericIdReturns400() throws Exception {
		mockMvc.perform(put("/api/books/abc").contentType(MediaType.APPLICATION_JSON).content(CLEAN_CODE_JSON))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("Book id must be a number"));
		mockMvc.perform(delete("/api/books/abc"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("Book id must be a number"));
		verifyNoInteractions(bookService);
	}

	@Test
	void updateReturns200WithTheUpdatedBook() throws Exception {
		when(bookService.update(eq(1L), any())).thenReturn(CLEAN_CODE);

		mockMvc.perform(put("/api/books/1").contentType(MediaType.APPLICATION_JSON).content(CLEAN_CODE_JSON))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.title").value("Clean Code"));
	}

	@Test
	void updateOfAnUnknownBookReturns404() throws Exception {
		when(bookService.update(eq(42L), any())).thenThrow(new BookNotFoundException(42L));

		mockMvc.perform(put("/api/books/42").contentType(MediaType.APPLICATION_JSON).content(CLEAN_CODE_JSON))
			.andExpect(status().isNotFound())
			.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(content().json("""
					{"type": "about:blank", "title": "Not Found", "status": 404,
					 "detail": "Book with id 42 not found", "instance": "/api/books/42"}
					""", JsonCompareMode.STRICT));
	}

	@Test
	void aDuplicateIsbnReturns409WithTheIsbnFieldMessage() throws Exception {
		when(bookService.create(any())).thenThrow(new DuplicateIsbnException("9780132350884"));

		mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON).content(CLEAN_CODE_JSON))
			.andExpect(status().isConflict())
			.andExpect(content().json("""
					{"type": "about:blank", "title": "Conflict", "status": 409,
					 "detail": "A book with ISBN 9780132350884 already exists", "instance": "/api/books",
					 "errors": {"isbn": "A book with this ISBN already exists."}}
					""", JsonCompareMode.STRICT));
	}

	@Test
	void deleteReturns204WithNoBody() throws Exception {
		mockMvc.perform(delete("/api/books/1")).andExpect(status().isNoContent()).andExpect(content().string(""));

		verify(bookService).delete(1L);
	}

	@Test
	void deleteOfAnUnknownBookReturns404() throws Exception {
		doThrow(new BookNotFoundException(42L)).when(bookService).delete(42L);

		mockMvc.perform(delete("/api/books/42"))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.detail").value("Book with id 42 not found"));
	}

	@Test
	void anUnexpectedErrorReturns500WithoutInternals() throws Exception {
		when(bookService.findAll()).thenThrow(new IllegalStateException("select * from books failed"));

		mockMvc.perform(get("/api/books"))
			.andExpect(status().isInternalServerError())
			.andExpect(jsonPath("$.detail").value("Unexpected error"))
			.andExpect(content().string(not(containsString("select"))))
			.andExpect(content().string(not(containsString("IllegalStateException"))));
	}

	@Test
	void springMvcErrorsAreProblemDetailsToo() throws Exception {
		mockMvc.perform(patch("/api/books/1"))
			.andExpect(status().isMethodNotAllowed())
			.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.type").value("about:blank"))
			.andExpect(jsonPath("$.instance").value("/api/books/1"));
	}

	private void expectBadBody(String body) throws Exception {
		mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON).content(body))
			.andExpect(status().isBadRequest())
			.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.detail").value("Request body is invalid"));
		verifyNoInteractions(bookService);
	}

}
