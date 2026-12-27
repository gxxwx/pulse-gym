package ru.gym.pulse.view;

import com.vaadin.flow.component.html.*;
import com.vaadin.flow.router.Route;
import io.jmix.flowui.view.*;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.UI;
import ru.gym.pulse.service.ClubService.VisitRow;
import java.util.List;

@Route(value = "visits", layout = MainView.class)
@ViewController("Visits")
@ViewDescriptor("visits.xml")
public class VisitsView extends ClubPage {

    private final Grid<VisitRow> grid = table();
    private final Span count = new Span();
    private TextField find;
    private DatePicker from, to;
    private List<VisitRow> rows;

    @Subscribe
    public void onInit(InitEvent e) {
        find = search("ФИО или телефон", this::filter);
        from = date("С", club.today().minusDays(29));
        to = date("По", club.today());
        grid.addColumn(v -> MOMENT.format(v.time())).setHeader("Дата и время")
                .setComparator(VisitRow::time).setAutoWidth(true);
        grid.addColumn(VisitRow::member).setHeader("Клиент").setAutoWidth(true);
        grid.addColumn(VisitRow::tariff).setHeader("Тариф").setAutoWidth(true);
        grid.addColumn(VisitRow::operator).setHeader("Отметил").setAutoWidth(true);
        host.add(heading("Журнал посещений", "Время входа по Москве",
                        primary("Выбрать абонемент", () -> UI.getCurrent().navigate(PassesView.class))),
                box("panel", box("toolbar", from, to, primary("Показать", this::reload)),
                        box("toolbar", find, count), grid));
    }

    @Subscribe
    public void onBeforeShow(BeforeShowEvent e) { reload(); }
    private void reload() { rows = club.visits(from.getValue(), to.getValue()); filter(); }
    private void filter() {
        showRows(grid, rows.stream().filter(v -> matches(find, v.member(), v.phone())).toList(), count);
    }
}
