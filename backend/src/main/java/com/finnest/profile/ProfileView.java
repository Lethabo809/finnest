package com.finnest.profile;

import java.util.List;

public record ProfileView(
        List<ProfileRow> income,
        List<ProfileRow> expenses,
        boolean incomeComplete,
        boolean expensesComplete) {
}
