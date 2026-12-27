package ru.gym.pulse.view;

import com.vaadin.flow.component.html.*;
import com.vaadin.flow.router.Route;
import io.jmix.flowui.view.*;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.textfield.*;
import ru.gym.pulse.entity.Plan;
import java.util.List;

@Route(value = "plans", layout = MainView.class)
@ViewController("Plans")
@ViewDescriptor("plans.xml")
public class PlansView extends ClubPage {

    private final Grid<Plan> grid = table();
    private final Span count = new Span();
    private TextField find;
    private List<Plan> rows;

    @Subscribe
    public void onInit(InitEvent e) {
        find = search("Название тарифа", this::filter);
        grid.addColumn(Plan::getName).setHeader("Тариф").setAutoWidth(true).setSortable(true);
        grid.addColumn(Plan::getDays).setHeader("Дней").setAutoWidth(true).setSortable(true);
        grid.addColumn(Plan::getQuota).setHeader("Посещений").setAutoWidth(true).setSortable(true);
        grid.addColumn(p -> money(p.getFee())).setHeader("Цена").setComparator(Plan::getFee).setAutoWidth(true);
        grid.addComponentColumn(p -> action("Изменить", () -> edit(p))).setAutoWidth(true);
        host.add(heading("Тарифы", "Новые условия применяются к следующим продажам",
                        primary("Новый тариф", () -> edit(null))),
                box("panel", box("toolbar", find, count), grid));
    }

    @Subscribe
    public void onBeforeShow(BeforeShowEvent e) { reload(); }
    private void reload() { rows = club.plans(); filter(); }
    private void filter() {
        showRows(grid, rows.stream().filter(p -> matches(find, p.getName())).toList(), count);
    }

    private void edit(Plan p) {
        var name = new TextField("Название");
        name.setMaxLength(80);
        var days = new IntegerField("Срок в днях");
        var quota = new IntegerField("Количество посещений");
        var price = new BigDecimalField("Цена в рублях");
        price.setLocale(RU);
        if (p != null) {
            name.setValue(p.getName());
            days.setValue(p.getDays());
            quota.setValue(p.getQuota());
            price.setValue(p.getFee());
        }
        form(p == null ? "Новый тариф" : "Изменить тариф", "Сохранить", () -> {
            club.savePlan(p == null ? null : p.getId(), name.getValue(), days.getValue(),
                    price.getValue(), quota.getValue());
            success("Тариф сохранён");
        }, this::reload, name, days, quota, price);
    }
}
