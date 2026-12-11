package br.com.fantasylab.domain.port.in;

public interface AdminUseCase {
    Views.AdminOverviewView overview();
    Views.MarketStatusView openMarket();
    Views.MarketStatusView closeMarket();
    void resetDemoData(String confirmation);
}
