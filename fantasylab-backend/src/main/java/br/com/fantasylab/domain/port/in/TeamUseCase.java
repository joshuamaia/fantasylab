package br.com.fantasylab.domain.port.in;

import java.util.List;

public interface TeamUseCase {
    Views.TeamView myTeam(Long userId);
    Views.TeamView rename(Long userId, String name);
    List<Views.TeamView> all();
}
