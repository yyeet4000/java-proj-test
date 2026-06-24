package kg.tunduk.cvscan.candidate.application.port.out;

import kg.tunduk.cvscan.candidate.domain.CandidateStatusChanged;

public interface StatusEventOutboxPort {

    void enqueue(CandidateStatusChanged event);
}
