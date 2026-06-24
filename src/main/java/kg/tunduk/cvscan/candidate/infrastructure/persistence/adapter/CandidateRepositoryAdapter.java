package kg.tunduk.cvscan.candidate.infrastructure.persistence.adapter;

import kg.tunduk.cvscan.candidate.application.exception.CandidateAlreadyExistsException;
import kg.tunduk.cvscan.candidate.application.exception.CandidateNotFoundException;
import kg.tunduk.cvscan.candidate.application.exception.DuplicateEmailException;
import kg.tunduk.cvscan.candidate.application.model.CandidateSearchCriteria;
import kg.tunduk.cvscan.candidate.application.model.PageResult;
import kg.tunduk.cvscan.candidate.application.model.SortDirection;
import kg.tunduk.cvscan.candidate.application.port.out.CandidateRepositoryPort;
import kg.tunduk.cvscan.candidate.domain.Candidate;
import kg.tunduk.cvscan.candidate.domain.CandidateProfile;
import kg.tunduk.cvscan.candidate.infrastructure.persistence.entity.CandidateEntity;
import kg.tunduk.cvscan.candidate.infrastructure.persistence.repository.SpringDataCandidateRepository;
import kg.tunduk.cvscan.candidate.infrastructure.persistence.specification.CandidateSpecifications;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class CandidateRepositoryAdapter implements CandidateRepositoryPort {

    private static final String EMAIL_CONSTRAINT = "uq_candidates_email_ci";
    private static final String PRIMARY_KEY_CONSTRAINT = "candidates_pkey";

    private final SpringDataCandidateRepository repository;

    @Override
    public PageResult<Candidate> search(CandidateSearchCriteria criteria) {
        PageRequest pageRequest = PageRequest.of(
                criteria.page(),
                criteria.size(),
                toSort(criteria)
        );
        Page<CandidateEntity> result = repository.findAll(
                CandidateSpecifications.from(criteria),
                pageRequest
        );
        return new PageResult<>(
                result.getContent().stream().map(this::toDomain).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages()
        );
    }

    @Override
    public Optional<Candidate> findById(String id) {
        return repository.findById(id).map(this::toDomain);
    }

    @Override
    public Optional<Candidate> findByIdForUpdate(String id) {
        return repository.findByIdForUpdate(id).map(this::toDomain);
    }

    @Override
    public boolean existsById(String id) {
        return repository.existsById(id);
    }

    @Override
    public boolean existsByEmailIgnoreCase(String email) {
        return repository.existsByEmailIgnoreCase(email);
    }

    @Override
    public boolean existsByEmailIgnoreCaseAndIdNot(String email, String id) {
        return repository.existsByEmailIgnoreCaseAndIdNot(email, id);
    }

    @Override
    public Candidate save(Candidate candidate) {
        try {
            CandidateEntity entity = candidate.getVersion() == null
                    ? newEntity(candidate)
                    : repository.findById(candidate.getId())
                    .orElseThrow(() -> new CandidateNotFoundException(candidate.getId()));

            if (candidate.getVersion() != null) {
                apply(candidate, entity);
            }

            return toDomain(repository.saveAndFlush(entity));
        } catch (DataIntegrityViolationException exception) {
            String constraint = PersistenceConstraintInspector.constraintName(exception)
                    .orElse("");
            if (EMAIL_CONSTRAINT.equalsIgnoreCase(constraint)) {
                throw new DuplicateEmailException(candidate.getEmail());
            }
            if (PRIMARY_KEY_CONSTRAINT.equalsIgnoreCase(constraint)) {
                throw new CandidateAlreadyExistsException(candidate.getId());
            }
            throw exception;
        }
    }

    @Override
    public void delete(Candidate candidate) {
        repository.deleteById(candidate.getId());
        repository.flush();
    }

    private CandidateEntity newEntity(Candidate candidate) {
        return CandidateEntity.create(
                candidate.getId(),
                candidate.getName(),
                candidate.getEmail(),
                candidate.getPhone(),
                candidate.getPosition(),
                candidate.getPosLabel(),
                candidate.getCity(),
                candidate.getTelegram(),
                candidate.getTotalExp(),
                candidate.getStack(),
                candidate.getEducation(),
                candidate.getVerdict(),
                candidate.getSummary(),
                candidate.getCriteria(),
                candidate.getExperience(),
                candidate.getQuestions(),
                candidate.getStatus(),
                candidate.getCreatedAt(),
                candidate.getUpdatedAt()
        );
    }

    private void apply(Candidate candidate, CandidateEntity entity) {
        entity.applyProfile(
                candidate.getName(),
                candidate.getEmail(),
                candidate.getPhone(),
                candidate.getPosition(),
                candidate.getPosLabel(),
                candidate.getCity(),
                candidate.getTelegram(),
                candidate.getTotalExp(),
                candidate.getStack(),
                candidate.getEducation(),
                candidate.getVerdict(),
                candidate.getSummary(),
                candidate.getCriteria(),
                candidate.getExperience(),
                candidate.getQuestions(),
                candidate.getUpdatedAt()
        );
        entity.changeStatus(candidate.getStatus(), candidate.getUpdatedAt());
    }

    private Candidate toDomain(CandidateEntity entity) {
        CandidateProfile profile = new CandidateProfile(
                entity.getName(),
                entity.getEmail(),
                entity.getPhone(),
                entity.getPosition(),
                entity.getPosLabel(),
                entity.getCity(),
                entity.getTelegram(),
                entity.getTotalExp(),
                entity.getStack(),
                entity.getEducation(),
                entity.getVerdict(),
                entity.getSummary(),
                entity.getCriteria(),
                entity.getExperience(),
                entity.getQuestions()
        );
        return Candidate.restore(
                entity.getId(),
                profile,
                entity.getStatus(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getRowVersion()
        );
    }

    private Sort toSort(CandidateSearchCriteria criteria) {
        String property = switch (criteria.sort().field()) {
            case NAME -> "name";
            case TOTAL_EXP -> "totalExpMonths";
            case CREATED_AT -> "createdAt";
        };
        Sort.Direction direction = criteria.sort().direction() == SortDirection.ASC
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;
        return Sort.by(direction, property).and(Sort.by(Sort.Direction.ASC, "id"));
    }
}
