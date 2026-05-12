package com.libranet.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.libranet.dto.BookDTO;
import com.libranet.model.Book;
import com.libranet.model.Member;
import com.libranet.model.Role;
import com.libranet.repository.BookRepository;
import com.libranet.repository.MemberRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("Book API Integration Tests")
class BookControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private BookRepository bookRepository;
    @Autowired private MemberRepository memberRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        bookRepository.deleteAll();
        memberRepository.deleteAll();

        // Seed a test admin so security context has a backing user
        memberRepository.save(Member.builder()
                .username("testadmin")
                .password(passwordEncoder.encode("pass"))
                .email("testadmin@test.com")
                .fullName("Test Admin")
                .role(Role.ADMIN)
                .active(true)
                .build());

        bookRepository.save(Book.builder()
                .title("Test Book").author("Test Author").isbn("111-1111111111")
                .genre("Testing").totalCopies(3).availableCopies(3).build());
    }

    @Test
    @DisplayName("GET /api/books — unauthenticated → 401")
    void getBooks_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/books"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "MEMBER")
    @DisplayName("GET /api/books — authenticated member → 200")
    void getBooks_authenticated_returnsList() throws Exception {
        mockMvc.perform(get("/api/books"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content", hasSize(1)))
                .andExpect(jsonPath("$.data.content[0].title").value("Test Book"));
    }

    @Test
    @WithMockUser(roles = "MEMBER")
    @DisplayName("GET /api/books with keyword search → filtered results")
    void getBooks_withKeyword_returnsFiltered() throws Exception {
        mockMvc.perform(get("/api/books").param("keyword", "nonexistent"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content", hasSize(0)));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("POST /api/books — admin creates book → 201")
    void createBook_asAdmin_returns201() throws Exception {
        BookDTO dto = BookDTO.builder()
                .title("New Book").author("New Author")
                .isbn("999-9999999999").totalCopies(2).build();

        mockMvc.perform(post("/api/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.title").value("New Book"));
    }

    @Test
    @WithMockUser(roles = "MEMBER")
    @DisplayName("POST /api/books — member → 403")
    void createBook_asMember_returns403() throws Exception {
        BookDTO dto = BookDTO.builder()
                .title("Sneaky Book").author("Hacker").totalCopies(1).build();

        mockMvc.perform(post("/api/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("POST /api/books — validation error → 400")
    void createBook_invalidData_returns400() throws Exception {
        BookDTO dto = BookDTO.builder()
                .title("").author("").totalCopies(0).build();

        mockMvc.perform(post("/api/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("DELETE /api/books/{id} — admin deletes book → 200")
    void deleteBook_asAdmin_returns200() throws Exception {
        Book book = bookRepository.findAll().get(0);

        mockMvc.perform(delete("/api/books/" + book.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Book deleted successfully"));
    }

    @Test
    @WithMockUser(roles = "LIBRARIAN")
    @DisplayName("DELETE /api/books/{id} — librarian → 403")
    void deleteBook_asLibrarian_returns403() throws Exception {
        Book book = bookRepository.findAll().get(0);

        mockMvc.perform(delete("/api/books/" + book.getId()))
                .andExpect(status().isForbidden());
    }
}
