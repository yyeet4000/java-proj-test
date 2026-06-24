package kg.tunduk.cvscan.candidate.infrastructure.messaging;

import kg.tunduk.cvscan.candidate.application.command.ImportCandidateCommand;
import kg.tunduk.cvscan.candidate.domain.CandidateProfile;
import kg.tunduk.cvscan.candidate.domain.CriteriaItem;
import kg.tunduk.cvscan.candidate.domain.ExperienceItem;
import kg.tunduk.cvscan.candidate.infrastructure.messaging.event.CvParsedEvent;
import org.springframework.stereotype.Component;

@Component
public class CvParsedEventMapper {

    public ImportCandidateCommand toCommand(CvParsedEvent event) {
        CandidateProfile profile = new CandidateProfile(
                event.name(),
                event.email(),
                event.phone(),
                event.position(),
                event.posLabel(),
                event.city(),
                event.telegram(),
                event.totalExp(),
                event.stack(),
                event.education(),
                event.verdict(),
                event.summary(),
                event.criteria().stream()
                        .map(item -> new CriteriaItem(
                                item.key(), item.result(), item.comment()
                        ))
                        .toList(),
                event.experience().stream()
                        .map(item -> new ExperienceItem(
                                item.period(), item.company(),
                                item.title(), item.duration()
                        ))
                        .toList(),
                event.questions()
        );
        return new ImportCandidateCommand(
                event.eventId(),
                event.candidateId(),
                event.parsedAt(),
                profile
        );
    }
}
