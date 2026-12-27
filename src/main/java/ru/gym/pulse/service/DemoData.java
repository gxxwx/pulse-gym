package ru.gym.pulse.service;

import io.jmix.core.Metadata;
import io.jmix.core.security.Authenticated;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ru.gym.pulse.domain.PassRules;
import ru.gym.pulse.entity.*;

import java.math.BigDecimal;
import java.time.*;

@Component
@ConditionalOnProperty(name = "pulse.demo", havingValue = "true")
public class DemoData {
    @PersistenceContext private EntityManager em;
    private final Metadata metadata;
    private final Clock clock;

    public DemoData(Metadata metadata, Clock clock) { this.metadata = metadata; this.clock = clock; }

    @EventListener(ApplicationReadyEvent.class)
    @Authenticated
    @Transactional
    public void seed() {
        if (em.createQuery("select count(m) from GymMember m", Long.class).getSingleResult() > 0
                || em.createQuery("select count(p) from Plan p", Long.class).getSingleResult() > 0) return;
        Plan starter = plan("Старт", 14, 1500, 4);
        Plan rhythm = plan("Ритм", 30, 3200, 12);
        Plan force = plan("Сила", 90, 8100, 36);
        create("Алиева Амина Маратовна", "01", starter, 10, 9, 6, 3);
        create("Орлов Максим Сергеевич", "02", rhythm, 28, 24, 21, 17, 15, 11, 6, 4, 1);
        create("Каримов Руслан Исаевич", "03", rhythm, 5, 5, 3, 1);
        create("Смирнова Дарья Андреевна", "04", starter, 12, 12, 10, 8, 2);
        create("Мусаев Тимур Алиевич", "05", starter, 20, 17, 12);
        create("Лебедева Анна Олеговна", "06", force, 3, 2);
    }

    private Plan plan(String name, int days, int fee, int quota) {
        Plan p = metadata.create(Plan.class);
        p.setName(name);
        p.setDays(days);
        p.setFee(BigDecimal.valueOf(fee));
        p.setQuota(quota);
        em.persist(p);
        return p;
    }

    private void create(String name, String suffix, Plan plan, int ago, int... daysAgo) {
        LocalDate today = LocalDate.now(clock);
        LocalDate start = today.minusDays(ago);
        Member member = metadata.create(Member.class);
        member.setFullName(name);
        member.setPhone("+700000000" + suffix);
        member.setRegisteredOn(start);
        em.persist(member);

        Membership pass = metadata.create(Membership.class);
        pass.setHolder(member);
        pass.setPlan(plan);
        pass.setTariffName(plan.getName());
        pass.setStartsOn(start);
        pass.setEndsOn(PassRules.lastDay(start, plan.getDays()));
        pass.setSoldOn(start);
        pass.setAmount(plan.getFee());
        pass.setQuota(plan.getQuota());
        pass.setRemaining(plan.getQuota() - daysAgo.length);
        em.persist(pass);
        for (int n : daysAgo) {
            Visit visit = metadata.create(Visit.class);
            visit.setMembership(pass);
            visit.setEnteredAt(today.minusDays(n).atTime(10 + n % 10, 15));
            visit.setOperatorName("coach");
            em.persist(visit);
        }
    }
}
