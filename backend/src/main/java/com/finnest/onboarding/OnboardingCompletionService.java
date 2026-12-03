package com.finnest.onboarding;

import com.finnest.profile.ProfileRow;
import com.finnest.profile.ProfileService;
import com.finnest.profile.ProfileView;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OnboardingCompletionService {

    private final JdbcTemplate jdbc;
    private final OnboardingService onboarding;
    private final ProfileService profile;

    public OnboardingCompletionService(JdbcTemplate jdbc, OnboardingService onboarding, ProfileService profile) {
        this.jdbc = jdbc;
        this.onboarding = onboarding;
        this.profile = profile;
    }

    public boolean isCompleted(UUID userId) {
        List<String> rows = jdbc.query(
                "SELECT status FROM onboarding_state WHERE user_id = ?",
                (rs, i) -> rs.getString("status"),
                userId);
        return !rows.isEmpty() && "DONE".equals(rows.get(0));
    }

    public ReviewView review(UUID userId) {
        OnboardingStatus s = onboarding.status(userId);
        ProfileView p = profile.view(userId);
        boolean can = p.incomeComplete() && p.expensesComplete() && s.allReady();
        return new ReviewView(
                isCompleted(userId),
                p.incomeComplete(),
                p.expensesComplete(),
                s.declaredAccountCount(),
                s.accounts().size(),
                s.readyCount(),
                s.allReady(),
                monthlyTotal(p.income()),
                monthlyTotal(p.expenses()),
                can);
    }

    @Transactional
    public ReviewView finish(UUID userId) {
        ReviewView r = review(userId);
        if (!r.canFinish()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Your profile is not complete yet");
        }
        jdbc.update("UPDATE onboarding_state SET status = 'DONE', completed_at = now() WHERE user_id = ?", userId);
        return review(userId);
    }

    static BigDecimal toMonthly(BigDecimal amount, String frequency) {
        BigDecimal perYear = switch (frequency) {
            case "WEEKLY" -> amount.multiply(BigDecimal.valueOf(52));
            case "BIWEEKLY" -> amount.multiply(BigDecimal.valueOf(26));
            case "ANNUAL" -> amount;
            default -> amount.multiply(BigDecimal.valueOf(12));
        };
        return perYear.divide(BigDecimal.valueOf(12), 2, RoundingMode.HALF_UP);
    }

    static BigDecimal monthlyTotal(List<ProfileRow> rows) {
        BigDecimal sum = BigDecimal.ZERO;
        for (ProfileRow r : rows) {
            if (r.answered() && r.amount() != null) {
                sum = sum.add(toMonthly(r.amount(), r.frequency()));
            }
        }
        return sum.setScale(2, RoundingMode.HALF_UP);
    }
}
