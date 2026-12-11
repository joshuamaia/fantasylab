package br.com.fantasylab.domain.model;

import br.com.fantasylab.domain.enums.PlayerStatus;
import br.com.fantasylab.domain.enums.Position;

import java.math.BigDecimal;

/** Market search criteria. Null fields are ignored. */
public record PlayerFilter(String name, Long clubId, Position position, BigDecimal minPrice, BigDecimal maxPrice,
                           BigDecimal minAverage, PlayerStatus status, boolean onlyValued,
                           String sortField, boolean ascending, int page, int size) {
}
