import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  AdminOverview, AuthResponse, Championship, Club, CurrentUser, Dashboard, Execution, Formation, Lineup,
  LineupHistory, LiveState, MarketFilter, MarketStatus, Match, MatchDetail, MatchEvent, Page, Player, PlayerDetail,
  PlayerRoundScoreLine, PricePoint, Ranking, Round, ScoringRule, SimulationError, SimulationSpeed, Standing, Team,
  TeamRoundHistory, Transaction
} from './models';

export const API = '/api';

function params(source: Record<string, unknown>): HttpParams {
  let result = new HttpParams();
  Object.entries(source).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') {
      result = result.set(key, String(value));
    }
  });
  return result;
}

/** Typed gateway to the FantasyLab REST API. */
@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);

  // Auth
  login(username: string, password: string): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${API}/auth/login`, { username, password });
  }

  me(): Observable<CurrentUser> {
    return this.http.get<CurrentUser>(`${API}/auth/me`);
  }

  // Dashboard
  dashboard(): Observable<Dashboard> {
    return this.http.get<Dashboard>(`${API}/dashboard`);
  }

  // Clubs and players
  clubs(): Observable<Club[]> {
    return this.http.get<Club[]>(`${API}/clubs`);
  }

  clubPlayers(id: number): Observable<Player[]> {
    return this.http.get<Player[]>(`${API}/clubs/${id}/players`);
  }

  player(id: number): Observable<PlayerDetail> {
    return this.http.get<PlayerDetail>(`${API}/players/${id}`);
  }

  // Market
  market(filter: MarketFilter): Observable<Page<Player>> {
    return this.http.get<Page<Player>>(`${API}/market/players`, { params: params({ ...filter }) });
  }

  marketStatus(): Observable<MarketStatus> {
    return this.http.get<MarketStatus>(`${API}/market/status`);
  }

  buy(playerId: number): Observable<Lineup> {
    return this.http.post<Lineup>(`${API}/market/players/${playerId}/buy`, {});
  }

  sell(playerId: number): Observable<Lineup> {
    return this.http.post<Lineup>(`${API}/market/players/${playerId}/sell`, {});
  }

  transactions(): Observable<Transaction[]> {
    return this.http.get<Transaction[]>(`${API}/market/transactions`);
  }

  // Teams and lineups
  teams(): Observable<Team[]> {
    return this.http.get<Team[]>(`${API}/teams`);
  }

  myTeam(): Observable<Team> {
    return this.http.get<Team>(`${API}/teams/me`);
  }

  renameTeam(name: string): Observable<Team> {
    return this.http.put<Team>(`${API}/teams/me`, { name });
  }

  formations(): Observable<Formation[]> {
    return this.http.get<Formation[]>(`${API}/formations`);
  }

  lineup(): Observable<Lineup> {
    return this.http.get<Lineup>(`${API}/lineups/me`);
  }

  changeFormation(formation: string): Observable<Lineup> {
    return this.http.put<Lineup>(`${API}/lineups/me/formation`, { formation });
  }

  chooseCaptain(playerId: number): Observable<Lineup> {
    return this.http.put<Lineup>(`${API}/lineups/me/captain`, { playerId });
  }

  confirmLineup(): Observable<Lineup> {
    return this.http.post<Lineup>(`${API}/lineups/me/confirm`, {});
  }

  saveDraft(): Observable<Lineup> {
    return this.http.post<Lineup>(`${API}/lineups/me/draft`, {});
  }

  // Championship
  championship(): Observable<Championship> {
    return this.http.get<Championship>(`${API}/championships/current`);
  }

  standings(): Observable<Standing[]> {
    return this.http.get<Standing[]>(`${API}/championships/current/standings`);
  }

  rounds(): Observable<Round[]> {
    return this.http.get<Round[]>(`${API}/rounds`);
  }

  round(number: number): Observable<Round> {
    return this.http.get<Round>(`${API}/rounds/${number}`);
  }

  matches(round?: number, clubId?: number): Observable<Match[]> {
    return this.http.get<Match[]>(`${API}/matches`, { params: params({ round, clubId }) });
  }

  match(id: number): Observable<MatchDetail> {
    return this.http.get<MatchDetail>(`${API}/matches/${id}`);
  }

  // Rankings
  generalRanking(): Observable<Ranking> {
    return this.http.get<Ranking>(`${API}/rankings/general`);
  }

  roundRanking(round?: number): Observable<Ranking> {
    return this.http.get<Ranking>(`${API}/rankings/round`, { params: params({ round }) });
  }

  patrimonyRanking(): Observable<Ranking> {
    return this.http.get<Ranking>(`${API}/rankings/patrimony`);
  }

  // History
  lineupHistory(): Observable<LineupHistory[]> {
    return this.http.get<LineupHistory[]>(`${API}/history/lineups`);
  }

  roundHistory(): Observable<TeamRoundHistory[]> {
    return this.http.get<TeamRoundHistory[]>(`${API}/history/rounds`);
  }

  roundScores(round: number): Observable<PlayerRoundScoreLine[]> {
    return this.http.get<PlayerRoundScoreLine[]>(`${API}/history/scores`, { params: params({ round }) });
  }

  events(filter: { round?: number | null; matchId?: number | null; page?: number; size?: number }):
    Observable<Page<MatchEvent>> {
    return this.http.get<Page<MatchEvent>>(`${API}/history/events`, { params: params({ ...filter }) });
  }

  priceHistory(playerId: number): Observable<PricePoint[]> {
    return this.http.get<PricePoint[]>(`${API}/history/prices/${playerId}`);
  }

  results(): Observable<Match[]> {
    return this.http.get<Match[]>(`${API}/history/results`);
  }

  // Scoring rules
  scoringRules(): Observable<ScoringRule[]> {
    return this.http.get<ScoringRule[]>(`${API}/scoring-rules`);
  }

  roundScoringRules(round: number): Observable<ScoringRule[]> {
    return this.http.get<ScoringRule[]>(`${API}/scoring-rules/rounds/${round}`);
  }

  updateScoringRules(rules: ScoringRule[]): Observable<ScoringRule[]> {
    return this.http.put<ScoringRule[]>(`${API}/scoring-rules`, { rules });
  }

  // Simulation
  startSimulation(speed: SimulationSpeed): Observable<Execution> {
    return this.http.post<Execution>(`${API}/simulations`, { speed });
  }

  resumeSimulation(id: number, speed?: SimulationSpeed): Observable<Execution> {
    return this.http.post<Execution>(`${API}/simulations/${id}/resume`, { speed: speed ?? null });
  }

  liveState(): Observable<LiveState> {
    return this.http.get<LiveState>(`${API}/simulations/live`);
  }

  executions(): Observable<Execution[]> {
    return this.http.get<Execution[]>(`${API}/simulations`);
  }

  simulationErrors(): Observable<SimulationError[]> {
    return this.http.get<SimulationError[]>(`${API}/simulations/errors`);
  }

  // Administration
  adminOverview(): Observable<AdminOverview> {
    return this.http.get<AdminOverview>(`${API}/admin/overview`);
  }

  openMarket(): Observable<MarketStatus> {
    return this.http.post<MarketStatus>(`${API}/admin/market/open`, {});
  }

  closeMarket(): Observable<MarketStatus> {
    return this.http.post<MarketStatus>(`${API}/admin/market/close`, {});
  }

  reset(confirmation: string): Observable<void> {
    return this.http.post<void>(`${API}/admin/reset`, { confirmation });
  }
}
