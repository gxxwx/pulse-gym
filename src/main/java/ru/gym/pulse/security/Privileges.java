package ru.gym.pulse.security;

import io.jmix.core.AccessManager;
import io.jmix.core.accesscontext.SpecificOperationAccessContext;
import org.springframework.stereotype.Component;

@Component
public class Privileges {
    private final AccessManager access;
    public Privileges(AccessManager access) { this.access = access; }

    private boolean allowed(String permission) {
        var context = new SpecificOperationAccessContext(permission);
        access.applyRegisteredConstraints(context);
        return context.isPermitted();
    }

    public boolean isAdmin() { return allowed("pulse.manage"); }
    public void requireAdmin() { require("pulse.manage"); }
    public void requireStaff() { require("pulse.attend"); }

    private void require(String code) {
        if (!allowed(code)) throw new SecurityException("Для этой операции недостаточно прав");
    }
}
