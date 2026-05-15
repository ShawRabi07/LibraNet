# 📚 LibraNet — Library Management System

A backend-focused full-stack web application built with **Spring Boot 3**, **Spring MVC**, **Spring Security 6**, **Spring Data JPA**, **PostgreSQL**, and a **Vanilla HTML/CSS/JS** frontend.

---

## 🏗️ Tech Stack

| Layer        | Technology                           |
|-------------|---------------------------------------|
| Framework   | Spring Boot 3.2.5                     |
| Web Layer   | Spring MVC (REST Controllers)         |
| Security    | Spring Security 6 (Form Login + Session) |
| Persistence | Spring Data JPA + Hibernate           |
| Database    | PostgreSQL 15+                        |
| Validation  | Jakarta Bean Validation               |
| Frontend    | Vanilla HTML5, CSS3, JavaScript ES6+  |
| Build       | Maven                                 |

---

## 🚀 Getting Started

### Prerequisites

- Java 17+
- Maven 3.8+
- PostgreSQL 14+ running locally

### 1. Create the Database

```sql
CREATE DATABASE libranet;
```

### 2. Configure Credentials

Edit `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/libranet
spring.datasource.username=postgres
spring.datasource.password=postgres
```

### 3. Run the Application

```bash
cd e:\RabiProject\LibraNet
mvn spring-boot:run
```

The app will start at **http://localhost:8080**

---

## 👤 Pre-Seeded Users

On first startup, `DataSeeder` automatically inserts:

| Username    | Password    | Role       |
|-------------|-------------|------------|
| `admin`     | `admin123`  | ADMIN      |
| `librarian` | `lib123`    | LIBRARIAN  |
| `alice`     | `member123` | MEMBER     |
| `bob`       | `member123` | MEMBER     |

---

## 📊 Data Flow & Architecture Diagrams

### 1. High-Level Architecture
This diagram illustrates the standard request-response cycle across the N-Tier architecture.

```mermaid
flowchart LR
    Client([Frontend / Browser]) <-->|HTTP JSON| Controller[REST Controller Layer]
    Controller <-->|DTOs| Service[Service Layer]
    Service <-->|Entities| Repository[Repository Layer]
    Repository <-->|JPA / SQL| DB[(PostgreSQL)]
```

### 2. Borrow Book Flow
The data flow when a librarian issues a book to a member.

```mermaid
sequenceDiagram
    participant Client
    participant Controller as BorrowController
    participant Service as BorrowService
    participant BookRepo as BookRepository
    participant BorrowRepo as BorrowRecordRepository
    
    Client->>Controller: POST /api/borrows/issue
    Controller->>Service: issueBook(memberId, bookId)
    Service->>BookRepo: findById(bookId)
    BookRepo-->>Service: Book Entity
    alt Book not available
        Service-->>Controller: throw BookNotAvailableException
        Controller-->>Client: 400 Bad Request
    else Book available
        Service->>BookRepo: update available copies (-1)
        Service->>BorrowRepo: save(BorrowRecord)
        BorrowRepo-->>Service: BorrowRecord Entity
        Service-->>Controller: Return BorrowDTO
        Controller-->>Client: 200 OK (Success)
    end
```

### 3. Authentication Flow
How Spring Security handles the session-based login process.

```mermaid
sequenceDiagram
    participant User
    participant Filter as Security Filter Chain
    participant AuthProvider as DaoAuthenticationProvider
    participant UserDetails as CustomUserDetailsService
    participant DB as PostgreSQL
    
    User->>Filter: POST /api/auth/login (username, password)
    Filter->>AuthProvider: Authenticate request
    AuthProvider->>UserDetails: loadUserByUsername(username)
    UserDetails->>DB: findByUsername(username)
    DB-->>UserDetails: Member Entity
    UserDetails-->>AuthProvider: UserDetails Object
    AuthProvider->>AuthProvider: Verify Password (BCrypt)
    alt Invalid Credentials
        AuthProvider-->>Filter: AuthenticationException
        Filter-->>User: 401 Unauthorized
    else Valid Credentials
        AuthProvider-->>Filter: Authentication Success
        Filter->>Filter: Create Session (JSESSIONID)
        Filter-->>User: 200 OK (JSON response)
    end
```

---

## 📂 Project Structure

