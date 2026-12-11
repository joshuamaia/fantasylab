package br.com.fantasylab.domain.model;

public record Club(Long id, String name, String shortName, String city,
                   String primaryColor, String secondaryColor, String crestPattern) {
}
