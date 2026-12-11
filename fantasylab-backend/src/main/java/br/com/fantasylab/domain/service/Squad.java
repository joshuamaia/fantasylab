package br.com.fantasylab.domain.service;

import br.com.fantasylab.domain.model.Player;

import java.util.List;

/** Starting eleven and bench of a club for one match. */
public record Squad(Long clubId, List<Player> starters, List<Player> bench) {
}
