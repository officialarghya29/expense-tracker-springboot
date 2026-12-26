package com.arghya.expensetracker.service;

import com.arghya.expensetracker.dto.CategoryTotal;
import com.arghya.expensetracker.dto.ExpenseSummary;
import com.arghya.expensetracker.dto.MonthlyTotal;
import com.arghya.expensetracker.entity.Expense;
import com.arghya.expensetracker.exception.ExpenseNotFoundException;
import com.arghya.expensetracker.exception.InvalidDateRangeException;
import com.arghya.expensetracker.repository.ExpenseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
@Transactional
public class ExpenseService {

    private static final int MONEY_SCALE = 2;

    private final ExpenseRepository expenseRepository;

    public ExpenseService(ExpenseRepository expenseRepository) {
        this.expenseRepository = expenseRepository;
    }

    @Transactional(readOnly = true)
    public List<Expense> getAllExpenses() {
        return expenseRepository.search(null, null, null);
    }

    @Transactional(readOnly = true)
    public List<Expense> getExpenses(String category, LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new InvalidDateRangeException(
                    "'from' (" + from + ") must not be after 'to' (" + to + ")");
        }
        String categoryFilter = (category == null || category.isBlank()) ? null : category.trim();
        return expenseRepository.search(categoryFilter, from, to);
    }

    @Transactional(readOnly = true)
    public Expense getExpenseById(Long id) {
        return expenseRepository.findById(id)
                .orElseThrow(() -> new ExpenseNotFoundException(id));
    }

    public Expense saveExpense(Expense expense) {
        expense.setId(null);
        normalize(expense);
        return expenseRepository.save(expense);
    }

    public Expense updateExpense(Long id, Expense changes) {
        Expense existing = getExpenseById(id);
        existing.setTitle(changes.getTitle().trim());
        existing.setAmount(changes.getAmount());
        existing.setCategory(changes.getCategory().trim());
        existing.setDate(changes.getDate());
        return expenseRepository.save(existing);
    }

    public void deleteExpense(Long id) {
        if (!expenseRepository.existsById(id)) {
            throw new ExpenseNotFoundException(id);
        }
        expenseRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public ExpenseSummary getSummary() {
        List<CategoryTotal> byCategory = expenseRepository.sumByCategory().stream()
                .map(row -> new CategoryTotal(row.getCategory(), money(row.getTotal()), row.getExpenseCount()))
                .toList();
        List<MonthlyTotal> byMonth = expenseRepository.sumByMonth().stream()
                .map(row -> new MonthlyTotal(
                        String.format("%04d-%02d", row.getYear(), row.getMonth()),
                        Month.of(row.getMonth()).getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
                                + " " + row.getYear(),
                        money(row.getTotal())))
                .toList();

        long count = expenseRepository.count();
        BigDecimal total = money(Optional.ofNullable(expenseRepository.sumAmount()).orElse(BigDecimal.ZERO));
        BigDecimal average = count == 0
                ? BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.HALF_UP)
                : total.divide(BigDecimal.valueOf(count), MONEY_SCALE, RoundingMode.HALF_UP);
        String topCategory = byCategory.isEmpty() ? null : byCategory.get(0).category();

        return new ExpenseSummary(total, count, average, topCategory, byCategory, byMonth);
    }

    private void normalize(Expense expense) {
        expense.setTitle(expense.getTitle().trim());
        expense.setCategory(expense.getCategory().trim());
    }

    private BigDecimal money(BigDecimal value) {
        return (value == null ? BigDecimal.ZERO : value).setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }
}
