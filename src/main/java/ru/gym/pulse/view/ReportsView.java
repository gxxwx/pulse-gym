package ru.gym.pulse.view;

import com.vaadin.flow.component.html.*;
import com.vaadin.flow.router.Route;
import io.jmix.flowui.view.*;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.grid.Grid;
import org.springframework.beans.factory.annotation.Autowired;
import ru.gym.pulse.service.ReportService;
import ru.gym.pulse.service.ReportService.Sales;
import java.math.BigDecimal;
import java.time.format.TextStyle;

@Route(value = "reports", layout = MainView.class)
@ViewController("Reports")
@ViewDescriptor("reports.xml")
public class ReportsView extends ClubPage {

    @Autowired private ReportService reports;
    private DatePicker from, to;
    private final Div output = box("report-content");

    @Subscribe
    public void onInit(InitEvent e) {
        from = date("С", club.today().minusDays(29));
        to = date("По", club.today());
        host.add(heading("Отчёты", "Обе даты входят в выбранный период"),
                box("panel toolbar", from, to, primary("Сформировать", this::reload)), output);
    }

    @Subscribe
    public void onBeforeShow(BeforeShowEvent e) { reload(); }

    private void reload() {
        var sales = reports.revenue(from.getValue(), to.getValue());
        var days = reports.byWeekday(from.getValue(), to.getValue());
        var total = sales.stream().map(Sales::revenue).reduce(BigDecimal.ZERO, BigDecimal::add);
        long sold = sales.stream().mapToLong(Sales::count).sum();
        int visits = days.stream().mapToInt(ReportService.Attendance::count).sum();
        int max = days.stream().mapToInt(ReportService.Attendance::count).max().orElse(0);
        output.removeAll();
        var period = DATE.format(from.getValue()) + " — " + DATE.format(to.getValue());
        var first = box("panel minimal", new H3("Выручка за период"), tag(period, "muted"),
                new H2(money(total)), tag("Продано абонементов — " + sold, "muted"));
        if (sales.isEmpty()) first.add(new Paragraph("В этом периоде продаж нет"));
        else {
            Grid<Sales> grid = table();
            grid.addColumn(s -> DATE.format(s.day())).setHeader("Продажа").setAutoWidth(true);
            grid.addColumn(Sales::count).setHeader("Кол-во").setAutoWidth(true);
            grid.addColumn(s -> money(s.revenue())).setHeader("Сумма").setAutoWidth(true);
            grid.setItems(sales);
            if (sales.size() > 10) { grid.setAllRowsVisible(false); grid.setHeight("430px"); }
            first.add(grid);
        }
        var second = box("panel minimal", new H3("Посещаемость по дням недели"),
                tag(period, "muted"), new H2(String.valueOf(visits)), tag("Входов за период", "muted"));
        for (var day : days) {
            var fill = box("bar-fill");
            fill.setWidth((max == 0 ? 0 : day.count() * 100.0 / max) + "%");
            var name = day.day().getDisplayName(TextStyle.FULL_STANDALONE, RU);
            second.add(box("bar-line", new Span(name.substring(0, 1).toUpperCase(RU) + name.substring(1)),
                    box("bar-track", fill), new Span(String.valueOf(day.count()))));
        }
        output.add(box("split", first, second));
    }
}
