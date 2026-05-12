package com.libranet.service;

import com.libranet.model.Book;
import com.libranet.model.Member;
import com.libranet.model.Role;
import com.libranet.repository.BookRepository;
import com.libranet.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final MemberRepository memberRepository;
    private final BookRepository bookRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        seedMembers();
        seedBooks();
    }

    private void seedMembers() {
        if (memberRepository.count() > 0) {
            log.info("Members already seeded — skipping.");
            return;
        }

        memberRepository.save(Member.builder()
                .username("admin")
                .password(passwordEncoder.encode("admin123"))
                .email("admin@libranet.com")
                .fullName("System Administrator")
                .phone("9000000001")
                .role(Role.ADMIN)
                .active(true)
                .build());

        memberRepository.save(Member.builder()
                .username("librarian")
                .password(passwordEncoder.encode("lib123"))
                .email("librarian@libranet.com")
                .fullName("Jane Smith")
                .phone("9000000002")
                .role(Role.LIBRARIAN)
                .active(true)
                .build());

        memberRepository.save(Member.builder()
                .username("alice")
                .password(passwordEncoder.encode("member123"))
                .email("alice@example.com")
                .fullName("Alice Sharma")
                .phone("9000000003")
                .role(Role.MEMBER)
                .active(true)
                .build());

        memberRepository.save(Member.builder()
                .username("bob")
                .password(passwordEncoder.encode("member123"))
                .email("bob@example.com")
                .fullName("Bob Mehta")
                .phone("9000000004")
                .role(Role.MEMBER)
                .active(true)
                .build());

        log.info("✅ Seeded 4 users (admin, librarian, alice, bob)");
    }

    private void seedBooks() {
        if (bookRepository.count() > 0) {
            log.info("Books already seeded — skipping.");
            return;
        }

        bookRepository.save(Book.builder().title("Clean Code").author("Robert C. Martin")
                .isbn("978-0132350884").genre("Software Engineering").publisher("Prentice Hall")
                .publishYear(2008).totalCopies(5).availableCopies(5)
                .description("A handbook of agile software craftsmanship.").build());

        bookRepository.save(Book.builder().title("The Pragmatic Programmer").author("Andrew Hunt")
                .isbn("978-0135957059").genre("Software Engineering").publisher("Addison-Wesley")
                .publishYear(2019).totalCopies(3).availableCopies(3)
                .description("Your journey to mastery in programming.").build());

        bookRepository.save(Book.builder().title("Design Patterns").author("Gang of Four")
                .isbn("978-0201633610").genre("Software Engineering").publisher("Addison-Wesley")
                .publishYear(1994).totalCopies(4).availableCopies(4)
                .description("Elements of reusable object-oriented software.").build());

        bookRepository.save(Book.builder().title("Spring in Action").author("Craig Walls")
                .isbn("978-1617294945").genre("Java / Spring").publisher("Manning")
                .publishYear(2022).totalCopies(6).availableCopies(6)
                .description("Comprehensive guide to the Spring framework.").build());

        bookRepository.save(Book.builder().title("Effective Java").author("Joshua Bloch")
                .isbn("978-0134685991").genre("Java").publisher("Addison-Wesley")
                .publishYear(2018).totalCopies(4).availableCopies(4)
                .description("Best practices for the Java platform.").build());

        bookRepository.save(Book.builder().title("The Mythical Man-Month").author("Frederick P. Brooks Jr.")
                .isbn("978-0201835953").genre("Project Management").publisher("Addison-Wesley")
                .publishYear(1995).totalCopies(2).availableCopies(2)
                .description("Essays on software engineering and project management.").build());

        bookRepository.save(Book.builder().title("Introduction to Algorithms").author("CLRS")
                .isbn("978-0262046305").genre("Computer Science").publisher("MIT Press")
                .publishYear(2022).totalCopies(5).availableCopies(5)
                .description("The definitive reference for algorithms.").build());

        bookRepository.save(Book.builder().title("Database System Concepts").author("Silberschatz")
                .isbn("978-0078022159").genre("Databases").publisher("McGraw-Hill")
                .publishYear(2019).totalCopies(3).availableCopies(3)
                .description("A comprehensive textbook on database systems.").build());

        log.info("✅ Seeded 8 books");
    }
}
