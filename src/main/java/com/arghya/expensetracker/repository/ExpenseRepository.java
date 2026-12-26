package com.arghya.expensetracker.repository;

import com.arghya.expensetracker.entity.Expense;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    /**
     * One query for every filter combination. A null argument means "no filter",
     * so category, from, to and category+range all use the same ordered path.
     */
    @Query("""
            select e from Expense e
            where (:category is null or lower(e.category) = lower(:category))
              and (:from is null or e.date >= :from)
              and (:to is null or e.date <= :to)
            order by e.date desc, e.id desc
            """)
    List<Expense> search(@Param("category") String category,
                         @Param("from") LocalDate from,
                         @Param("to") LocalDate to);

    @Query("select sum(e.amount) from Expense e")
    BigDecimal sumAmount();

    @Query("""
            select e.category as category, sum(e.amount) as total, count(e) as expenseCount
            from Expense e
            group by e.category
            order by sum(e.amount) desc, e.category asc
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

        BigDecimal getTotal();

        Long getExpenseCount();
    }

    interface MonthAggregate {
        Integer getYear();

        Integer getMonth();

        BigDecimal getTotal();
    }
}
