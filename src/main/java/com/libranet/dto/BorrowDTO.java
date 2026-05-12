package com.libranet.dto;

import com.libranet.model.BorrowStatus;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BorrowDTO {

    private Long id;

    @NotNull(message = "Book ID is required")
    private Long bookId;

    private String bookTitle;
    private String bookAuthor;

    @NotNull(message = "Member ID is required")
    private Long memberId;

    private String memberName;
    private String memberUsername;

    private LocalDate issueDate;
    private LocalDate dueDate;
    private LocalDate returnDate;

    private BorrowStatus status;

    private LocalDateTime createdAt;

    // For issue request — number of days to borrow
    private Integer borrowDays;
}