```
src/main/java/com/libranet/
├── LibraNetApplication.java
├── config/
│   └── SecurityConfig.java           # Spring Security 6 config
├── controller/
│   ├── AuthController.java           # /api/auth/me, /status
│   ├── BookController.java           # /api/books (CRUD + search + pagination)
│   ├── MemberController.java         # /api/members (admin only)
│   ├── BorrowController.java         # /api/borrows (issue, return, overdue)
│   └── DashboardController.java      # /api/dashboard/stats
├── service/
│   ├── BookService.java
│   ├── MemberService.java
│   ├── BorrowService.java
│   └── DataSeeder.java               # Auto-seeds DB on first run
├── repository/
│   ├── BookRepository.java           # Custom JPQL search queries
│   ├── MemberRepository.java
│   └── BorrowRecordRepository.java   # Overdue detection queries
├── model/
│   ├── Book.java
│   ├── Member.java
│   ├── BorrowRecord.java
│   ├── Role.java                     # ADMIN, LIBRARIAN, MEMBER
│   └── BorrowStatus.java             # BORROWED, RETURNED, OVERDUE
├── dto/
│   ├── ApiResponse.java              # Generic { success, message, data }
│   ├── BookDTO.java
│   ├── MemberDTO.java
│   ├── BorrowDTO.java
│   └── DashboardStatsDTO.java
├── exception/
│   ├── GlobalExceptionHandler.java   # @RestControllerAdvice
│   ├── ResourceNotFoundException.java
│   └── BookNotAvailableException.java
└── security/
    └── CustomUserDetailsService.java

src/main/resources/
├── application.properties
└── static/
    ├── index.html                    # Single Page Application
    ├── css/style.css                 # Dark glassmorphism theme
    └── js/app.js                     # Fetch API, SPA routing
```

---

## 🔐 API Endpoints

### Auth
| Method | Endpoint | Access | Description |
|--------|----------|--------|-------------|
| POST | `/api/auth/login` | Public | Form login → JSON response |
| POST | `/api/auth/logout` | Authenticated | Invalidates session |
| GET | `/api/auth/me` | Authenticated | Get current user |

### Books
| Method | Endpoint | Access | Description |
|--------|----------|--------|-------------|
| GET | `/api/books?page=0&size=10&keyword=java` | All | List / search books |
| GET | `/api/books/{id}` | All | Get book by ID |
| POST | `/api/books` | ADMIN, LIBRARIAN | Add book |
| PUT | `/api/books/{id}` | ADMIN, LIBRARIAN | Update book |
| DELETE | `/api/books/{id}` | ADMIN | Delete book |

### Members
| Method | Endpoint | Access | Description |
|--------|----------|--------|-------------|
| GET | `/api/members` | ADMIN | List all members |
| GET | `/api/members/{id}` | ADMIN | Get member |
| POST | `/api/members` | ADMIN | Create member |
| PUT | `/api/members/{id}` | ADMIN | Update member |
| PUT | `/api/members/{id}/toggle` | ADMIN | Activate/deactivate |
| DELETE | `/api/members/{id}` | ADMIN | Delete member |

### Borrows
| Method | Endpoint | Access | Description |
|--------|----------|--------|-------------|
| GET | `/api/borrows` | ADMIN, LIBRARIAN | All borrow records |
| GET | `/api/borrows/my` | All (own records) | Current user's borrows |
| GET | `/api/borrows/overdue` | ADMIN, LIBRARIAN | Overdue books |
| GET | `/api/borrows/recent?limit=10` | ADMIN, LIBRARIAN | Recent activity |
| POST | `/api/borrows/issue` | ADMIN, LIBRARIAN | Issue book to member |
| PUT | `/api/borrows/return/{id}` | ADMIN, LIBRARIAN | Mark book returned |

### Dashboard
| Method | Endpoint | Access | Description |
|--------|----------|--------|-------------|
| GET | `/api/dashboard/stats` | ADMIN, LIBRARIAN | Aggregate statistics |
| GET | `/api/dashboard/recent` | ADMIN, LIBRARIAN | Recent borrow activity |

---

## 🎨 Frontend Features

- **Dark glassmorphism** UI with purple/green accent palette
- **Role-aware navigation** — Admin/Librarian sees all; Members see only books & their borrows
- **Paginated book search** with debounced keyword input
- **Quick Issue** panel on dashboard (staff only)
- **Toast notifications** for all operations
- **Responsive** — mobile sidebar toggle
- **Modals** for create/edit with validation error display

---

## 🛡️ Security Design

- **BCrypt** password hashing (strength 12)
- **Session-based auth** via `JSESSIONID` cookie
- **CSRF disabled** (REST API, same-origin)
- **URL-level role guards** in `SecurityConfig`
- **Method-level guards** with `@PreAuthorize`
- **Custom JSON handlers** — no HTML login redirects; all responses are JSON
- **GlobalExceptionHandler** — uniform error format across the API

---

## 🧪 Running Tests

Tests use an H2 in-memory database (no PostgreSQL needed):

```bash
mvn test
```
