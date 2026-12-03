package com.finnest.profile;

import java.util.List;

public final class ProfileCatalog {

    public record Entry(String key, String label, String kind) {
    }

    public static final List<Entry> INCOME = List.of(
            new Entry("salary", "Salary", "INCOME"),
            new Entry("allowance", "Allowance", "INCOME"),
            new Entry("business-income", "Business income", "INCOME"),
            new Entry("freelance-income", "Freelance income", "INCOME"),
            new Entry("part-time", "Part-time employment", "INCOME"),
            new Entry("rental-income", "Rental income", "INCOME"),
            new Entry("grants", "Grants or social assistance", "INCOME"),
            new Entry("pension", "Pension", "INCOME"),
            new Entry("investment-income", "Investment income or interest", "INCOME"),
            new Entry("other-income", "Other income", "INCOME"));

    public static final List<Entry> EXPENSES = List.of(
            new Entry("rent-bond", "Rent / bond", "EXPENSE"),
            new Entry("electricity", "Electricity", "EXPENSE"),
            new Entry("water", "Water", "EXPENSE"),
            new Entry("groceries", "Groceries", "EXPENSE"),
            new Entry("transport", "Transport", "EXPENSE"),
            new Entry("car-instalment", "Car instalment", "EXPENSE"),
            new Entry("car-insurance", "Car insurance", "EXPENSE"),
            new Entry("medical-aid", "Medical aid", "EXPENSE"),
            new Entry("life-funeral-insurance", "Life / funeral insurance", "EXPENSE"),
            new Entry("debt-repayments", "Debt repayments", "EXPENSE"),
            new Entry("school-fees", "School fees / education", "EXPENSE"),
            new Entry("data-airtime", "Data and airtime", "EXPENSE"),
            new Entry("wifi", "Wi-Fi", "EXPENSE"),
            new Entry("subscriptions", "Subscriptions", "EXPENSE"),
            new Entry("stokvel", "Stokvel contributions", "EXPENSE"),
            new Entry("family-support", "Family support", "EXPENSE"),
            new Entry("savings", "Savings contributions", "EXPENSE"),
            new Entry("other-expenses", "Other expenses", "EXPENSE"));

    private ProfileCatalog() {
    }

    public static Entry find(String key) {
        for (Entry e : INCOME) {
            if (e.key().equals(key)) {
                return e;
            }
        }
        for (Entry e : EXPENSES) {
            if (e.key().equals(key)) {
                return e;
            }
        }
        return null;
    }
}
