package ru.gym.pulse.view;

import com.vaadin.flow.component.html.*;
import com.vaadin.flow.router.Route;
import io.jmix.flowui.view.*;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.notification.Notification;
import io.jmix.flowui.backgroundtask.*;
import org.springframework.beans.factory.annotation.Autowired;
import ru.gym.pulse.service.ReminderService;
import ru.gym.pulse.service.ReminderService.Reminder;
import ru.gym.pulse.domain.PassRules.Status;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.time.LocalDate;
import com.vaadin.flow.shared.Registration;

@Route(value = "dashboard", layout = MainView.class)
@ViewController("Dashboard")
@ViewDescriptor("dashboard.xml")
public class DashboardView extends ClubPage {

    @Autowired private BackgroundWorker worker;
    @Autowired private ReminderService reminders;
    private Div notice;
    private Registration poll;
    private LocalDate lastNoticeDay;
    private long lastCount;

    @Subscribe
    public void onInit(InitEvent e) {
        host.addAttachListener(attach -> {
            UI ui = attach.getUI();
            int previous = ui.getPollInterval();
            ui.setPollInterval(60_000);
            poll = ui.addPollListener(tick -> {
                if (host.isAttached()) updateDashboard();
            });
            host.addDetachListener(detach -> {
                if (poll != null) poll.remove();
                ui.setPollInterval(previous);
            });
        });
    }

    @Subscribe
    public void onReady(ReadyEvent event) { updateDashboard(); }

    private void updateDashboard() {
        host.removeAll();
        var today = club.today();
        var all = club.passes();
        var recent = club.visits(today.minusDays(6), today);
        long active = all.stream().filter(p -> p.status().canEnter()).count();
        long ending = all.stream().filter(p -> p.status() == Status.ENDING).count();
        long count = recent.stream().filter(v -> v.time().toLocalDate().equals(today)).count();
        var open = primary("Отметить вход", () -> UI.getCurrent().navigate(PassesView.class));
        var title = box("hero", box("hero-copy",
                        tag(today.format(DateTimeFormatter.ofPattern("d MMMM yyyy · EEEE", RU)), "eyebrow"),
                        new H2("Клуб сегодня"), open), box("hero-mark"));
        var stats = box("metrics",
                metric("Действуют", String.valueOf(active), "абонементов с остатком"),
                metric("Входы сегодня", String.valueOf(count), "за 7 дней — " + recent.size()),
                metric("Скоро истекают", String.valueOf(ending), "сегодня и в ближайшие 3 дня"));
        notice = box("notice-list", new Span("Проверяем сроки…"));
        var recentBox = box("panel minimal", new H3("Последние входы"));
        if (recent.isEmpty()) recentBox.add(new Paragraph("За неделю посещений пока нет"));
        recent.stream().limit(5).forEach(v -> recentBox.add(box("person",
                box("identity", new Span(v.member()), tag(v.tariff(), "muted")),
                tag(DateTimeFormatter.ofPattern("dd.MM · HH:mm").format(v.time()), "muted"))));
        host.add(title, stats, box("split", box("panel minimal", new H3("Напоминания"), notice), recentBox));
        worker.handle(new BackgroundTask<Void, List<Reminder>>(20, this) {
            @Override public List<Reminder> run(TaskLifeCycle<Void> life) { return reminders.current(); }
            @Override public void done(List<Reminder> rows) { showReminders(rows); }
            @Override public boolean handleException(Exception ex) {
                notice.setText("Не удалось обновить напоминания. Откройте обзор повторно.");
                return true;
            }
        }).execute();
    }

    private void showReminders(List<Reminder> rows) {
        notice.removeAll();
        if (rows.isEmpty()) notice.add(new Paragraph("В ближайшие три дня абонементы не заканчиваются"));
        long three = rows.stream().filter(r -> r.days() == 3).count();
        LocalDate today = club.today();
        if (three > 0 && (three != lastCount || !today.equals(lastNoticeDay))) {
            String message = three == 1 ? "Абонемент истекает через 3 дня · "
                    + rows.stream().filter(r -> r.days() == 3).findFirst().orElseThrow().name()
                    : "Абонементов со сроком до " + DATE.format(today.plusDays(3)) + " — " + three;
            Notification.show(message, 5000, Notification.Position.BOTTOM_END);
        }
        lastNoticeDay = today;
        lastCount = three;
        for (Reminder r : rows) {
            String label = r.days() == 0 ? "Сегодня" : r.days() == 1 ? "Завтра" : "Через " + r.days() + " дня";
            notice.add(box("person", box("identity", new Span(r.name()), tag(r.tariff() + " · "
                    + DATE.format(r.ends()) + " · " + r.phone(), "muted")), tag(label, "badge ENDING")));
        }
    }
}
