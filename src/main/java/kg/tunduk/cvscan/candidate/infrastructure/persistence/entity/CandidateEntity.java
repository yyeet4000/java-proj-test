package kg.tunduk.cvscan.candidate.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import kg.tunduk.cvscan.candidate.domain.CandidateStatus;
import kg.tunduk.cvscan.candidate.domain.CriteriaItem;
import kg.tunduk.cvscan.candidate.domain.ExperienceItem;
import kg.tunduk.cvscan.candidate.domain.TotalExperience;
import kg.tunduk.cvscan.candidate.domain.Verdict;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Getter
@NoArgsConstructor
@Entity
@Table(name = "candidates")
public class CandidateEntity {

    @Id
    @Column(columnDefinition = "text", nullable = false)
    private String id;

    @Column(length = 100, nullable = false)
    private String name;

    @Column(columnDefinition = "text", nullable = false)
    private String email;

    @Column(length = 30)
    private String phone;

    @Column(columnDefinition = "text", nullable = false)
    private String position;

    @Column(name = "pos_label", columnDefinition = "text")
    private String posLabel;

    @Column(columnDefinition = "text")
    private String city;

    @Column(columnDefinition = "text")
    private String telegram;

    @Column(name = "total_exp", columnDefinition = "text")
    private String totalExp;

    @Column(name = "total_exp_months", nullable = false)
    private int totalExpMonths;

    @Column(columnDefinition = "text")
    private String stack;

    @Column(columnDefinition = "text")
    private String education;

    @Enumerated(EnumType.STRING)
    @Column(length = 20, nullable = false)
    private Verdict verdict;

    @Column(columnDefinition = "text")
    private String summary;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", nullable = false)
    private List<CriteriaItem> criteria = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", nullable = false)
    private List<ExperienceItem> experience = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", nullable = false)
    private List<String> questions = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(length = 20, nullable = false)
    private CandidateStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "row_version", nullable = false)
    private Long rowVersion;

    public static CandidateEntity create(
            String id,
            String name,
            String email,
            String phone,
            String position,
            String posLabel,
            String city,
            String telegram,
            String totalExp,
            String stack,
            String education,
            Verdict verdict,
            String summary,
            List<CriteriaItem> criteria,
            List<ExperienceItem> experience,
            List<String> questions,
            CandidateStatus status,
            Instant createdAt,
            Instant updatedAt
    ) {
        CandidateEntity entity = new CandidateEntity();
        entity.id = id;
        entity.applyProfile(
                name, email, phone, position, posLabel, city, telegram,
                totalExp, stack, education, verdict, summary,
                criteria, experience, questions, updatedAt
        );
        entity.status = status;
        entity.createdAt = createdAt;
        return entity;
    }

    public void applyProfile(
            String name,
            String email,
            String phone,
            String position,
            String posLabel,
            String city,
            String telegram,
            String totalExp,
            String stack,
            String education,
            Verdict verdict,
            String summary,
            List<CriteriaItem> criteria,
            List<ExperienceItem> experience,
            List<String> questions,
            Instant updatedAt
    ) {
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.position = position;
        this.posLabel = posLabel;
        this.city = city;
        this.telegram = telegram;
        this.totalExp = totalExp;
        Integer months = TotalExperience.toMonths(totalExp);
        this.totalExpMonths = months == null ? 0 : months;
        this.stack = stack;
        this.education = education;
        this.verdict = verdict;
        this.summary = summary;
        this.criteria = new ArrayList<>(criteria);
        this.experience = new ArrayList<>(experience);
        this.questions = new ArrayList<>(questions);
        this.updatedAt = updatedAt;
    }

    public void changeStatus(CandidateStatus status, Instant updatedAt) {
        this.status = status;
        this.updatedAt = updatedAt;
    }
}
