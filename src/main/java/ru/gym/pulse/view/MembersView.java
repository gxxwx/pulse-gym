package ru.gym.pulse.view;

import com.vaadin.flow.component.html.*;
import com.vaadin.flow.router.Route;
import io.jmix.flowui.view.*;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.textfield.TextField;
import ru.gym.pulse.entity.Member;
import java.util.List;

@Route(value = "members", layout = MainView.class)
@ViewController("Members")
@ViewDescriptor("members.xml")
public class MembersView extends ClubPage {

    private final Grid<Member> grid = table();
    private final Span count = new Span();
    private TextField find;
    private List<Member> rows;

    @Subscribe
    public void onInit(InitEvent e) {
        find = search("ФИО или телефон", this::filter);
        var add = primary("Новый клиент", () -> edit(null));
        add.setVisible(rights.isAdmin());
        grid.addColumn(Member::getFullName).setHeader("ФИО").setAutoWidth(true).setSortable(true);
        grid.addColumn(Member::getPhone).setHeader("Телефон").setAutoWidth(true);
        grid.addColumn(m -> DATE.format(m.getRegisteredOn())).setHeader("Регистрация")
                .setComparator(Member::getRegisteredOn).setAutoWidth(true);
        if (rights.isAdmin()) grid.addComponentColumn(m -> action("Изменить", () -> edit(m))).setAutoWidth(true);
        host.add(heading("Клиенты", "Контакты и даты регистрации", add),
                box("panel", box("toolbar", find, count), grid));
    }

    @Subscribe
    public void onBeforeShow(BeforeShowEvent e) { reload(); }

    private void reload() { rows = club.members(); filter(); }
    private void filter() {
        showRows(grid, rows.stream().filter(m -> matches(find, m.getFullName(), m.getPhone())).toList(), count);
    }

    private void edit(Member m) {
        TextField name = new TextField("ФИО");
        TextField phone = new TextField("Телефон");
        name.setMaxLength(140);
        phone.setPlaceholder("+7 900 000 00 00");
        if (m != null) {
            name.setValue(m.getFullName());
            phone.setValue(m.getPhone());
        }
        form(m == null ? "Новый клиент" : "Карточка клиента", "Сохранить", () -> {
            club.saveMember(m == null ? null : m.getId(), name.getValue(), phone.getValue());
            success("Данные клиента сохранены");
        }, this::reload, name, phone);
    }
}
