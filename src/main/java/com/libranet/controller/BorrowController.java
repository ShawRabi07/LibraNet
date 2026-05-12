package com.libranet.controller;

import com.libranet.dto.ApiResponse;
import com.libranet.dto.BorrowDTO;
import com.libranet.service.BorrowService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/borrows")
@RequiredArgsConstructor
public class BorrowController {

    private final BorrowService borrowService;

    // GET /api/borrows — all records (staff only)
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN')")
    public ResponseEntity<ApiResponse<List<BorrowDTO>>> getAllBorrows() {
        return ResponseEntity.ok(ApiResponse.success(borrowService.getAllBorrows()));
    }

    // GET /api/borrows/my — current logged-in member's borrows
    @GetMapping("/my")
    public ResponseEntity<ApiResponse<List<BorrowDTO>>> getMyBorrows(Authentication auth) {
        return ResponseEntity.ok(
                ApiResponse.success(borrowService.getMyBorrows(auth.getName())));
    }

    // GET /api/borrows/member/{memberId} — admin/librarian view specific member
    @GetMapping("/member/{memberId}")
    @PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN')")
    public ResponseEntity<ApiResponse<List<BorrowDTO>>> getMemberBorrows(
            @PathVariable Long memberId) {
        return ResponseEntity.ok(
                ApiResponse.success(borrowService.getBorrowsByMember(memberId)));
    }

    // GET /api/borrows/overdue
    @GetMapping("/overdue")
    @PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN')")
    public ResponseEntity<ApiResponse<List<BorrowDTO>>> getOverdueBorrows() {
        return ResponseEntity.ok(ApiResponse.success(borrowService.getOverdueBorrows()));
    }

    // GET /api/borrows/recent?limit=5
    @GetMapping("/recent")
    @PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN')")
    public ResponseEntity<ApiResponse<List<BorrowDTO>>> getRecentBorrows(
            @RequestParam(defaultValue = "5") int limit) {
        return ResponseEntity.ok(
                ApiResponse.success(borrowService.getRecentBorrows(Math.min(limit, 20))));
    }

    // POST /api/borrows/issue — issue a book
    @PostMapping("/issue")
    @PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN')")
    public ResponseEntity<ApiResponse<BorrowDTO>> issueBook(@Valid @RequestBody BorrowDTO dto) {
        BorrowDTO issued = borrowService.issueBook(dto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(issued, "Book issued successfully"));
    }

    // PUT /api/borrows/return/{id} — return a book
    @PutMapping("/return/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN')")
    public ResponseEntity<ApiResponse<BorrowDTO>> returnBook(@PathVariable Long id) {
        BorrowDTO returned = borrowService.returnBook(id);
        return ResponseEntity.ok(ApiResponse.success(returned, "Book returned successfully"));
    }
}
