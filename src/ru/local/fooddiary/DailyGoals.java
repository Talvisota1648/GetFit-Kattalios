package ru.local.fooddiary;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

final class DailyGoals {
    private static final LocalTime EVENING = LocalTime.of(20, 0);

    enum Illustration { NONE, SURPLUS, EVENING }

    final double expense, deficit, calories, protein;

    DailyGoals(double expense, double deficit, double calories, double protein) {
        this.expense = expense;
        this.deficit = deficit;
        this.calories = calories;
        this.protein = protein;
    }

    boolean exceeded(Diary.Summary summary) {
        double norm = calories > 0 ? calories : expense;
        return norm > 0 && summary.calories - norm >= 500;
    }

    boolean achieved(Diary.Summary summary) {
        if (summary.loggedDays == 0 || exceeded(summary)) return false;
        double difference = expense - summary.calories;
        return (expense > 0 && difference > 0 && difference >= deficit)
                || (calories > 0 && summary.calories <= calories)
                || (protein > 0 && summary.protein >= protein);
    }

    boolean qualifiesOnSave(Diary.Summary summary, LocalDate day, LocalDateTime now) {
        return isEveningToday(day, now) && achieved(summary);
    }

    Illustration illustration(Diary.Summary summary, LocalDate day, LocalDateTime now, boolean eveningSaved) {
        if (exceeded(summary)) return Illustration.SURPLUS;
        if (eveningSaved && qualifiesOnSave(summary, day, now)) return Illustration.EVENING;
        return Illustration.NONE;
    }

    private static boolean isEveningToday(LocalDate day, LocalDateTime now) {
        return day.equals(now.toLocalDate()) && !now.toLocalTime().isBefore(EVENING);
    }
}
