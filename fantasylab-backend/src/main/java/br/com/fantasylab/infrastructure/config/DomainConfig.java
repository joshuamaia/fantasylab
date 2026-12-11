package br.com.fantasylab.infrastructure.config;

import br.com.fantasylab.domain.port.out.ClockPort;
import br.com.fantasylab.domain.service.MatchEngine;
import br.com.fantasylab.domain.service.PatrimonyCalculator;
import br.com.fantasylab.domain.service.PlayerStatusPolicy;
import br.com.fantasylab.domain.service.RankingPolicy;
import br.com.fantasylab.domain.service.ScheduleGenerator;
import br.com.fantasylab.domain.service.ScoringEngine;
import br.com.fantasylab.domain.service.SquadSelector;
import br.com.fantasylab.domain.service.StandingsCalculator;
import br.com.fantasylab.domain.service.ValuationPolicy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Instant;

/** Registers the framework-free domain services as Spring beans. */
@Configuration
public class DomainConfig {

    @Bean
    ScoringEngine scoringEngine() {
        return new ScoringEngine();
    }

    @Bean
    ValuationPolicy valuationPolicy() {
        return new ValuationPolicy();
    }

    @Bean
    PatrimonyCalculator patrimonyCalculator() {
        return new PatrimonyCalculator();
    }

    @Bean
    RankingPolicy rankingPolicy() {
        return new RankingPolicy();
    }

    @Bean
    ScheduleGenerator scheduleGenerator() {
        return new ScheduleGenerator();
    }

    @Bean
    StandingsCalculator standingsCalculator() {
        return new StandingsCalculator();
    }

    @Bean
    SquadSelector squadSelector() {
        return new SquadSelector();
    }

    @Bean
    MatchEngine matchEngine() {
        return new MatchEngine();
    }

    @Bean
    PlayerStatusPolicy playerStatusPolicy() {
        return new PlayerStatusPolicy();
    }

    @Bean
    ClockPort clockPort() {
        return Instant::now;
    }
}
