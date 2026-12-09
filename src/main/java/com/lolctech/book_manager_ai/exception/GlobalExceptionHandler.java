package com.lolctech.book_manager_ai.exception;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * The one place that turns exceptions into HTTP responses: RFC 9457 Problem Details with the
 * {@code detail} texts in spec §5.1. Spring MVC's own exceptions are handled by the parent class;
 * the overrides below only change their text.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	private static final URI BLANK_TYPE = URI.create("about:blank");

	private static final String DUPLICATE_ISBN_MESSAGE = "A book with this ISBN already exists.";

	/**
	 * Constraints in the order their rules appear in spec §4.3. When a field breaks several rules
	 * (a price of -1.234), the response reports the first one.
	 */
	private static final List<String> RULE_ORDER = List.of("NotBlank", "NotNull", "DecimalMin", "Size", "Pattern",
			"ISBN", "Digits");

	@ExceptionHandler(BookNotFoundException.class)
	ProblemDetail handleBookNotFound(BookNotFoundException ex, WebRequest request) {
		return problem(HttpStatus.NOT_FOUND, ex.getMessage(), request);
	}

	@ExceptionHandler(DuplicateIsbnException.class)
	ProblemDetail handleDuplicateIsbn(DuplicateIsbnException ex, WebRequest request) {
		ProblemDetail problem = problem(HttpStatus.CONFLICT, ex.getMessage(), request);
		problem.setProperty("errors", Map.of("isbn", DUPLICATE_ISBN_MESSAGE));
		return problem;
	}

	/** Anything not handled elsewhere. The client gets no stack trace, SQL or class name. */
	@ExceptionHandler(Exception.class)
	ProblemDetail handleUnexpected(Exception ex, WebRequest request) {
		log.error("Unexpected error", ex);
		return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected error", request);
	}

	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, "Validation failed");
		problem.setProperty("errors", fieldMessages(ex.getBindingResult()));
		return handleExceptionInternal(ex, problem, headers, status, request);
	}

	@Override
	protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, "Request body is invalid");
		return handleExceptionInternal(ex, problem, headers, status, request);
	}

	@Override
	protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException ex, HttpHeaders headers,
			HttpStatusCode status, WebRequest request) {
		if (ex instanceof MethodArgumentTypeMismatchException mismatch && "id".equals(mismatch.getName())) {
			ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, "Book id must be a number");
			return handleExceptionInternal(ex, problem, headers, status, request);
		}
		return super.handleTypeMismatch(ex, headers, status, request);
	}

	/** Every response the parent class builds passes through here. */
	@Override
	protected ResponseEntity<Object> createResponseEntity(Object body, HttpHeaders headers, HttpStatusCode statusCode,
			WebRequest request) {
		if (body instanceof ProblemDetail problem) {
			complete(problem, request);
		}
		return super.createResponseEntity(body, headers, statusCode, request);
	}

	private static ProblemDetail problem(HttpStatusCode status, String detail, WebRequest request) {
		return complete(ProblemDetail.forStatusAndDetail(status, detail), request);
	}

	/**
	 * Spring Framework 7 leaves {@code type} and {@code instance} empty; spec §5.1 shows both, as
	 * {@code about:blank} and the request path.
	 */
	private static ProblemDetail complete(ProblemDetail problem, WebRequest request) {
		if (problem.getType() == null) {
			problem.setType(BLANK_TYPE);
		}
		if (problem.getInstance() == null && request instanceof ServletWebRequest servletRequest) {
			try {
				problem.setInstance(new URI(servletRequest.getRequest().getRequestURI()));
			}
			catch (URISyntaxException ex) {
				// Leave instance out rather than fail while reporting another error.
			}
		}
		return problem;
	}

	/** One message per field, keyed by field name. */
	private static Map<String, String> fieldMessages(BindingResult result) {
		Map<String, String> messages = new TreeMap<>();
		result.getFieldErrors()
			.stream()
			.sorted(Comparator.comparingInt(GlobalExceptionHandler::ruleRank))
			.forEach(error -> messages.putIfAbsent(error.getField(), error.getDefaultMessage()));
		return messages;
	}

	private static int ruleRank(FieldError error) {
		int rank = RULE_ORDER.indexOf(error.getCode());
		return rank < 0 ? RULE_ORDER.size() : rank;
	}

}
