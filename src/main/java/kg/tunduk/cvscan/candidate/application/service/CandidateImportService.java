package kg.tunduk.cvscan.candidate.application.service;

import kg.tunduk.cvscan.candidate.application.command.ImportCandidateCommand;
import kg.tunduk.cvscan.candidate.application.exception.CandidateAlreadyExistsException;
import kg.tunduk.cvscan.candidate.application.exception.DuplicateEmailException;
import kg.tunduk.cvscan.candidate.application.exception.NonRetryableKafkaEventException;
import kg.tunduk.cvscan.candidate.application.model.ImportResult;
import kg.tunduk.cvscan.candidate.application.port.in.ImportCandidateUseCase;
import kg.tunduk.cvscan.candidate.application.port.out.CandidateRepositoryPort;
import kg.tunduk.cvscan.candidate.application.port.out.ProcessedEventRepositoryPort;
import kg.tunduk.cvscan.candidate.domain.Candidate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

@Service
@RequiredArgsConstructor
public class CandidateImportService implements ImportCandidateUseCase {

    private final ProcessedEventRepositoryPort processedEventRepository;
    private final CandidateRepositoryPort candidateRepository;
    private final Clock clock;

    @Override
    @Transactional
    public ImportResult importCandidate(ImportCandidateCommand command) {
        boolean registered = processedEventRepository.tryRegister(
                command.eventId(),
                command.candidateId(),
                command.parsedAt(),
                clock.instant()
        );

        if (!registered) {
            return ImportResult.DUPLICATE_IGNORED;
        }

        if (candidateRepository.existsById(command.candidateId())) {
            throw new NonRetryableKafkaEventException(
                    "Кандидат с id '" + command.candidateId() + "' уже существует"
            );
        }
        if (candidateRepository.existsByEmailIgnoreCase(command.profile().email())) {
            throw new NonRetryableKafkaEventException(
                    "Кандидат с email '" + command.profile().email() + "' уже существует"
            );
        }

        try {
            Candidate candidate = Candidate.create(
                    command.candidateId(),
                    command.profile(),
                    command.parsedAt()
            );
            candidateRepository.save(candidate);
            return ImportResult.IMPORTED;
        } catch (DuplicateEmailException | CandidateAlreadyExistsException exception) {
            throw new NonRetryableKafkaEventException(exception.getMessage(), exception);
        }
    }
}
