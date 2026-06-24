package kg.tunduk.cvscan.candidate.domain;

import java.util.Objects;

public record ExperienceItem(
        String period,
        String company,
        String title,
        String duration
) {
    public ExperienceItem {
        period = Objects.requireNonNull(period, "period");
        company = Objects.requireNonNull(company, "company");
        title = Objects.requireNonNull(title, "title");
        duration = Objects.requireNonNull(duration, "duration");
    }
}
