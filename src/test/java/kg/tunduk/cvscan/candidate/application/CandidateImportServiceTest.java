package kg.tunduk.cvscan.candidate.application;

import kg.tunduk.cvscan.candidate.application.command.ImportCandidateCommand;
import kg.tunduk.cvscan.candidate.application.model.ImportResult;
import kg.tunduk.cvscan.candidate.application.port.out.CandidateRepositoryPort;
import kg.tunduk.cvscan.candidate.application.port.out.ProcessedEventRepositoryPort;
import kg.tunduk.cvscan.candidate.application.service.CandidateImportService;
import kg.tunduk.cvscan.candidate.domain.Candidate;
import kg.tunduk.cvscan.candidate.domain.CandidateProfile;
import kg.tunduk.cvscan.candidate.domain.Verdict;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CandidateImportServiceTest {

    private static final Instant NOW = Instant.parse("2026-06-24T08:00:00Z");

    @Mock
    private ProcessedEventRepositoryPort processedEventRepository;

    @Mock
    private CandidateRepositoryPort candidateRepository;

    private CandidateImportService service;

    @BeforeEach
    void setUp() {
        service = new CandidateImportService(
                processedEventRepository,
                candidateRepository,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
    }

    @Test
    void duplicateBusinessEventDoesNotCreateCandidate() {
        ImportCandidateCommand command = command();
        when(processedEventRepository.tryRegister(
                command.eventId(), command.candidateId(),
                command.parsedAt(), NOW
        )).thenReturn(false);

        ImportResult result = service.importCandidate(command);

        assertThat(result).isEqualTo(ImportResult.DUPLICATE_IGNORED);
        verify(candidateRepository, never()).save(any());
        verify(candidateRepository, never()).existsById(any());
    }

    @Test
    void newEventCreatesCandidateWithNewStatus() {
        ImportCandidateCommand command = command();
        when(processedEventRepository.tryRegister(
                command.eventId(), command.candidateId(),
                command.parsedAt(), NOW
        )).thenReturn(true);
        when(candidateRepository.existsById(command.candidateId())).thenReturn(false);
        when(candidateRepository.existsByEmailIgnoreCase(command.profile().email()))
                .thenReturn(false);
        when(candidateRepository.save(any(Candidate.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ImportResult result = service.importCandidate(command);

        assertThat(result).isEqualTo(ImportResult.IMPORTED);
        verify(candidateRepository).save(any(Candidate.class));
    }

    private ImportCandidateCommand command() {
        return new ImportCandidateCommand(
                UUID.fromString("550e8400-e29b-41d4-a716-446655440000"),
                "unit-candidate",
                Instant.parse("2026-06-04T10:00:00Z"),
                new CandidateProfile(
                        "Unit Candidate",
                        "unit@example.com",
                        null,
                        "java-middle",
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        Verdict.FIT,
                        null,
                        List.of(),
                        List.of(),
                        List.of()
                )
        );
    }
}
