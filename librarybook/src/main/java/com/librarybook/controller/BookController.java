package com.librarybook.controller;


import com.librarybook.entity.Book;
import com.librarybook.entity.BookTransaction;
import com.librarybook.entity.User;
import com.librarybook.repository.BookRepository;
import com.librarybook.repository.BookTransactionRepository;
import com.librarybook.repository.UserRepository;
import com.librarybook.service.BookService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/books")
public class BookController {
    @Autowired
    private BookService bookService;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BookTransactionRepository btr;

    @PostMapping("/add")
    public Book addBook(@RequestBody Book book){
        book.setAvailableCopies(book.getTotalCopies());
        return bookService.addBook(book);
    }

    @PostMapping("/user")
    public User addUser(@RequestBody User user){
        return bookService.addUser(user);
    }

    @DeleteMapping("/delete/{id}")
    public String deleteBook(@PathVariable long id){
        if(bookRepository.existsById(id)){
            bookRepository.deleteById(id);
            return "Book deleted successfully : " + id;
        }else{
            return "Book not found : " + id;
        }


    }

    @GetMapping("/all")
    public List<Book> getAllBooks(
            @RequestParam(defaultValue = "0", required = false) int pageNo,
            @RequestParam(defaultValue = "5", required = false) int pageSize
    ){
        List<Book> books = bookService.getAllBook(pageNo, pageSize);
        return books;

    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getBook(@PathVariable long id) {
        Optional<Book> book = bookRepository.findById(id);
        if(book.isPresent()){
            return ResponseEntity.ok(book.get());
        }else{
            return ResponseEntity.status(404).body("book is not available : " + id);
        }
    }

    @PutMapping("/issue/{bookId}/user/{userId}")
    public String issueBook(@PathVariable Long bookId,
                            @PathVariable Long userId,
                            @RequestParam String otp) {
        return bookService.verifyOtpAndIssueBook(bookId, userId, otp);
    }
    @PutMapping("/return/{bookId}/{userId}")
    public String returnBook(@PathVariable Long bookId, @PathVariable Long userId) {
        return bookService.returnBook(bookId, userId);
    }
    @GetMapping("/issued")
    public List<BookTransaction> getAllIssuedBooks() {
        return bookService.getAllIssuedBooks();
    }

    @PostMapping("/send-otp/{userId}")
    public String sendOtp(@PathVariable Long userId) {
        return bookService.sendOtp(userId);
    }

}
