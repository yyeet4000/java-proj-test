package kg.tunduk.cvscan.candidate.testsupport;

import kg.tunduk.cvscan.candidate.application.port.out.StatusHistoryRepositoryPort;
import kg.tunduk.cvscan.candidate.domain.StatusHistory;
import org.springframework.dao.TransientDataAccessResourceException;

import java.util.List;

public final class FailureAwareStatusHistoryRepository
        implements StatusHistoryRepositoryPort {

    private final StatusHistoryRepositoryPort delegate;
    private final FailureSwitches switches;

    public FailureAwareStatusHistoryRepository(
            StatusHistoryRepositoryPort delegate,
            FailureSwitches switches
    ) {
        this.delegate = delegate;
        this.switches = switches;
    }

    @Override
    public void save(StatusHistory history) {
        if (switches.shouldFailHistorySave()) {
            throw new TransientDataAccessResourceException(
                    "Injected status-history database failure"
            );
        }
        delegate.save(history);
    }

    @Override
    public List<StatusHistory> findByCandidateId(String candidateId) {
        return delegate.findByCandidateId(candidateId);
    }
}
