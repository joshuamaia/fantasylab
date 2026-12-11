package br.com.fantasylab.domain.port.in;

import br.com.fantasylab.domain.enums.Formation;

import java.util.List;

public interface LineupUseCase {
    Views.LineupView current(Long userId);
    Views.LineupView changeFormation(Long userId, Formation formation);
    Views.LineupView chooseCaptain(Long userId, Long playerId);
    Views.LineupView confirm(Long userId);
    Views.LineupView saveDraft(Long userId);
    List<Views.FormationView> formations();
}
