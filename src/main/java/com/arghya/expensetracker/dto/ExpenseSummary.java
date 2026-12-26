package com.arghya.expensetracker.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Aggregated view of the stored expenses.
 */
public record ExpenseSummary(
        BigDecimal total,
        long count,
        BigDecimal average,
        String topCategory,
        List<CategoryTotal> byCategory,
        List<MonthlyTotal> byMonth
) {
}
