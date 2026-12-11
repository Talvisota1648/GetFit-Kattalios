package ru.local.fooddiary;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;

final class Diary {
    static final class Entry {
        final LocalDate date;
        final String name;
        final double calories, protein, fat, carbs;

        Entry(LocalDate date, String name, double calories, double protein, double fat, double carbs) {
            this.date = date;
            this.name = name;
            this.calories = calories;
            this.protein = protein;
            this.fat = fat;
            this.carbs = carbs;
        }
    }

    static final class Summary {
        final List<Entry> entries = new ArrayList<>();
        int loggedDays;
        double calories, protein, fat, carbs;

        double balance(double dailyExpense) {
            return calories - dailyExpense * loggedDays;
        }
    }

    static LocalDate start(LocalDate day, int period) {
        if (period == 1) return day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        if (period == 2) return day.withDayOfMonth(1);
        return day;
    }

    static LocalDate shift(LocalDate day, int period, int amount) {
        if (period == 1) return day.plusWeeks(amount);
        if (period == 2) return day.plusMonths(amount);
        return day.plusDays(amount);
    }

    static Summary summarize(List<Entry> entries, LocalDate day, int period) {
        LocalDate start = start(day, period);
        LocalDate end = shift(start, period, 1);
        java.util.Set<LocalDate> dates = new java.util.HashSet<>();
        Summary result = new Summary();
        for (Entry entry : entries) {
            if (entry.date.isBefore(start) || !entry.date.isBefore(end)) continue;
            result.entries.add(entry);
            dates.add(entry.date);
            result.calories += entry.calories;
            result.protein += entry.protein;
            result.fat += entry.fat;
            result.carbs += entry.carbs;
        }
        result.entries.sort((a, b) -> b.date.compareTo(a.date));
        result.loggedDays = dates.size();
        return result;
    }
}
