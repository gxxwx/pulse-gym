package ru.gym.pulse.security;

import io.jmix.securitydata.user.AbstractDatabaseUserRepository;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import ru.gym.pulse.entity.User;

@Primary
@Component("UserRepository")
public class DatabaseUserRepository extends AbstractDatabaseUserRepository<User> {
    @Override protected Class<User> getUserClass() { return User.class; }

    @Override
    protected void initSystemUser(User systemUser) {
        systemUser.setAuthorities(getGrantedAuthoritiesBuilder()
                .addResourceRole(SystemRole.CODE).build());
    }

    @Override protected void initAnonymousUser(User visitor) {}
}
