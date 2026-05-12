package com.libranet.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "books")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Book {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    @NotBlank
    @Size(max = 200)
    private String title;

    @Column(nullable = false, length = 100)
    @NotBlank
    @Size(max = 100)
    private String author;

    @Column(unique = true, length = 20)
    private String isbn;

    @Column(length = 50)
    private String genre;

    @Column(length = 100)
    private String publisher;

    @Column
    private Integer publishYear;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    @Min(1)
    @Builder.Default
    private int totalCopies = 1;

    @Column(nullable = false)
    @Min(0)
    @Builder.Default
    private int availableCopies = 1;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "book", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<BorrowRecord> borrowRecords;
}
