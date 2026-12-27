package ru.gym.pulse;

import io.jmix.core.security.SystemAuthenticator;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import ru.gym.pulse.service.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {"pulse.demo=false", "main.datasource.url=jdbc:hsqldb:mem:pulse_tests"})
class ClubIntegrationTest {
    @Autowired private SystemAuthenticator auth;
    @Autowired private ClubService club;
    @Autowired private ReportService reports;
    @Autowired private ReminderService reminders;

    @BeforeEach void admin() { auth.begin("admin"); }
    @AfterEach void logout() { auth.end(); }

    private UUID sale(String phone, int days, int limit, LocalDate start) {
        UUID member = club.saveMember(null, "Клиент " + phone, phone);
        UUID plan = club.savePlan(null, "Пакет " + phone, days, new BigDecimal("1250.50"), limit);
        return club.sell(member, plan, start);
    }

    @Test void priceAtSaleAndReportBoundaries() {
        LocalDate day = club.today();
        var before = reports.revenue(day, day).stream().map(ReportService.Sales::revenue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        UUID id = sale("70000000101", 30, 2, day.plusDays(1));
        var plan = club.plans().stream().filter(p -> p.getName().endsWith("101")).findFirst().orElseThrow();
        club.savePlan(plan.getId(), "Новый тариф", 60, BigDecimal.TEN, 4);
        var saved = club.passes().stream().filter(p -> p.id().equals(id)).findFirst().orElseThrow();
        assertEquals(2, saved.left());
        assertEquals(day.plusDays(30), saved.ends());
        assertEquals("Пакет 70000000101", saved.tariff());
        assertEquals(0, before.add(new BigDecimal("1250.50")).compareTo(reports.revenue(day, day).get(0).revenue()));
        assertTrue(reports.revenue(day.plusDays(1), day.plusDays(5)).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> club.checkIn(id));
    }

    @Test void coachChecksInButCannotSellOrReadRevenue() {
        var day = club.today();
        UUID id = sale("70000000102", 4, 1, day);
        assertTrue(reminders.current().stream().anyMatch(x -> x.phone().endsWith("102") && x.days() == 3));
        int before = reports.byWeekday(day, day).get(day.getDayOfWeek().ordinal()).count();
        auth.begin("coach");
        try {
            assertThrows(SecurityException.class, () -> club.sell(null, null, day));
            assertThrows(SecurityException.class, () -> club.saveMember(null, "Имя", "70000000321"));
            assertThrows(SecurityException.class, () -> reports.revenue(day, day));
            assertTrue(club.passes().stream().allMatch(p -> p.amount() == null));
            assertEquals(0, club.checkIn(id));
            assertThrows(IllegalArgumentException.class, () -> club.checkIn(id));
            assertTrue(reminders.current().stream().noneMatch(r -> r.phone().endsWith("102")));
        } finally { auth.end(); }
        assertEquals(before + 1, reports.byWeekday(day, day).get(day.getDayOfWeek().ordinal()).count());
        assertEquals(7, reports.byWeekday(day, day).size());
        assertEquals(1, club.visits(day, day).stream()
                .filter(v -> v.phone().endsWith("102") && v.operator().equals("coach")).count());
    }

    @Test void twoOperatorsCannotSpendLastVisitTwice() throws Exception {
        LocalDate day = club.today();
        UUID id = sale("70000000103", 15, 1, day);
        var barrier = new CyclicBarrier(2);
        var pool = Executors.newFixedThreadPool(2);
        Callable<Boolean> attempt = () -> {
            auth.begin("coach");
            try {
                barrier.await(10, TimeUnit.SECONDS);
                club.checkIn(id);
                return true;
            } catch (IllegalArgumentException rejected) {
                return false;
            } finally { auth.end(); }
        };
        try {
            var a = pool.submit(attempt);
            var b = pool.submit(attempt);
            assertNotEquals(a.get(20, TimeUnit.SECONDS), b.get(20, TimeUnit.SECONDS));
            assertEquals(1, club.visits(day, day).stream().filter(v -> v.phone().endsWith("103")).count());
        } finally { pool.shutdownNow(); }
    }

    @Test void rejectsBadData() {
        club.saveMember(null, "Иванов Иван", "70000000104");
        assertThrows(IllegalArgumentException.class, () -> club.saveMember(null, "Иван", "8 000 000 01 04"));
        assertThrows(IllegalArgumentException.class, () -> club.savePlan(null, "Ноль", 0, BigDecimal.ONE, 4));
        assertThrows(IllegalArgumentException.class, () -> club.savePlan(null, "Ноль", 15, BigDecimal.ZERO, 4));
    }
}
