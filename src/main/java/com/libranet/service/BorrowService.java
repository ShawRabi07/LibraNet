package com.libranet.service;

import com.libranet.dto.BorrowDTO;
import com.libranet.dto.DashboardStatsDTO;
import com.libranet.exception.BookNotAvailableException;
import com.libranet.exception.ResourceNotFoundException;
import com.libranet.model.*;
import com.libranet.repository.BookRepository;
import com.libranet.repository.BorrowRecordRepository;
import com.libranet.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class BorrowService {

    private final BorrowRecordRepository borrowRecordRepository;
    private final BookRepository bookRepository;
    private final MemberRepository memberRepository;

    private static final int DEFAULT_BORROW_DAYS = 14;
    private static final int MAX_BORROW_DAYS = 30;

    // ── Issue a Book ───────────────────────────────────────────────────────

    public BorrowDTO issueBook(BorrowDTO dto) {
        Book book = bookRepository.findById(dto.getBookId())
                .orElseThrow(() -> new ResourceNotFoundException("Book", dto.getBookId()));

        Member member = memberRepository.findById(dto.getMemberId())
                .orElseThrow(() -> new ResourceNotFoundException("Member", dto.getMemberId()));

        if (!member.isActive()) {
            throw new IllegalArgumentException("Member account is inactive");
        }

        // Check if member already has this book borrowed
        borrowRecordRepository.findActiveBorrow(member.getId(), book.getId())
                .ifPresent(br -> { throw new BookNotAvailableException(
                        "Member already has an active borrow for this book", true); });

        if (book.getAvailableCopies() <= 0) {
            throw new BookNotAvailableException(book.getTitle());
        }

        int days = (dto.getBorrowDays() != null && dto.getBorrowDays() > 0
                && dto.getBorrowDays() <= MAX_BORROW_DAYS)
                ? dto.getBorrowDays() : DEFAULT_BORROW_DAYS;

        // Decrement available copies
        book.setAvailableCopies(book.getAvailableCopies() - 1);
        bookRepository.save(book);

        BorrowRecord record = BorrowRecord.builder()
                .book(book)
                .member(member)
                .issueDate(LocalDate.now())
                .dueDate(LocalDate.now().plusDays(days))
                .status(BorrowStatus.BORROWED)
                .build();

        BorrowRecord saved = borrowRecordRepository.save(record);
        log.info("Book issued: '{}' to member '{}' (due: {})",
                book.getTitle(), member.getUsername(), saved.getDueDate());
        return toDTO(saved);
    }

    // ── Return a Book ──────────────────────────────────────────────────────

    public BorrowDTO returnBook(Long borrowId) {
        BorrowRecord record = borrowRecordRepository.findById(borrowId)
                .orElseThrow(() -> new ResourceNotFoundException("Borrow record", borrowId));

        if (record.getStatus() == BorrowStatus.RETURNED) {
            throw new IllegalArgumentException("This book has already been returned");
        }

        record.setReturnDate(LocalDate.now());
        record.setStatus(BorrowStatus.RETURNED);

        // Increment available copies
        Book book = record.getBook();
        book.setAvailableCopies(book.getAvailableCopies() + 1);
        bookRepository.save(book);

        BorrowRecord saved = borrowRecordRepository.save(record);
        log.info("Book returned: '{}' by '{}'",
                book.getTitle(), record.getMember().getUsername());
        return toDTO(saved);
    }

    // ── Read ───────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<BorrowDTO> getAllBorrows() {
        return borrowRecordRepository.findAll().stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<BorrowDTO> getBorrowsByMember(Long memberId) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("Member", memberId));
        return borrowRecordRepository.findByMemberOrderByIssueDateDesc(member).stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<BorrowDTO> getMyBorrows(String username) {
        Member member = memberRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Member not found: " + username));
        return borrowRecordRepository.findByMemberOrderByIssueDateDesc(member).stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<BorrowDTO> getOverdueBorrows() {
        return borrowRecordRepository.findOverdueRecords(LocalDate.now()).stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    // ── Dashboard Stats ────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public DashboardStatsDTO getStats() {
        // Update overdue statuses in DB before returning stats
        List<BorrowRecord> overdue = borrowRecordRepository.findOverdueRecords(LocalDate.now());
        overdue.forEach(br -> {
            if (br.getStatus() == BorrowStatus.BORROWED) {
                br.setStatus(BorrowStatus.OVERDUE);
                borrowRecordRepository.save(br);
            }
        });

        return DashboardStatsDTO.builder()
                .totalBooks(bookRepository.count())
                .availableBooks(bookRepository.countByAvailableCopiesGreaterThan(0))
                .totalMembers(memberRepository.count())
                .activeMembers(memberRepository.countByActive(true))
                .totalBorrows(borrowRecordRepository.count())
                .activeBorrows(borrowRecordRepository.countByStatus(BorrowStatus.BORROWED))
                .overdueBooks(borrowRecordRepository.countByStatus(BorrowStatus.OVERDUE))
                .returnedToday(borrowRecordRepository.findByStatus(BorrowStatus.RETURNED).stream()
                        .filter(br -> LocalDate.now().equals(br.getReturnDate()))
                        .count())
                .build();
    }

    // ── Recent borrows ─────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<BorrowDTO> getRecentBorrows(int limit) {
        return borrowRecordRepository.findRecentBorrows(PageRequest.of(0, limit)).stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    // ── Mapper ─────────────────────────────────────────────────────────────

    public BorrowDTO toDTO(BorrowRecord record) {
        return BorrowDTO.builder()
                .id(record.getId())
                .bookId(record.getBook().getId())
                .bookTitle(record.getBook().getTitle())
                .bookAuthor(record.getBook().getAuthor())
                .memberId(record.getMember().getId())
                .memberName(record.getMember().getFullName())
                .memberUsername(record.getMember().getUsername())
                .issueDate(record.getIssueDate())
                .dueDate(record.getDueDate())
                .returnDate(record.getReturnDate())
                .status(record.getStatus())
                .createdAt(record.getCreatedAt())
                .build();
    }
}
