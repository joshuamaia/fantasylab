package br.com.fantasylab.domain.port.in;

public interface RankingQueryUseCase {
    Views.RankingView general(Long userId);
    Views.RankingView round(Integer roundNumber, Long userId);
    Views.RankingView patrimony(Long userId);
}
