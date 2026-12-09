package com.lolctech.book_manager_ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;
import com.lolctech.book_manager_ai.repository.BookRepository;

/** The whole stack, controller to database, on in-memory H2. */
@SpringBootTest
@AutoConfigureMockMvc
class BookApiIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private BookRepository bookRepository;

	@BeforeEach
	void emptyTheTable() {
		bookRepository.deleteAll();
	}

	@Test
	void createListUpdateAndDeleteABook() throws Exception {
		long id = create("""
				{"title": " Clean Code ", "author": "Robert C. Martin", "isbn": "978-0-13-235088-4", "price": 39.9}
				""");

		mockMvc.perform(get("/api/books"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(1))
			.andExpect(jsonPath("$[0].title").value("Clean Code"))
			.andExpect(jsonPath("$[0].description").isEmpty())
			.andExpect(jsonPath("$[0].isbn").value("9780132350884"))
			.andExpect(jsonPath("$[0].price").value(39.9));

		mockMvc.perform(put("/api/books/" + id).contentType(MediaType.APPLICATION_JSON).content("""
				{"title": "Clean Code", "description": "Agile craftsmanship.", "author": "Robert C. Martin",
				 "isbn": "9780132350884", "price": 42}
				"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(id))
			.andExpect(jsonPath("$.description").value("Agile craftsmanship."))
			.andExpect(jsonPath("$.price").value(42.0));

		mockMvc.perform(delete("/api/books/" + id)).andExpect(status().isNoContent());
		mockMvc.perform(delete("/api/books/" + id)).andExpect(status().isNotFound());
		assertThat(bookRepository.count()).isZero();
	}

	@Test
	void anIsbnCanBelongToOnlyOneBook() throws Exception {
		create("""
				{"title": "Clean Code", "author": "Robert C. Martin", "isbn": "9780132350884", "price": 39.99}
				""");
		long duneId = create("""
				{"title": "Dune", "author": "Frank Herbert", "isbn": "9780441172719", "price": 12.5}
				""");
		String duneWithCleanCodesIsbn = """
				{"title": "Dune", "author": "Frank Herbert", "isbn": "978-0-13-235088-4", "price": 12.5}
				""";

		mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON).content(duneWithCleanCodesIsbn))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.errors.isbn").value("A book with this ISBN already exists."));
		mockMvc.perform(put("/api/books/" + duneId).contentType(MediaType.APPLICATION_JSON)
			.content(duneWithCleanCodesIsbn))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.detail").value("A book with ISBN 9780132350884 already exists"));
		assertThat(bookRepository.findById(duneId)).get().extracting("isbn").isEqualTo("9780441172719");
	}

	@Test
	void updatingAMissingBookReturns404() throws Exception {
		mockMvc.perform(put("/api/books/999").contentType(MediaType.APPLICATION_JSON).content("""
				{"title": "Dune", "author": "Frank Herbert", "isbn": "9780441172719", "price": 12.5}
				"""))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.detail").value("Book with id 999 not found"));
	}

	private long create(String body) throws Exception {
		String response = mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON).content(body))
			.andExpect(status().isCreated())
			.andExpect(header().exists("Location"))
			.andReturn()
			.getResponse()
			.getContentAsString();
		return ((Number) JsonPath.read(response, "$.id")).longValue();
	}

}
