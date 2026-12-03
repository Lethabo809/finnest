package com.finnest.onboarding;

import java.math.BigDecimal;

public record ReviewView(
        boolean completed,
        boolean incomeComplete,
        boolean expensesComplete,
        Integer declaredAccountCount,
        int accountsAdded,
        int accountsReady,
        boolean accountsComplete,
        BigDecimal monthlyIncome,
        BigDecimal monthlyExpenses,
        boolean canFinish) {
}
