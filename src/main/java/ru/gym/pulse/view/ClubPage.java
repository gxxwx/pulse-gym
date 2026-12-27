package ru.gym.pulse.view;

import com.vaadin.flow.component.*;
import com.vaadin.flow.component.button.*;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.*;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import io.jmix.flowui.view.*;
import org.springframework.beans.factory.annotation.Autowired;
import ru.gym.pulse.security.Privileges;
import ru.gym.pulse.service.ClubService;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

abstract class ClubPage extends StandardView {
    @ViewComponent protected Div host;
    @Autowired protected ClubService club;
    @Autowired protected Privileges rights;

    protected static final Locale RU = Locale.forLanguageTag("ru-RU");
    protected static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    protected static final DateTimeFormatter MOMENT = DateTimeFormatter.ofPattern("dd.MM.yyyy  HH:mm");

    protected String money(BigDecimal amount) {
        NumberFormat f = NumberFormat.getNumberInstance(RU);
        f.setMaximumFractionDigits(2);
        return f.format(amount) + " ₽";
    }

    protected Div box(String css, Component... components) {
        Div div = new Div(components);
        div.addClassNames(css.split(" "));
        return div;
    }

    protected Span tag(String text, String css) {
        Span span = new Span(text);
        span.addClassNames(css.split(" "));
        return span;
    }

    protected Button primary(String label, Runnable run) {
        var b = new Button(label, e -> guarded(run));
        b.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        return b;
    }

    protected Button action(String label, Runnable run) {
        var b = new Button(label, e -> guarded(run));
        b.addThemeVariants(ButtonVariant.LUMO_SMALL);
        return b;
    }

    protected void guarded(Runnable run) {
        try {
            run.run();
        } catch (IllegalArgumentException | SecurityException ex) {
            var n = Notification.show(ex.getMessage(), 4500, Notification.Position.TOP_CENTER);
            n.addThemeVariants(NotificationVariant.LUMO_ERROR);
        }
    }

    protected void success(String text) {
        Notification.show(text, 3000, Notification.Position.BOTTOM_CENTER)
                .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
    }

    protected TextField search(String label, Runnable filter) {
        TextField find = new TextField();
        find.setAriaLabel(label);
        find.setPlaceholder(label);
        find.setClearButtonVisible(true);
        find.setPrefixComponent(VaadinIcon.SEARCH.create());
        find.setValueChangeMode(ValueChangeMode.EAGER);
        find.addClassName("search");
        find.addValueChangeListener(e -> filter.run());
        return find;
    }

    protected boolean matches(TextField field, String... values) {
        String q = field.getValue().strip().toLowerCase(RU);
        if (q.isEmpty()) return true;
        String line = String.join(" ", values).toLowerCase(RU);
        if (line.contains(q)) return true;
        if (!q.matches("[0-9+ ()-]+")) return false;
        String number = q.replaceAll("[^0-9]", "");
        if (number.startsWith("8") && number.length() == 11) number = "7" + number.substring(1);
        return !number.isEmpty() && line.contains(number);
    }

    protected DatePicker date(String label, LocalDate value) {
        DatePicker picker = new DatePicker(label);
        picker.setLocale(RU);
        picker.setI18n(new DatePicker.DatePickerI18n()
                .setMonthNames(List.of("Январь","Февраль","Март","Апрель","Май","Июнь",
                        "Июль","Август","Сентябрь","Октябрь","Ноябрь","Декабрь"))
                .setWeekdays(List.of("Воскресенье","Понедельник","Вторник","Среда","Четверг","Пятница","Суббота"))
                .setWeekdaysShort(List.of("Вс","Пн","Вт","Ср","Чт","Пт","Сб"))
                .setFirstDayOfWeek(1).setToday("Сегодня").setCancel("Отмена").setDateFormat("dd.MM.yyyy"));
        picker.setValue(value);
        return picker;
    }

    protected <T> Grid<T> table() {
        Grid<T> grid = new Grid<>();
        grid.addThemeVariants(GridVariant.LUMO_NO_BORDER, GridVariant.LUMO_ROW_STRIPES);
        grid.setSelectionMode(Grid.SelectionMode.NONE);
        grid.setAllRowsVisible(true);
        grid.addClassName("data-table");
        return grid;
    }

    protected <T> void showRows(Grid<T> grid, List<T> rows, Span count) {
        grid.setItems(rows);
        grid.setAllRowsVisible(rows.size() <= 15);
        if (rows.size() > 15) grid.setHeight("560px");
        count.setText(rows.isEmpty() ? "Нет записей по заданным условиям" : "Записей в списке — " + rows.size());
    }

    protected Div heading(String title, String hint, Component... actions) {
        return box("page-heading", box("intro", new H2(title), new Paragraph(hint)), box("controls", actions));
    }

    protected Div metric(String title, String value, String hint) {
        return box("metric", tag(title, "eyebrow"), new H2(value), tag(hint, "muted"));
    }

    protected void form(String title, String label, Runnable submit, Runnable reload, Component... content) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(title);
        dialog.setWidth("460px");
        dialog.setCloseOnOutsideClick(false);
        dialog.add(box("form-stack", content));
        Button button = primary(label, () -> {
            submit.run();
            dialog.close();
            reload.run();
        });
        dialog.getFooter().add(new Button("Отмена", e -> dialog.close()), button);
        dialog.open();
    }
}
