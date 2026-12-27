package ru.gym.pulse.service;

import io.jmix.core.Metadata;
import io.jmix.core.security.CurrentAuthentication;
import jakarta.persistence.*;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.gym.pulse.domain.PassRules;
import ru.gym.pulse.entity.*;
import ru.gym.pulse.security.Privileges;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class ClubService {
    @PersistenceContext private EntityManager em;
    private final Metadata metadata;
    private final Clock clock;
    private final Privileges rights;
    private final CurrentAuthentication auth;
    private final ApplicationEventPublisher events;

    public ClubService(Metadata metadata, Clock clock, Privileges rights,
                       CurrentAuthentication auth, ApplicationEventPublisher events) {
        this.metadata = metadata;
        this.clock = clock;
        this.rights = rights;
        this.auth = auth;
        this.events = events;
    }

    public record PassRow(UUID id, String member, String phone, String tariff, LocalDate starts,
                          LocalDate ends, int quota, int left, BigDecimal amount, PassRules.Status status) {}
    public record VisitRow(LocalDateTime time, String member, String phone, String tariff, String operator) {}
    public record Changed(UUID membership) {}

    public LocalDate today() { return LocalDate.now(clock); }

    public List<Member> members() {
        rights.requireStaff();
        return em.createQuery("select m from GymMember m order by m.fullName", Member.class).getResultList();
    }

    public List<Plan> plans() {
        rights.requireAdmin();
        return em.createQuery("select p from Plan p order by p.fee", Plan.class).getResultList();
    }

    public List<PassRow> passes() {
        rights.requireStaff();
        boolean showAmounts = rights.isAdmin();
        LocalDate day = today();
        return em.createQuery("select p from Membership p join fetch p.holder order by p.endsOn desc",
                Membership.class).getResultList().stream().map(p -> new PassRow(p.getId(),
                p.getHolder().getFullName(), p.getHolder().getPhone(), p.getTariffName(),
                p.getStartsOn(), p.getEndsOn(), p.getQuota(), p.getRemaining(),
                showAmounts ? p.getAmount() : null,
                PassRules.status(p.getStartsOn(), p.getEndsOn(), p.getRemaining(), day))).toList();
    }

    public List<VisitRow> visits(LocalDate from, LocalDate to) {
        rights.requireStaff();
        PassRules.period(from, to);
        return em.createQuery("""
                select v.enteredAt, m.fullName, m.phone, p.tariffName, v.operatorName
                from Visit v join v.membership p join p.holder m
                where v.enteredAt >= :a and v.enteredAt < :b order by v.enteredAt desc
                """, Object[].class).setParameter("a", from.atStartOfDay())
                .setParameter("b", to.plusDays(1).atStartOfDay()).getResultList().stream()
                .map(r -> new VisitRow((LocalDateTime) r[0], (String) r[1], (String) r[2],
                        (String) r[3], (String) r[4])).toList();
    }

    private <T> T existing(Class<T> type, UUID id) {
        T entity = id == null ? null : em.find(type, id);
        if (entity == null) throw new IllegalArgumentException("Запись не найдена. Обновите список");
        return entity;
    }

    private static String text(String value, int max) {
        if (value == null || value.isBlank() || value.strip().length() > max)
            throw new IllegalArgumentException("Заполните текстовое поле. Максимум " + max + " символов");
        return value.strip().replaceAll("\\s+", " ");
    }

    @Transactional
    public UUID saveMember(UUID id, String fullName, String phone) {
        rights.requireAdmin();
        String normalized = PassRules.phone(phone);
        boolean duplicate = em.createQuery("select m.id from GymMember m where m.phone = :phone", UUID.class)
                .setParameter("phone", normalized).getResultList().stream().anyMatch(x -> !x.equals(id));
        if (duplicate) throw new IllegalArgumentException("Этот телефон уже есть в списке клиентов");
        Member m = id == null ? metadata.create(Member.class) : existing(Member.class, id);
        m.setFullName(text(fullName, 140));
        m.setPhone(normalized);
        if (id == null) {
            m.setRegisteredOn(today());
            em.persist(m);
        }
        return m.getId();
    }

    @Transactional
    public UUID savePlan(UUID id, String name, Integer days, BigDecimal fee, Integer quota) {
        rights.requireAdmin();
        String tariff = text(name, 80);
        if (days == null || days < 1 || days > 3650 || quota == null || quota < 1 || quota > 10000)
            throw new IllegalArgumentException("Укажите от 1 до 3650 дней и от 1 до 10 000 посещений");
        if (fee == null || fee.signum() <= 0 || fee.stripTrailingZeros().scale() > 2
                || fee.compareTo(new BigDecimal("10000000000")) >= 0)
            throw new IllegalArgumentException("Укажите положительную цену с точностью до копеек");
        boolean duplicate = em.createQuery("select p.id from Plan p where lower(p.name) = lower(:name)", UUID.class)
                .setParameter("name", tariff).getResultList().stream().anyMatch(x -> !x.equals(id));
        if (duplicate) throw new IllegalArgumentException("Тариф с таким названием уже есть");
        Plan p = id == null ? metadata.create(Plan.class) : existing(Plan.class, id);
        p.setName(tariff);
        p.setDays(days);
        p.setFee(fee.setScale(2, RoundingMode.UNNECESSARY));
        p.setQuota(quota);
        if (id == null) em.persist(p);
        return p.getId();
    }

    @Transactional
    public UUID sell(UUID memberId, UUID planId, LocalDate start) {
        rights.requireAdmin();
        if (start == null || start.isBefore(today()))
            throw new IllegalArgumentException("Выберите сегодняшний день или будущую дату");
        var member = existing(Member.class, memberId);
        var plan = existing(Plan.class, planId);
        var pass = metadata.create(Membership.class);
        pass.setHolder(member);
        pass.setPlan(plan);
        pass.setTariffName(plan.getName());
        pass.setAmount(plan.getFee());
        pass.setQuota(plan.getQuota());
        pass.setRemaining(plan.getQuota());
        pass.setStartsOn(start);
        pass.setEndsOn(PassRules.lastDay(start, plan.getDays()));
        pass.setSoldOn(today());
        em.persist(pass);
        events.publishEvent(new Changed(pass.getId()));
        return pass.getId();
    }

    @Transactional
    public int checkIn(UUID id) {
        rights.requireStaff();
        // Повторная проверка под блокировкой защищает последнее посещение при двух одновременных входах.
        Membership pass = em.find(Membership.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (pass == null) throw new IllegalArgumentException("Абонемент не найден");
        LocalDateTime time = LocalDateTime.now(clock);
        int left = PassRules.afterEntry(pass.getStartsOn(), pass.getEndsOn(), pass.getRemaining(), time.toLocalDate());
        pass.setRemaining(left);
        Visit visit = metadata.create(Visit.class);
        visit.setMembership(pass);
        visit.setEnteredAt(time);
        visit.setOperatorName(auth.getUser().getUsername());
        em.persist(visit);
        events.publishEvent(new Changed(id));
        return left;
    }
}
