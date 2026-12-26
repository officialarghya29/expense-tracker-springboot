package com.arghya.expensetracker.dto;

import java.math.BigDecimal;

public record MonthlyTotal(String month, String label, BigDecimal total) {
}
