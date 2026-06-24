package kg.tunduk.cvscan.candidate.application.service;

import kg.tunduk.cvscan.candidate.application.exception.CandidateNotFoundException;
import kg.tunduk.cvscan.candidate.application.exception.DuplicateEmailException;
import kg.tunduk.cvscan.candidate.application.port.in.CandidateCommandUseCase;
import kg.tunduk.cvscan.candidate.application.port.out.CandidateRepositoryPort;
import kg.tunduk.cvscan.candidate.domain.Candidate;
import kg.tunduk.cvscan.candidate.domain.CandidateProfile;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CandidateCommandService implements CandidateCommandUseCase {

    private final CandidateRepositoryPort candidateRepository;
    private final Clock clock;

    @Override
    @Transactional
    public Candidate createCandidate(CandidateProfile profile) {
        assertEmailAvailable(profile.email(), null);
        Instant now = clock.instant();
        Candidate candidate = Candidate.create(UUID.randomUUID().toString(), profile, now);
        return candidateRepository.save(candidate);
    }

    @Override
    @Transactional
    public Candidate updateCandidate(String id, CandidateProfile profile) {
        Candidate candidate = candidateRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new CandidateNotFoundException(id));
        assertEmailAvailable(profile.email(), id);
        candidate.updateProfile(profile, clock.instant());
        return candidateRepository.save(candidate);
    }

    @Override
    @Transactional
    public void deleteCandidate(String id) {
        Candidate candidate = candidateRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new CandidateNotFoundException(id));
        candidateRepository.delete(candidate);
    }

    private void assertEmailAvailable(String email, String excludedId) {
        boolean occupied = excludedId == null
                ? candidateRepository.existsByEmailIgnoreCase(email)
                : candidateRepository.existsByEmailIgnoreCaseAndIdNot(email, excludedId);
        if (occupied) {
            throw new DuplicateEmailException(email);
        }
    }
}
