package com.libranet.service;

import com.libranet.dto.BookDTO;
import com.libranet.exception.ResourceNotFoundException;
import com.libranet.model.Book;
import com.libranet.repository.BookRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class BookService {

    private final BookRepository bookRepository;

    // ── Read ───────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public Page<BookDTO> getAllBooks(Pageable pageable) {
        return bookRepository.findAll(pageable).map(this::toDTO);
    }

    @Transactional(readOnly = true)
    public Page<BookDTO> searchBooks(String keyword, Pageable pageable) {
        return bookRepository.searchBooks(keyword, pageable).map(this::toDTO);
    }

    @Transactional(readOnly = true)
    public BookDTO getBookById(Long id) {
        return toDTO(findBookOrThrow(id));
    }

    // ── Create ─────────────────────────────────────────────────────────────

    public BookDTO createBook(BookDTO dto) {
        if (dto.getIsbn() != null && !dto.getIsbn().isBlank()
                && bookRepository.existsByIsbn(dto.getIsbn())) {
            throw new IllegalArgumentException("A book with ISBN " + dto.getIsbn() + " already exists");
        }

        Book book = Book.builder()
                .title(dto.getTitle())
                .author(dto.getAuthor())
                .isbn(dto.getIsbn())
                .genre(dto.getGenre())
                .publisher(dto.getPublisher())
                .publishYear(dto.getPublishYear())
                .description(dto.getDescription())
                .totalCopies(dto.getTotalCopies())
                .availableCopies(dto.getTotalCopies())  // all copies available at first
                .build();

        Book saved = bookRepository.save(book);
        log.info("Book created: [{}] by {}", saved.getTitle(), saved.getAuthor());
        return toDTO(saved);
    }

    // ── Update ─────────────────────────────────────────────────────────────

    public BookDTO updateBook(Long id, BookDTO dto) {
        Book book = findBookOrThrow(id);

        // Adjust available copies if total changes
        int diff = dto.getTotalCopies() - book.getTotalCopies();
        int newAvailable = Math.max(0, book.getAvailableCopies() + diff);

        book.setTitle(dto.getTitle());
        book.setAuthor(dto.getAuthor());
        book.setGenre(dto.getGenre());
        book.setPublisher(dto.getPublisher());
        book.setPublishYear(dto.getPublishYear());
        book.setDescription(dto.getDescription());
        book.setTotalCopies(dto.getTotalCopies());
        book.setAvailableCopies(newAvailable);

        log.info("Book updated: id={}", id);
        return toDTO(bookRepository.save(book));
    }

    // ── Delete ─────────────────────────────────────────────────────────────

    public void deleteBook(Long id) {
        Book book = findBookOrThrow(id);
        bookRepository.delete(book);
        log.info("Book deleted: id={}", id);
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    private Book findBookOrThrow(Long id) {
        return bookRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Book", id));
    }

    public BookDTO toDTO(Book book) {
        return BookDTO.builder()
                .id(book.getId())
                .title(book.getTitle())
                .author(book.getAuthor())
                .isbn(book.getIsbn())
                .genre(book.getGenre())
                .publisher(book.getPublisher())
                .publishYear(book.getPublishYear())
                .description(book.getDescription())
                .totalCopies(book.getTotalCopies())
                .availableCopies(book.getAvailableCopies())
                .createdAt(book.getCreatedAt())
                .build();
    }
}
