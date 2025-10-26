package com.librarybook.repository;

import com.librarybook.entity.BookTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BookTransactionRepository extends JpaRepository<BookTransaction, Long> {
    List<BookTransaction> findByReturnedFalse();
    List<BookTransaction> findByUserIdAndReturnedFalse(Long userId);
}
