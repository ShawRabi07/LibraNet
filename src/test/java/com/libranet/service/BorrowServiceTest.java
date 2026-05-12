package com.libranet.service;

import com.libranet.dto.BorrowDTO;
import com.libranet.dto.DashboardStatsDTO;
import com.libranet.exception.BookNotAvailableException;
import com.libranet.exception.ResourceNotFoundException;
import com.libranet.model.*;
import com.libranet.repository.BookRepository;
import com.libranet.repository.BorrowRecordRepository;
import com.libranet.repository.MemberRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("BorrowService Unit Tests")
class BorrowServiceTest {

    @Mock private BorrowRecordRepository borrowRecordRepository;
    @Mock private BookRepository bookRepository;
    @Mock private MemberRepository memberRepository;

    @InjectMocks
    private BorrowService borrowService;

    private Book sampleBook;
    private Member sampleMember;
    private BorrowRecord sampleRecord;

    @BeforeEach
    void setUp() {
        sampleBook = Book.builder()
                .id(1L).title("Clean Code").author("Robert C. Martin")
                .totalCopies(5).availableCopies(3).build();

        sampleMember = Member.builder()
                .id(1L).username("alice").fullName("Alice Sharma")
                .email("alice@example.com").role(Role.MEMBER).active(true).build();

        sampleRecord = BorrowRecord.builder()
                .id(1L).book(sampleBook).member(sampleMember)
                .issueDate(LocalDate.now()).dueDate(LocalDate.now().plusDays(14))
                .status(BorrowStatus.BORROWED).build();
    }

    @Nested
    @DisplayName("Issue book")
    class IssueTests {

        @Test
        @DisplayName("issueBook succeeds with valid data")
        void issueBook_validRequest_succeeds() {
            BorrowDTO dto = BorrowDTO.builder().bookId(1L).memberId(1L).borrowDays(14).build();

            when(bookRepository.findById(1L)).thenReturn(Optional.of(sampleBook));
            when(memberRepository.findById(1L)).thenReturn(Optional.of(sampleMember));
            when(borrowRecordRepository.findActiveBorrow(1L, 1L)).thenReturn(Optional.empty());
            when(borrowRecordRepository.save(any(BorrowRecord.class))).thenReturn(sampleRecord);

            BorrowDTO result = borrowService.issueBook(dto);

            assertThat(result.getBookTitle()).isEqualTo("Clean Code");
            assertThat(sampleBook.getAvailableCopies()).isEqualTo(2); // decremented
            verify(bookRepository).save(sampleBook);
        }

        @Test
        @DisplayName("issueBook throws when book not found")
        void issueBook_bookNotFound_throws() {
            BorrowDTO dto = BorrowDTO.builder().bookId(99L).memberId(1L).build();
            when(bookRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> borrowService.issueBook(dto))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("issueBook throws when no copies available")
        void issueBook_noCopies_throws() {
            sampleBook.setAvailableCopies(0);
            BorrowDTO dto = BorrowDTO.builder().bookId(1L).memberId(1L).build();

            when(bookRepository.findById(1L)).thenReturn(Optional.of(sampleBook));
            when(memberRepository.findById(1L)).thenReturn(Optional.of(sampleMember));
            when(borrowRecordRepository.findActiveBorrow(1L, 1L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> borrowService.issueBook(dto))
                    .isInstanceOf(BookNotAvailableException.class);
        }

        @Test
        @DisplayName("issueBook throws when member is inactive")
        void issueBook_inactiveMember_throws() {
            sampleMember.setActive(false);
            BorrowDTO dto = BorrowDTO.builder().bookId(1L).memberId(1L).build();

            when(bookRepository.findById(1L)).thenReturn(Optional.of(sampleBook));
            when(memberRepository.findById(1L)).thenReturn(Optional.of(sampleMember));

            assertThatThrownBy(() -> borrowService.issueBook(dto))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("inactive");
        }

        @Test
        @DisplayName("issueBook throws when duplicate active borrow exists")
        void issueBook_duplicateBorrow_throws() {
            BorrowDTO dto = BorrowDTO.builder().bookId(1L).memberId(1L).build();

            when(bookRepository.findById(1L)).thenReturn(Optional.of(sampleBook));
            when(memberRepository.findById(1L)).thenReturn(Optional.of(sampleMember));
            when(borrowRecordRepository.findActiveBorrow(1L, 1L))
                    .thenReturn(Optional.of(sampleRecord));

            assertThatThrownBy(() -> borrowService.issueBook(dto))
                    .isInstanceOf(BookNotAvailableException.class);
        }
    }

    @Nested
    @DisplayName("Return book")
    class ReturnTests {

        @Test
        @DisplayName("returnBook succeeds for active borrow")
        void returnBook_activeBorrow_succeeds() {
            when(borrowRecordRepository.findById(1L)).thenReturn(Optional.of(sampleRecord));
            when(borrowRecordRepository.save(any(BorrowRecord.class))).thenReturn(sampleRecord);

            BorrowDTO result = borrowService.returnBook(1L);

            assertThat(sampleRecord.getStatus()).isEqualTo(BorrowStatus.RETURNED);
            assertThat(sampleRecord.getReturnDate()).isEqualTo(LocalDate.now());
            assertThat(sampleBook.getAvailableCopies()).isEqualTo(4); // incremented
        }

        @Test
        @DisplayName("returnBook throws when already returned")
        void returnBook_alreadyReturned_throws() {
            sampleRecord.setStatus(BorrowStatus.RETURNED);
            when(borrowRecordRepository.findById(1L)).thenReturn(Optional.of(sampleRecord));

            assertThatThrownBy(() -> borrowService.returnBook(1L))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("already been returned");
        }
    }

    @Nested
    @DisplayName("Dashboard stats")
    class StatsTests {

        @Test
        @DisplayName("getStats returns correct aggregates")
        void getStats_returnsCorrectDTO() {
            when(borrowRecordRepository.findOverdueRecords(any(LocalDate.class)))
                    .thenReturn(List.of());
            when(bookRepository.count()).thenReturn(8L);
            when(bookRepository.countByAvailableCopiesGreaterThan(0)).thenReturn(6L);
            when(memberRepository.count()).thenReturn(4L);
            when(memberRepository.countByActive(true)).thenReturn(4L);
            when(borrowRecordRepository.count()).thenReturn(3L);
            when(borrowRecordRepository.countByStatus(BorrowStatus.BORROWED)).thenReturn(2L);
            when(borrowRecordRepository.countByStatus(BorrowStatus.OVERDUE)).thenReturn(0L);
            when(borrowRecordRepository.findByStatus(BorrowStatus.RETURNED)).thenReturn(List.of());

            DashboardStatsDTO stats = borrowService.getStats();

            assertThat(stats.getTotalBooks()).isEqualTo(8L);
            assertThat(stats.getAvailableBooks()).isEqualTo(6L);
            assertThat(stats.getTotalMembers()).isEqualTo(4L);
            assertThat(stats.getActiveBorrows()).isEqualTo(2L);
        }
    }
}
