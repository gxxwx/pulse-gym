package ru.gym.pulse.security;

import io.jmix.security.model.EntityAttributePolicyAction;
import io.jmix.security.model.EntityPolicyAction;
import io.jmix.security.role.annotation.*;
import io.jmix.securityflowui.role.annotation.*;
import ru.gym.pulse.entity.*;

@ResourceRole(name = "Администратор", code = "gym-admin", scope = "UI")
public interface AdminRole {
    @ViewPolicy(viewIds = {"Dashboard", "Members", "Plans", "Passes", "Visits", "Reports"})
    @MenuPolicy(menuIds = {"Dashboard", "Members", "Plans", "Passes", "Visits", "Reports"})
    @SpecificPolicy(resources = {"pulse.manage", "pulse.attend"})
    void operations();

    @EntityPolicy(entityClass = Member.class, actions = {EntityPolicyAction.READ, EntityPolicyAction.CREATE, EntityPolicyAction.UPDATE})
    @EntityAttributePolicy(entityClass = Member.class, attributes = "*", action = EntityAttributePolicyAction.MODIFY)
    void member();

    @EntityPolicy(entityClass = Membership.class, actions = EntityPolicyAction.READ)
    @EntityAttributePolicy(entityClass = Membership.class, attributes = "*", action = EntityAttributePolicyAction.VIEW)
    void membership();

    @EntityPolicy(entityClass = Visit.class, actions = EntityPolicyAction.READ)
    @EntityAttributePolicy(entityClass = Visit.class, attributes = "*", action = EntityAttributePolicyAction.VIEW)
    void visit();

    @EntityPolicy(entityClass = Plan.class, actions = {EntityPolicyAction.READ, EntityPolicyAction.CREATE, EntityPolicyAction.UPDATE})
    @EntityAttributePolicy(entityClass = Plan.class, attributes = "*", action = EntityAttributePolicyAction.MODIFY)
    void plan();
}
