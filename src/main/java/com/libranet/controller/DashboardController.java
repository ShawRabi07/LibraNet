package com.libranet.controller;

import com.libranet.dto.ApiResponse;
import com.libranet.dto.BorrowDTO;
import com.libranet.dto.DashboardStatsDTO;
import com.libranet.service.BorrowService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN')")
public class DashboardController {

    private final BorrowService borrowService;

    // GET /api/dashboard/stats
    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<DashboardStatsDTO>> getStats() {
        return ResponseEntity.ok(ApiResponse.success(borrowService.getStats()));
    }

    // GET /api/dashboard/recent?limit=10
    @GetMapping("/recent")
    public ResponseEntity<ApiResponse<List<BorrowDTO>>> getRecentActivity(
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(
                ApiResponse.success(borrowService.getRecentBorrows(limit)));
    }
}
