package com.arghya.expensetracker.dto;

import java.util.List;

/**
 * Aggregated view of the stored expenses.
 */
public record ExpenseSummary(
        double total,
        long count,
        double average,
        String topCategory,
        List<CategoryTotal> byCategory,
        List<MonthlyTotal> byMonth
) {
}
