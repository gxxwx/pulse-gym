package ru.gym.pulse.security;

import io.jmix.security.role.annotation.ResourceRole;
import io.jmix.security.role.annotation.SpecificPolicy;
import io.jmix.securityflowui.role.annotation.ViewPolicy;

@ResourceRole(name = "Вход в приложение", code = "ui-minimal", scope = "UI")
public interface UiRole {
    @ViewPolicy(viewIds = {"MainView", "LoginView"})
    @SpecificPolicy(resources = "ui.loginToUi")
    void login();
}
