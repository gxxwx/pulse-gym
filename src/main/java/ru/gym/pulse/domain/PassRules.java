package ru.gym.pulse.domain;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public final class PassRules {
    private PassRules() {}

    public enum Status {
        UPCOMING("Ожидает начала"), ACTIVE("Действует"),
        ENDING("Скоро истекает"), EMPTY("Лимит исчерпан"), EXPIRED("Срок истёк");

        private final String label;
        Status(String label) { this.label = label; }
        public String label() { return label; }
        public boolean canEnter() { return this == ACTIVE || this == ENDING; }
    }

    public static LocalDate lastDay(LocalDate start, int days) {
        if (start == null || days < 1) throw new IllegalArgumentException("Проверьте начало и длительность");
        return start.plusDays(days - 1L);
    }

    public static Status status(LocalDate start, LocalDate end, int left, LocalDate today) {
        if (today.isBefore(start)) return Status.UPCOMING;
        if (today.isAfter(end)) return Status.EXPIRED;
        if (left <= 0) return Status.EMPTY;
        return ChronoUnit.DAYS.between(today, end) <= 3 ? Status.ENDING : Status.ACTIVE;
    }

    public static int afterEntry(LocalDate start, LocalDate end, int left, LocalDate today) {
        var state = status(start, end, left, today);
        if (!state.canEnter()) throw new IllegalArgumentException(switch (state) {
            case UPCOMING -> "Срок действия ещё не начался";
            case EXPIRED -> "Срок действия истёк";
            default -> "Посещения закончились";
        });
        return left - 1;
    }

    public static void period(LocalDate from, LocalDate to) {
        if (from == null || to == null || from.isAfter(to))
            throw new IllegalArgumentException("Укажите обе даты по порядку");
    }

    public static String phone(String value) {
        if (value == null || !value.trim().matches("\\+?[0-9 ()-]+"))
            throw new IllegalArgumentException("Проверьте номер телефона");
        String digits = value.replaceAll("[^0-9]", "");
        if (digits.length() == 10) digits = "7" + digits;
        if (digits.length() == 11 && digits.startsWith("8")) digits = "7" + digits.substring(1);
        if (digits.length() < 11 || digits.length() > 15)
            throw new IllegalArgumentException("Укажите номер с кодом страны или 10 цифр российского номера");
        return "+" + digits;
    }
}
