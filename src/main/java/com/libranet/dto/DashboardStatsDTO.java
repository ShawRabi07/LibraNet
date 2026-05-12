package com.libranet.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardStatsDTO {

    private long totalBooks;
    private long availableBooks;
    private long totalMembers;
    private long activeMembers;
    private long totalBorrows;
    private long activeBorrows;
    private long overdueBooks;
    private long returnedToday;
}
