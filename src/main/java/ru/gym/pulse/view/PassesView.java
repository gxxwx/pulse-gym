package ru.gym.pulse.view;

import com.vaadin.flow.component.html.*;
import com.vaadin.flow.router.Route;
import io.jmix.flowui.view.*;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.textfield.TextField;
import ru.gym.pulse.domain.PassRules;
import ru.gym.pulse.domain.PassRules.Status;
import ru.gym.pulse.entity.Member;
import ru.gym.pulse.entity.Plan;
import ru.gym.pulse.service.ClubService.PassRow;
import java.util.List;

@Route(value = "passes", layout = MainView.class)
@ViewController("Passes")
@ViewDescriptor("passes.xml")
public class PassesView extends ClubPage {

    private final Grid<PassRow> grid = table();
    private final ComboBox<Status> status = new ComboBox<>();
    private final Span count = new Span();
    private TextField find;
    private List<PassRow> rows;

    @Subscribe
    public void onInit(InitEvent e) {
        find = search("Клиент, телефон или тариф", this::filter);
        status.setItems(Status.values());
        status.setItemLabelGenerator(Status::label);
        status.setPlaceholder("Все статусы");
        status.setAriaLabel("Статус");
        status.setClearButtonVisible(true);
        status.addValueChangeListener(event -> filter());
        grid.addComponentColumn(p -> box("identity", new Span(p.member()), tag(p.phone(), "muted")))
                .setHeader("Клиент").setAutoWidth(true).setComparator(PassRow::member);
        grid.addColumn(PassRow::tariff).setHeader("Тариф").setAutoWidth(true);
        grid.addComponentColumn(p -> box("identity", new Span("до " + DATE.format(p.ends())),
                        tag("с " + DATE.format(p.starts()), "muted")))
                .setHeader("Срок").setComparator(PassRow::ends).setAutoWidth(true);
        grid.addColumn(p -> p.left() + " из " + p.quota()).setHeader("Остаток").setAutoWidth(true);
        grid.addComponentColumn(p -> tag(p.status().label(), "badge " + p.status().name()))
                .setHeader("Статус").setAutoWidth(true);
        if (rights.isAdmin()) grid.addColumn(p -> money(p.amount())).setHeader("Сумма").setAutoWidth(true);
        grid.addComponentColumn(p -> {
            var b = action("Вход", () -> confirm(p));
            b.setEnabled(p.status().canEnter());
            return b;
        }).setHeader("Отметка").setAutoWidth(true).setFrozenToEnd(true);
        var sell = primary("Продать абонемент", this::sell);
        sell.setVisible(rights.isAdmin());
        host.add(heading("Абонементы", "Для отметки посещения нажмите «Вход» в строке клиента", sell),
                box("panel", box("toolbar", find, status, count), grid));
    }

    @Subscribe
    public void onBeforeShow(BeforeShowEvent e) { reload(); }

    private void reload() { rows = club.passes(); filter(); }
    private void filter() {
        showRows(grid, rows.stream().filter(p -> matches(find, p.member(), p.phone(), p.tariff()))
                .filter(p -> status.isEmpty() || status.getValue() == p.status()).toList(), count);
    }

    private void confirm(PassRow p) {
        form("Отметить посещение", "Подтвердить вход", () -> {
            try {
                int left = club.checkIn(p.id());
                success("Вход отмечен. Осталось посещений — " + left);
            } catch (IllegalArgumentException ex) { reload(); throw ex; }
        }, this::reload, new H4(p.member()), new Span(p.tariff() + " · до " + DATE.format(p.ends())),
                new Span("После входа останется " + (p.left() - 1) + " из " + p.quota()));
    }

    private void sell() {
        var clients = club.members();
        var plans = club.plans();
        if (clients.isEmpty() || plans.isEmpty())
            throw new IllegalArgumentException("Сначала добавьте клиента и тариф");
        var member = new ComboBox<Member>("Клиент");
        member.setItems(clients);
        member.setItemLabelGenerator(m -> m.getFullName() + "  " + m.getPhone());
        member.setPlaceholder("ФИО или телефон");
        var plan = new ComboBox<Plan>("Тариф");
        plan.setItems(plans);
        plan.setItemLabelGenerator(p -> p.getName() + " · " + money(p.getFee()));
        var start = date("Первый день", club.today());
        start.setMin(club.today());
        Span summary = tag("Выберите тариф для расчёта", "summary");
        Runnable update = () -> {
            if (start.isEmpty() || plan.isEmpty()) { summary.setText("Укажите тариф и дату"); return; }
            var p = plan.getValue();
            summary.setText(money(p.getFee()) + " · посещений — " + p.getQuota() + " · до "
                    + DATE.format(PassRules.lastDay(start.getValue(), p.getDays())) + " включительно");
        };
        start.addValueChangeListener(e -> update.run());
        plan.addValueChangeListener(e -> update.run());
        form("Продажа абонемента", "Оформить продажу", () -> {
            if (member.isEmpty() || plan.isEmpty()) throw new IllegalArgumentException("Выберите клиента и тариф");
            club.sell(member.getValue().getId(), plan.getValue().getId(), start.getValue());
            find.clear();
            status.clear();
            success("Продажа записана");
        }, this::reload, member, plan, start, summary);
    }
}
