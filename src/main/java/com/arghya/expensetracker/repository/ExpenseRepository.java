package com.arghya.expensetracker.repository;

import com.arghya.expensetracker.entity.Expense;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    List<Expense> findAllByOrderByDateDescIdDesc();

    List<Expense> findByCategoryIgnoreCaseOrderByDateDescIdDesc(String category);

    List<Expense> findByDateBetweenOrderByDateDescIdDesc(LocalDate from, LocalDate to);

    @Query("select coalesce(sum(e.amount), 0) from Expense e")
    double sumAmount();

    @Query("""
            select e.category as category, sum(e.amount) as total, count(e) as expenseCount
            from Expense e
            group by e.category
            order by sum(e.amount) desc
            """)
    List<CategoryAggregate> sumByCategory();

    @Query("""
            select year(e.date) as year, month(e.date) as month, sum(e.amount) as total
            from Expense e
            group by year(e.date), month(e.date)
            order by year(e.date), month(e.date)
            """)
    List<MonthAggregate> sumByMonth();

    interface CategoryAggregate {
        String getCategory();

        Double getTotal();

        Long getExpenseCount();
    }

    interface MonthAggregate {
        Integer getYear();

        Integer getMonth();

        Double getTotal();
    }
}
