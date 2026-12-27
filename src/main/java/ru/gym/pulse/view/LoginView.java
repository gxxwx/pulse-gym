package ru.gym.pulse.view;

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.textfield.*;
import com.vaadin.flow.router.Route;
import io.jmix.core.security.AccessDeniedException;
import io.jmix.flowui.view.*;
import io.jmix.securityflowui.authentication.AuthDetails;
import io.jmix.securityflowui.authentication.LoginViewSupport;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.AuthenticationException;

import java.util.Locale;

@Route("login")
@ViewController("LoginView")
@ViewDescriptor("login.xml")
public class LoginView extends StandardView {
    @Autowired private LoginViewSupport support;
    @ViewComponent private Div host;

    @Subscribe
    public void onInit(InitEvent event) {
        var brand = new Span("ПУЛЬС");
        brand.addClassName("login-brand");
        var name = new TextField("Логин");
        name.setId("username");
        name.setWidthFull();
        name.setAutofocus(true);
        var password = new PasswordField("Пароль");
        password.setId("password");
        password.setWidthFull();
        var error = new Span();
        error.addClassName("error");
        error.setVisible(false);
        var button = new Button("Войти", e -> {
            if (name.getValue().isBlank() || password.isEmpty()) {
                error.setText("Укажите логин и пароль");
                error.setVisible(true);
                return;
            }
            try {
                support.authenticate(AuthDetails.of(name.getValue().strip(), password.getValue())
                        .withLocale(Locale.forLanguageTag("ru")));
            } catch (AuthenticationException | AccessDeniedException ex) {
                error.setText("Проверьте логин и пароль");
                error.setVisible(true);
                password.clear();
                password.focus();
            }
        });
        button.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        button.addClickShortcut(Key.ENTER);
        button.setWidthFull();
        var card = new Div(brand, new H2("Вход в клуб"), new Paragraph("Кабинет сотрудника спортзала"),
                name, password, error, button);
        card.addClassName("login-card");
        host.add(card);
    }
}
