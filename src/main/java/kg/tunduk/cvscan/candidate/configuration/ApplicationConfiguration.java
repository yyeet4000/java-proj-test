package kg.tunduk.cvscan.candidate.configuration;

import kg.tunduk.cvscan.candidate.domain.StatusTransitionPolicy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class ApplicationConfiguration {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    StatusTransitionPolicy statusTransitionPolicy() {
        return new StatusTransitionPolicy();
    }
}
