package ru.gym.pulse.service;

import io.jmix.core.security.Authenticated;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;
import ru.gym.pulse.security.Privileges;

import java.time.*;
import java.util.*;

@Service
public class ReminderService {
    @PersistenceContext private EntityManager em;
    private final Clock clock;
    private final Privileges rights;
    private volatile Snapshot cache;

    public ReminderService(Clock clock, Privileges rights) {
        this.clock = clock;
        this.rights = rights;
    }

    public record Reminder(String name, String phone, String tariff, LocalDate ends, long days) {}
    private record Snapshot(LocalDate day, List<Reminder> rows) {}

    @TransactionalEventListener
    public synchronized void invalidate(ClubService.Changed event) { cache = null; }

    @Scheduled(initialDelay = 15000, fixedDelay = 3600000)
    @Authenticated
    @Transactional(readOnly = true)
    public synchronized void refresh() {
        cache = load(LocalDate.now(clock));
    }

    @Transactional(readOnly = true)
    public synchronized List<Reminder> current() {
        rights.requireStaff();
        LocalDate day = LocalDate.now(clock);
        if (cache == null || !cache.day().equals(day)) cache = load(day);
        return cache.rows();
    }

    private Snapshot load(LocalDate day) {
        var rows = em.createQuery("""
                select m.fullName, m.phone, p.tariffName, p.endsOn
                from Membership p join p.holder m
                where p.startsOn <= :day and p.endsOn between :day and :limit and p.remaining > 0
                order by p.endsOn, m.fullName
                """, Object[].class).setParameter("day", day).setParameter("limit", day.plusDays(3))
                .getResultList().stream().map(r -> new Reminder((String) r[0], (String) r[1],
                        (String) r[2], (LocalDate) r[3], ((LocalDate) r[3]).toEpochDay() - day.toEpochDay())).toList();
        return new Snapshot(day, rows);
    }
}
