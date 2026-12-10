package com.bookshop.repository;

import com.bookshop.entity.Book;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BookRepository extends JpaRepository<Book, Long> {

    List<Book> findTop8ByOrderByIdDesc();

    List<Book> findTop5ByCategoryIdOrderByIdDesc(Long categoryId);

    List<Book> findByCategoryIdOrderByIdDesc(Long categoryId);

    List<Book> findByCategoryIdAndIdNot(Long categoryId, Long id);

    long countByCategoryId(Long categoryId);

    @Query("SELECT b FROM Book b WHERE LOWER(b.title) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "OR LOWER(b.author) LIKE LOWER(CONCAT('%', :keyword, '%')) ORDER BY b.id DESC")
    List<Book> searchByTitleOrAuthor(@Param("keyword") String keyword);

    Page<Book> findAllByOrderByIdAsc(Pageable pageable);

    List<Book> findAllByOrderByIdDesc();
}
