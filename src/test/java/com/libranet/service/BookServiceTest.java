package com.libranet.service;

import com.libranet.dto.BookDTO;
import com.libranet.exception.ResourceNotFoundException;
import com.libranet.model.Book;
import com.libranet.repository.BookRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("BookService Unit Tests")
class BookServiceTest {

    @Mock
    private BookRepository bookRepository;

    @InjectMocks
    private BookService bookService;

    private Book sampleBook;
    private BookDTO sampleDTO;

    @BeforeEach
    void setUp() {
        sampleBook = Book.builder()
                .id(1L)
                .title("Clean Code")
                .author("Robert C. Martin")
                .isbn("978-0132350884")
                .genre("Software Engineering")
                .publisher("Prentice Hall")
                .publishYear(2008)
                .totalCopies(5)
                .availableCopies(5)
                .build();

        sampleDTO = BookDTO.builder()
                .title("Clean Code")
                .author("Robert C. Martin")
                .isbn("978-0132350884")
                .genre("Software Engineering")
                .publisher("Prentice Hall")
                .publishYear(2008)
                .totalCopies(5)
                .build();
    }

    @Nested
    @DisplayName("Read operations")
    class ReadTests {

        @Test
        @DisplayName("getAllBooks returns paginated results")
        void getAllBooks_returnsPaginatedDTOs() {
            Pageable pageable = PageRequest.of(0, 10);
            Page<Book> bookPage = new PageImpl<>(List.of(sampleBook));
            when(bookRepository.findAll(pageable)).thenReturn(bookPage);

            Page<BookDTO> result = bookService.getAllBooks(pageable);

            assertThat(result.getContent()).hasSize(1);
            assertThat(result.getContent().get(0).getTitle()).isEqualTo("Clean Code");
            verify(bookRepository).findAll(pageable);
        }

        @Test
        @DisplayName("searchBooks with keyword returns matching results")
        void searchBooks_returnsMatchingBooks() {
            Pageable pageable = PageRequest.of(0, 10);
            Page<Book> bookPage = new PageImpl<>(List.of(sampleBook));
            when(bookRepository.searchBooks("clean", pageable)).thenReturn(bookPage);

            Page<BookDTO> result = bookService.searchBooks("clean", pageable);

            assertThat(result.getContent()).hasSize(1);
            verify(bookRepository).searchBooks("clean", pageable);
        }

        @Test
        @DisplayName("getBookById returns DTO when book exists")
        void getBookById_existingId_returnsDTO() {
            when(bookRepository.findById(1L)).thenReturn(Optional.of(sampleBook));

            BookDTO result = bookService.getBookById(1L);

            assertThat(result.getTitle()).isEqualTo("Clean Code");
            assertThat(result.getId()).isEqualTo(1L);
        }

        @Test
        @DisplayName("getBookById throws when book not found")
        void getBookById_nonExistingId_throwsException() {
            when(bookRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> bookService.getBookById(99L))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("Create operations")
    class CreateTests {

        @Test
        @DisplayName("createBook saves and returns DTO")
        void createBook_validDTO_returnsCreatedDTO() {
            when(bookRepository.existsByIsbn(anyString())).thenReturn(false);
            when(bookRepository.save(any(Book.class))).thenReturn(sampleBook);

            BookDTO result = bookService.createBook(sampleDTO);

            assertThat(result.getTitle()).isEqualTo("Clean Code");
            verify(bookRepository).save(any(Book.class));
        }

        @Test
        @DisplayName("createBook throws on duplicate ISBN")
        void createBook_duplicateIsbn_throwsException() {
            when(bookRepository.existsByIsbn("978-0132350884")).thenReturn(true);

            assertThatThrownBy(() -> bookService.createBook(sampleDTO))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("978-0132350884");
        }
    }

    @Nested
    @DisplayName("Update operations")
    class UpdateTests {

        @Test
        @DisplayName("updateBook modifies and returns updated DTO")
        void updateBook_existingId_returnsUpdatedDTO() {
            BookDTO updateDTO = BookDTO.builder()
                    .title("Clean Code 2nd Ed")
                    .author("Robert C. Martin")
                    .totalCopies(8)
                    .build();

            when(bookRepository.findById(1L)).thenReturn(Optional.of(sampleBook));
            when(bookRepository.save(any(Book.class))).thenReturn(sampleBook);

            BookDTO result = bookService.updateBook(1L, updateDTO);

            assertThat(result).isNotNull();
            verify(bookRepository).save(any(Book.class));
        }
    }

    @Nested
    @DisplayName("Delete operations")
    class DeleteTests {

        @Test
        @DisplayName("deleteBook removes existing book")
        void deleteBook_existingId_deletesSuccessfully() {
            when(bookRepository.findById(1L)).thenReturn(Optional.of(sampleBook));

            bookService.deleteBook(1L);

            verify(bookRepository).delete(sampleBook);
        }

        @Test
        @DisplayName("deleteBook throws when book not found")
        void deleteBook_nonExistingId_throwsException() {
            when(bookRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> bookService.deleteBook(99L))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }
}
