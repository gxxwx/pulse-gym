package ru.gym.pulse.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.gym.pulse.domain.PassRules;
import ru.gym.pulse.security.Privileges;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class ReportService {
    @PersistenceContext private EntityManager em;
    private final Privileges rights;

    public ReportService(Privileges rights) { this.rights = rights; }

    public record Sales(LocalDate day, long count, BigDecimal revenue) {}
    public record Attendance(DayOfWeek day, int count) {}

    public List<Sales> revenue(LocalDate from, LocalDate to) {
        rights.requireAdmin();
        PassRules.period(from, to);
        return em.createQuery("""
                select p.soldOn, count(p), sum(p.amount) from Membership p
                where p.soldOn between :a and :b group by p.soldOn order by p.soldOn
                """, Object[].class).setParameter("a", from).setParameter("b", to)
                .getResultList().stream().map(r -> new Sales((LocalDate) r[0],
                        ((Number) r[1]).longValue(), (BigDecimal) r[2])).toList();
    }

    public List<Attendance> byWeekday(LocalDate from, LocalDate to) {
        rights.requireAdmin();
        PassRules.period(from, to);
        var times = em.createQuery("""
                select v.enteredAt from Visit v where v.enteredAt >= :a and v.enteredAt < :b
                """, LocalDateTime.class).setParameter("a", from.atStartOfDay())
                .setParameter("b", to.plusDays(1).atStartOfDay()).getResultList();
        // Одно правило нумерации дней для HSQLDB и PostgreSQL. Учитываем также дни без посещений.
        int[] counts = new int[7];
        for (LocalDateTime time : times) counts[time.getDayOfWeek().ordinal()]++;
        return Arrays.stream(DayOfWeek.values()).map(d -> new Attendance(d, counts[d.ordinal()])).toList();
    }
}
