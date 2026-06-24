package kg.tunduk.cvscan.candidate.application.port.in;

import kg.tunduk.cvscan.candidate.application.command.ImportCandidateCommand;
import kg.tunduk.cvscan.candidate.application.model.ImportResult;

public interface ImportCandidateUseCase {

    ImportResult importCandidate(ImportCandidateCommand command);
}
