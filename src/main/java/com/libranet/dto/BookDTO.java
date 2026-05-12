package com.libranet.dto;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookDTO {

    private Long id;

    @NotBlank(message = "Title is required")
    @Size(max = 200)
    private String title;

    @NotBlank(message = "Author is required")
    @Size(max = 100)
    private String author;

    @Size(max = 20)
    private String isbn;

    @Size(max = 50)
    private String genre;

    @Size(max = 100)
    private String publisher;

    private Integer publishYear;

    private String description;

    @NotNull(message = "Total copies is required")
    @Min(value = 1, message = "At least 1 copy required")
    private Integer totalCopies;

    private Integer availableCopies;

    private LocalDateTime createdAt;
}
