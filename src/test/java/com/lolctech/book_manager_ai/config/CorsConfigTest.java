package com.lolctech.book_manager_ai.config;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;

import com.lolctech.book_manager_ai.controller.BookController;
import com.lolctech.book_manager_ai.service.BookService;

/** Uses the origins in src/test/resources/application.properties: :4200 and :4000. */
@WebMvcTest(BookController.class)
class CorsConfigTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private BookService bookService;

	@Test
	void allowsAPreflightFromTheAngularDevServer() throws Exception {
		mockMvc.perform(preflight("http://localhost:4200", "PUT"))
			.andExpect(status().isOk())
			.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:4200"))
			.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS, containsString("DELETE")));
	}

	@Test
	void allowsARequestFromTheBuiltSsrServer() throws Exception {
		when(bookService.findAll()).thenReturn(List.of());

		mockMvc.perform(get("/api/books").header(HttpHeaders.ORIGIN, "http://localhost:4000"))
			.andExpect(status().isOk())
			.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:4000"));
	}

	@Test
	void rejectsAnOriginThatIsNotListed() throws Exception {
		mockMvc.perform(preflight("http://evil.example", "GET")).andExpect(status().isForbidden());
	}

	@Test
	void rejectsAMethodThatIsNotListed() throws Exception {
		mockMvc.perform(preflight("http://localhost:4200", "PATCH")).andExpect(status().isForbidden());
	}

	private static RequestBuilder preflight(String origin, String method) {
		return options("/api/books/1").header(HttpHeaders.ORIGIN, origin)
			.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, method);
	}

}
