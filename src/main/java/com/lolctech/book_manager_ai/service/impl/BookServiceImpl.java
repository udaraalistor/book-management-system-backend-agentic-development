package com.lolctech.book_manager_ai.service.impl;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.lolctech.book_manager_ai.dto.BookRequest;
import com.lolctech.book_manager_ai.dto.BookResponse;
import com.lolctech.book_manager_ai.entity.Book;
import com.lolctech.book_manager_ai.exception.BookNotFoundException;
import com.lolctech.book_manager_ai.exception.DuplicateIsbnException;
import com.lolctech.book_manager_ai.mapper.BookMapper;
import com.lolctech.book_manager_ai.repository.BookRepository;
import com.lolctech.book_manager_ai.service.BookService;

@Service
@Transactional(readOnly = true)
public class BookServiceImpl implements BookService {

	private final BookRepository bookRepository;

	private final BookMapper bookMapper;

	public BookServiceImpl(BookRepository bookRepository, BookMapper bookMapper) {
		this.bookRepository = bookRepository;
		this.bookMapper = bookMapper;
	}

	@Override
	public List<BookResponse> findAll() {
		return bookRepository.findAll(Sort.by("id")).stream().map(bookMapper::toResponse).toList();
	}

	@Override
	@Transactional
	public BookResponse create(BookRequest request) {
		if (bookRepository.existsByIsbn(request.isbn())) {
			throw new DuplicateIsbnException(request.isbn());
		}
		Book saved = bookRepository.save(bookMapper.toEntity(request));
		return bookMapper.toResponse(saved);
	}

	@Override
	@Transactional
	public BookResponse update(Long id, BookRequest request) {
		Book book = bookRepository.findById(id).orElseThrow(() -> new BookNotFoundException(id));
		// The book's own ISBN doesn't count as a duplicate.
		if (bookRepository.existsByIsbnAndIdNot(request.isbn(), id)) {
			throw new DuplicateIsbnException(request.isbn());
		}
		bookMapper.updateEntity(book, request);
		return bookMapper.toResponse(bookRepository.save(book));
	}

	@Override
	@Transactional
	public void delete(Long id) {
		// Spring Data's deleteById ignores missing ids, so check first to report a 404.
		if (!bookRepository.existsById(id)) {
			throw new BookNotFoundException(id);
		}
		bookRepository.deleteById(id);
	}

}
