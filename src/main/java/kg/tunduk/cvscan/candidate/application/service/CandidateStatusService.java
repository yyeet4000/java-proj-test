package kg.tunduk.cvscan.candidate.application.service;

import kg.tunduk.cvscan.candidate.application.exception.CandidateNotFoundException;
import kg.tunduk.cvscan.candidate.application.port.in.CandidateStatusUseCase;
import kg.tunduk.cvscan.candidate.application.port.out.CandidateRepositoryPort;
import kg.tunduk.cvscan.candidate.application.port.out.StatusEventOutboxPort;
import kg.tunduk.cvscan.candidate.application.port.out.StatusHistoryRepositoryPort;
import kg.tunduk.cvscan.candidate.domain.Candidate;
import kg.tunduk.cvscan.candidate.domain.CandidateStatus;
import kg.tunduk.cvscan.candidate.domain.CandidateStatusChanged;
import kg.tunduk.cvscan.candidate.domain.StatusHistory;
import kg.tunduk.cvscan.candidate.domain.StatusTransition;
import kg.tunduk.cvscan.candidate.domain.StatusTransitionPolicy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CandidateStatusService implements CandidateStatusUseCase {

    private final CandidateRepositoryPort candidateRepository;
    private final StatusHistoryRepositoryPort historyRepository;
    private final StatusEventOutboxPort statusEventOutbox;
    private final StatusTransitionPolicy transitionPolicy;
    private final Clock clock;

    @Override
    @Transactional
    public Candidate changeStatus(
            String id,
            CandidateStatus targetStatus,
            String comment
    ) {
        Candidate candidate = candidateRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new CandidateNotFoundException(id));

        Instant changedAt = clock.instant();
        StatusTransition transition = candidate.changeStatus(
                targetStatus,
                changedAt,
                transitionPolicy
        );

        Candidate saved = candidateRepository.save(candidate);
        historyRepository.save(new StatusHistory(
                UUID.randomUUID(),
                id,
                transition.fromStatus(),
                transition.toStatus(),
                comment,
                changedAt
        ));

        statusEventOutbox.enqueue(new CandidateStatusChanged(
                UUID.randomUUID(),
                id,
                transition.fromStatus(),
                transition.toStatus(),
                changedAt
        ));

        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public List<StatusHistory> getHistory(String id) {
        if (!candidateRepository.existsById(id)) {
            throw new CandidateNotFoundException(id);
        }
        return historyRepository.findByCandidateId(id);
    }
}
