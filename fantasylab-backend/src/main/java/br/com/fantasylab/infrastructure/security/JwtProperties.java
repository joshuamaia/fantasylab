package br.com.fantasylab.infrastructure.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "fantasylab.jwt")
public record JwtProperties(String secret, long expirationSeconds) {
}
