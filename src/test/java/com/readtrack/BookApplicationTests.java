package com.readtrack;

import com.readtrack.auth.entity.AuthProvider;
import com.readtrack.auth.entity.Role;
import com.readtrack.book.entity.Book;
import com.readtrack.book.entity.UserBook;
import com.readtrack.book.enums.ReadingStatus;
import com.readtrack.book.repository.BookRepository;
import com.readtrack.book.repository.UserBookRepository;
import com.readtrack.book.service.BookService;
import com.readtrack.common.exception.ResourceNotFoundException;
import com.readtrack.reading.dto.PageTurnRequest;
import com.readtrack.reading.dto.StartSessionRequest;
import com.readtrack.reading.service.ReadingSessionService;
import com.readtrack.user.entity.User;
import com.readtrack.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class BookApplicationTests {

    @Autowired
    private BookService bookService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ReadingSessionService readingSessionService;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private UserBookRepository userBookRepository;

    private User testUser;

    @BeforeEach
    void setUp() {
        testUser = userRepository.findByEmail("test@example.com").orElseGet(() ->
                userRepository.save(User.builder()
                        .email("test@example.com")
                        .displayName("Test User")
                        .passwordHash("password")
                        .provider(AuthProvider.LOCAL)
                        .role(Role.USER)
                        .build())
        );

        SecurityContextHolder.clearContext();
        var authentication = new UsernamePasswordAuthenticationToken(
                testUser, null, List.of()
        );
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    @Test
    void contextLoads() {
        assertNotNull(bookService);
    }

    @Test
    void myLibrary_shouldReturnOwnedBooks() {
        createOwnedBook("Test Book", "Test Author", 300);

        var library = bookService.myLibrary();
        assertEquals(1, library.size());
        assertEquals("Test Book", library.getFirst().book().title());
    }

    @Test
    void getOwnedBook_shouldThrowForNonOwnedBook() {
        UUID randomId = UUID.randomUUID();
        assertThrows(ResourceNotFoundException.class, () -> bookService.getOwnedBook(randomId));
    }

    @Test
    void readingSession_shouldValidatePageNumber() {
        Book book = createOwnedBook("Session Test", "Author", 100);

        var startResponse = readingSessionService.start(new StartSessionRequest(book.getId(), 1));
        assertNotNull(startResponse);

        var pageResponse = readingSessionService.pageTurn(startResponse.sessionId(), new PageTurnRequest(50));
        assertEquals(50, pageResponse.currentPage());

        assertThrows(IllegalArgumentException.class,
                () -> readingSessionService.pageTurn(startResponse.sessionId(), new PageTurnRequest(0)));

        assertThrows(IllegalArgumentException.class,
                () -> readingSessionService.pageTurn(startResponse.sessionId(), new PageTurnRequest(-1)));

        assertThrows(IllegalArgumentException.class,
                () -> readingSessionService.pageTurn(startResponse.sessionId(), new PageTurnRequest(101)));
    }

    @Test
    void deleteMyBook_shouldCleanup() {
        Book book = createOwnedBook("Delete Test", "Author", 100);
        assertNotNull(bookService.getOwnedBook(book.getId()));

        bookService.deleteMyBook(book.getId());
        assertThrows(ResourceNotFoundException.class, () -> bookService.getOwnedBook(book.getId()));
    }

    @Test
    void myLibrarySearch_shouldOnlyShowOwnedBooks() {
        createOwnedBook("Searchable Book", "Author", 100);

        var results = bookService.myLibrarySearch("Searchable", PageRequest.of(0, 20));
        assertEquals(1, results.getTotalElements());
        assertEquals("Searchable Book", results.getContent().getFirst().title());
    }

    private Book createOwnedBook(String title, String author, Integer pageCount) {
        Book book = bookRepository.save(Book.builder()
                .title(title)
                .author(author)
                .pageCount(pageCount)
                .build());

        userBookRepository.save(UserBook.builder()
                .user(testUser)
                .book(book)
                .status(ReadingStatus.WISHLIST)
                .favorite(false)
                .build());

        return book;
    }
}
