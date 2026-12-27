package ru.gym.pulse;

import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.component.page.Push;
import com.vaadin.flow.theme.Theme;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.scheduling.annotation.EnableScheduling;

import javax.sql.DataSource;
import java.time.Clock;
import java.time.ZoneId;

@SpringBootApplication
@EnableScheduling
@Push
@Theme("pulse")
public class PulseApplication implements AppShellConfigurator {
    public static void main(String[] args) {
        SpringApplication.run(PulseApplication.class, args);
    }

    @Bean @Primary @ConfigurationProperties("main.datasource")
    DataSourceProperties dataSourceProperties() { return new DataSourceProperties(); }

    @Bean @Primary @ConfigurationProperties("main.datasource.hikari")
    DataSource dataSource(DataSourceProperties properties) {
        return properties.initializeDataSourceBuilder().build();
    }

    @Bean
    Clock clubClock() { return Clock.system(ZoneId.of("Europe/Moscow")); }
}
