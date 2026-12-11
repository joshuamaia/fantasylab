package br.com.fantasylab.domain.model;

import br.com.fantasylab.domain.enums.EventType;

import java.math.BigDecimal;

public record ScoringRule(EventType eventType, BigDecimal points) {
}
