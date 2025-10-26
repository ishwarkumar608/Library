package com.librarybook.service;

import com.librarybook.entity.Book;
import com.librarybook.entity.BookTransaction;
import com.librarybook.entity.User;
import com.librarybook.repository.BookRepository;
import com.librarybook.repository.BookTransactionRepository;
import com.librarybook.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class BookService {
    @Autowired
    private BookRepository bookRepository;
    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BookTransactionRepository btr;

    @Autowired
    private TwilioService ts;

    private final Map<Long, String> otpStorage = new HashMap<>();
    private Map<Long, String> otpStore = new HashMap<>();

    public User addUser(User user) {
        return userRepository.save(user);
    }


    public Book addBook(Book book) {
        book.setAvailableCopies(book.getTotalCopies());
        return bookRepository.save(book);
    }

    public List<Book> getAllBook(
            int pageNo,
            int pageSize
    ) {
        Pageable page = PageRequest.of(pageNo, pageSize);
        Page<Book> records = bookRepository.findAll(page);
        List<Book> books = records.getContent();
        return books;
    }

    public String issueBook(Long bookId, Long userId) {
        Optional<Book> optionalBook = bookRepository.findById(bookId);
        Optional<User> optionalUser = userRepository.findById(userId);

        if (optionalBook.isEmpty()) return "Book not found";
        if (optionalUser.isEmpty()) return "User not found";

        Book book = optionalBook.get();

        if (book.getAvailableCopies() <= 0) return "No copies available";

        // Reduce available copies
        book.setAvailableCopies(book.getAvailableCopies() - 1);
        bookRepository.save(book);

        // Create transaction
        BookTransaction transaction = new BookTransaction();
        transaction.setBook(book);
        transaction.setUser(optionalUser.get());
        transaction.setIssueDate(LocalDate.now());
        transaction.setDueDate(LocalDate.now().plusDays(7));
        transaction.setReturned(false);

        btr.save(transaction);

        return "Book issued to " + optionalUser.get().getName() +
                ". Remaining copies: " + book.getAvailableCopies();
    }

    public String returnBook(Long bookId, Long userId) {
        List<BookTransaction> transactions = btr.findByUserIdAndReturnedFalse(userId);
        Optional<BookTransaction> transactionOpt = transactions.stream()
                .filter(t -> bookId.equals(t.getBook().getId())) // ✅ safe equals check
                .findFirst();

        if (transactionOpt.isEmpty()) return "No active transaction found for this book and user";

        BookTransaction transaction = transactionOpt.get();
        Book book = transaction.getBook();

        LocalDate today = LocalDate.now();
        long fine = 0;
        if (today.isAfter(transaction.getDueDate())) {
            fine = ChronoUnit.DAYS.between(transaction.getDueDate(), today) * 20;
        }

        // Update transaction
        transaction.setReturnDate(today);
        transaction.setFine(fine);
        transaction.setReturned(true);
        btr.save(transaction);

        // Update book available copies
        book.setAvailableCopies(book.getAvailableCopies() + 1);
        bookRepository.save(book);

        if (fine > 0) {
            return "Book returned by " + transaction.getUser().getName() + ". Fine: ₹" + fine;
        } else {
            return "Book returned on time by " + transaction.getUser().getName();
        }
    }

    public List<BookTransaction> getAllIssuedBooks() {
        return btr.findByReturnedFalse();
    }

    public String sendOtp(Long userId) {
        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isEmpty()) return "User not found";

        String otp = String.valueOf(100000 + new Random().nextInt(900000));
        otpStorage.put(userId, otp);

        String mobile = userOpt.get().getMobile();

        try {
            // Try sending OTP via Twilio
            ts.sendOtp(mobile, otp);
            return "OTP sent to " + mobile;
        } catch (Exception e) {
            // If Twilio fails (for unverified numbers), print OTP in console
            System.out.println("⚠️ Unable to send OTP via Twilio to " + mobile);
            System.out.println("📲 OTP for user " + userOpt.get().getName() + ": " + otp);
            return "OTP printed in console for number: " + mobile;
        }
    }


    public String verifyOtpAndIssueBook(Long bookId, Long userId, String otp) {
        if (!otpStorage.containsKey(userId) || !otpStorage.get(userId).equals(otp)) {
            return "Invalid or expired OTP!";
        }

        // ✅ Proceed to issue book (same logic as before)
        return issueBook(bookId, userId);
    }

}
