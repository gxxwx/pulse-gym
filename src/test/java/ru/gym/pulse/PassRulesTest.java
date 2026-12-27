package ru.gym.pulse;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import ru.gym.pulse.domain.PassRules;
import static org.junit.jupiter.api.Assertions.*;
import static ru.gym.pulse.domain.PassRules.Status.*;

class PassRulesTest {
    private final LocalDate day = LocalDate.of(2026, 12, 31);

    @Test void inclusiveTermAcrossYear() {
        assertEquals(day, PassRules.lastDay(day, 1));
        assertEquals(LocalDate.of(2027, 1, 13), PassRules.lastDay(day, 14));
        assertEquals(0, PassRules.afterEntry(day.minusDays(13), day, 1, day));
    }

    @Test void onlyValidVisits() {
        assertThrows(IllegalArgumentException.class, () -> PassRules.afterEntry(day, day, 0, day));
        assertThrows(IllegalArgumentException.class, () -> PassRules.afterEntry(day, day, 3, day.minusDays(1)));
        assertThrows(IllegalArgumentException.class, () -> PassRules.afterEntry(day, day, 3, day.plusDays(1)));
    }

    @Test void reminderWindow() {
        assertEquals(ACTIVE, PassRules.status(day, day.plusDays(4), 2, day));
        assertEquals(ENDING, PassRules.status(day, day.plusDays(3), 2, day));
        assertEquals(ENDING, PassRules.status(day, day, 2, day));
        assertEquals(EMPTY, PassRules.status(day, day, 0, day));
    }

    @Test void validation() {
        assertThrows(IllegalArgumentException.class, () -> PassRules.period(day, day.minusDays(1)));
        assertEquals("+79991112233", PassRules.phone("8 (999) 111-22-33"));
        assertThrows(IllegalArgumentException.class, () -> PassRules.phone("+7абв"));
    }
}
