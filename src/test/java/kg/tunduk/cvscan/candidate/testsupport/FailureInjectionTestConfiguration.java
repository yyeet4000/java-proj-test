package kg.tunduk.cvscan.candidate.testsupport;

import kg.tunduk.cvscan.candidate.application.port.out.ProcessedEventRepositoryPort;
import kg.tunduk.cvscan.candidate.application.port.out.StatusHistoryRepositoryPort;
import kg.tunduk.cvscan.candidate.infrastructure.persistence.adapter.ProcessedEventRepositoryAdapter;
import kg.tunduk.cvscan.candidate.infrastructure.persistence.adapter.StatusHistoryRepositoryAdapter;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@TestConfiguration(proxyBeanMethods = false)
public class FailureInjectionTestConfiguration {

    @Bean
    FailureSwitches failureSwitches() {
        return new FailureSwitches();
    }

    @Bean
    @Primary
    StatusHistoryRepositoryPort failureAwareHistoryRepository(
            StatusHistoryRepositoryAdapter delegate,
            FailureSwitches switches
    ) {
        return new FailureAwareStatusHistoryRepository(delegate, switches);
    }

    @Bean
    @Primary
    ProcessedEventRepositoryPort transientFailureProcessedEventRepository(
            ProcessedEventRepositoryAdapter delegate,
            FailureSwitches switches
    ) {
        return new TransientFailureProcessedEventRepository(delegate, switches);
    }
}
