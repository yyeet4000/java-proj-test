package kg.tunduk.cvscan.candidate.application;

import kg.tunduk.cvscan.candidate.application.port.out.CandidateRepositoryPort;
import kg.tunduk.cvscan.candidate.application.port.out.StatusEventOutboxPort;
import kg.tunduk.cvscan.candidate.application.port.out.StatusHistoryRepositoryPort;
import kg.tunduk.cvscan.candidate.application.service.CandidateStatusService;
import kg.tunduk.cvscan.candidate.domain.Candidate;
import kg.tunduk.cvscan.candidate.domain.CandidateProfile;
import kg.tunduk.cvscan.candidate.domain.CandidateStatus;
import kg.tunduk.cvscan.candidate.domain.StatusTransitionPolicy;
import kg.tunduk.cvscan.candidate.domain.Verdict;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CandidateStatusServiceTest {

    @Mock
    CandidateRepositoryPort candidateRepository;
    @Mock
    StatusHistoryRepositoryPort historyRepository;
    @Mock
    StatusEventOutboxPort outboxPort;

    @Test
    void successfulTransitionWritesCandidateHistoryAndOutbox() {
        Instant now = Instant.parse("2026-06-24T09:00:00Z");
        Candidate candidate = Candidate.create(
                "status-unit",
                profile(),
                Instant.parse("2026-06-23T09:00:00Z")
        );
        when(candidateRepository.findByIdForUpdate("status-unit"))
                .thenReturn(Optional.of(candidate));
        when(candidateRepository.save(candidate)).thenReturn(candidate);

        CandidateStatusService service = new CandidateStatusService(
                candidateRepository,
                historyRepository,
                outboxPort,
                new StatusTransitionPolicy(),
                Clock.fixed(now, ZoneOffset.UTC)
        );

        Candidate result = service.changeStatus(
                "status-unit", CandidateStatus.IN_REVIEW, "review"
        );

        assertThat(result.getStatus()).isEqualTo(CandidateStatus.IN_REVIEW);
        verify(candidateRepository).save(candidate);
        verify(historyRepository).save(any());
        ArgumentCaptor<kg.tunduk.cvscan.candidate.domain.CandidateStatusChanged> event =
                ArgumentCaptor.forClass(
                        kg.tunduk.cvscan.candidate.domain.CandidateStatusChanged.class
                );
        verify(outboxPort).enqueue(event.capture());
        assertThat(event.getValue().fromStatus()).isEqualTo(CandidateStatus.NEW);
        assertThat(event.getValue().toStatus()).isEqualTo(CandidateStatus.IN_REVIEW);
        assertThat(event.getValue().changedAt()).isEqualTo(now);
    }

    private CandidateProfile profile() {
        return new CandidateProfile(
                "Status Candidate", "status@example.com", null,
                "java-middle", null, null, null, null,
                null, null, Verdict.FIT, null,
                List.of(), List.of(), List.of()
        );
    }
}
