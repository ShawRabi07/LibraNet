package com.libranet.repository;

import com.libranet.model.BorrowRecord;
import com.libranet.model.BorrowStatus;
import com.libranet.model.Member;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface BorrowRecordRepository extends JpaRepository<BorrowRecord, Long> {

    List<BorrowRecord> findByMember(Member member);

    List<BorrowRecord> findByStatus(BorrowStatus status);

    List<BorrowRecord> findByMemberOrderByIssueDateDesc(Member member);

    // Count currently active borrows (not returned)
    long countByStatus(BorrowStatus status);

    // Find overdue records: BORROWED status and dueDate before today
    @Query("SELECT br FROM BorrowRecord br WHERE br.status = 'BORROWED' AND br.dueDate < :today")
    List<BorrowRecord> findOverdueRecords(@Param("today") LocalDate today);

    // Check if a member already has an active borrow for this book
    @Query("SELECT br FROM BorrowRecord br WHERE br.member.id = :memberId " +
           "AND br.book.id = :bookId AND br.status = 'BORROWED'")
    Optional<BorrowRecord> findActiveBorrow(@Param("memberId") Long memberId,
                                            @Param("bookId") Long bookId);

    // Recent borrows for dashboard
    @Query("SELECT br FROM BorrowRecord br ORDER BY br.createdAt DESC")
    List<BorrowRecord> findRecentBorrows(org.springframework.data.domain.Pageable pageable);
}
