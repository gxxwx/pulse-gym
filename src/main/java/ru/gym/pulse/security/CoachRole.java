package ru.gym.pulse.security;

import io.jmix.security.model.EntityAttributePolicyAction;
import io.jmix.security.model.EntityPolicyAction;
import io.jmix.security.role.annotation.*;
import io.jmix.securityflowui.role.annotation.*;
import ru.gym.pulse.entity.*;

@ResourceRole(name = "Тренер", code = "gym-coach", scope = "UI")
public interface CoachRole {
    @ViewPolicy(viewIds = {"Dashboard", "Members", "Passes", "Visits"})
    @MenuPolicy(menuIds = {"Dashboard", "Members", "Passes", "Visits"})
    @SpecificPolicy(resources = {"pulse.attend"})
    void operations();

    @EntityPolicy(entityClass = Member.class, actions = EntityPolicyAction.READ)
    @EntityAttributePolicy(entityClass = Member.class, attributes = "*", action = EntityAttributePolicyAction.VIEW)
    void member();

    @EntityPolicy(entityClass = Membership.class, actions = EntityPolicyAction.READ)
    @EntityAttributePolicy(entityClass = Membership.class, attributes = {"id", "holder", "tariffName", "startsOn", "endsOn", "quota", "remaining"}, action = EntityAttributePolicyAction.VIEW)
    void membership();

    @EntityPolicy(entityClass = Visit.class, actions = EntityPolicyAction.READ)
    @EntityAttributePolicy(entityClass = Visit.class, attributes = "*", action = EntityAttributePolicyAction.VIEW)
    void visit();
}
