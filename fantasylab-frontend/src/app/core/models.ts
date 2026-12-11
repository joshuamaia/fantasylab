/** API contracts mirrored from the backend views (br.com.fantasylab.domain.port.in.Views). */

export type Role = 'PLAYER' | 'ADMIN';
export type Position = 'GOALKEEPER' | 'FULLBACK' | 'DEFENDER' | 'MIDFIELDER' | 'FORWARD';
export type PlayerStatus = 'AVAILABLE' | 'DOUBTFUL' | 'INJURED' | 'SUSPENDED';
export type RoundStatus = 'SCHEDULED' | 'OPEN' | 'IN_PROGRESS' | 'FINISHED';
export type MatchStatus = 'SCHEDULED' | 'LIVE' | 'FINISHED';
export type LineupStatus = 'DRAFT' | 'CONFIRMED';
export type SimulationStatus = 'RUNNING' | 'COMPLETED' | 'INTERRUPTED' | 'FAILED';
export type SimulationSpeed = 'FAST' | 'NORMAL' | 'DETAILED' | 'INSTANT';
export type TransactionType = 'BUY' | 'SELL';
export type EventType =
  | 'GOAL' | 'ASSIST' | 'TACKLE' | 'SHOT_SAVED' | 'SHOT_POST' | 'GOALKEEPER_SAVE' | 'PENALTY_SAVE'
  | 'CLEAN_SHEET' | 'FOUL' | 'YELLOW_CARD' | 'RED_CARD' | 'OWN_GOAL' | 'PENALTY_MISSED' | 'GOAL_CONCEDED'
  | 'SUBSTITUTION';

export const POSITIONS: Position[] = ['GOALKEEPER', 'FULLBACK', 'DEFENDER', 'MIDFIELDER', 'FORWARD'];
export const EVENT_TYPES: EventType[] = [
  'GOAL', 'ASSIST', 'TACKLE', 'SHOT_SAVED', 'SHOT_POST', 'GOALKEEPER_SAVE', 'PENALTY_SAVE', 'CLEAN_SHEET',
  'FOUL', 'YELLOW_CARD', 'RED_CARD', 'OWN_GOAL', 'PENALTY_MISSED', 'GOAL_CONCEDED'
];

export interface CurrentUser {
  id: number;
  username: string;
  displayName: string;
  role: Role;
  teamId: number | null;
  teamName: string | null;
}

export interface AuthResponse {
  token: string;
  tokenType: string;
  expiresIn: number;
  user: CurrentUser;
}

export interface Club {
  id: number;
  name: string;
  shortName: string;
  city: string;
  primaryColor: string;
  secondaryColor: string;
  crestPattern: string;
}

export interface Player {
  id: number;
  name: string;
  club: Club;
  position: Position;
  age: number;
  shirtNumber: number;
  price: number;
  previousPrice: number;
  variation: number;
  averageScore: number;
  lastScore: number;
  totalScore: number;
  gamesPlayed: number;
  status: PlayerStatus;
  avatarSeed: number;
  inMyLineup: boolean;
}

export interface Attributes {
  attack: number;
  defense: number;
  creativity: number;
  discipline: number;
  finishing: number;
  goalkeeping: number;
  involvement: number;
  overall: number;
}

export interface PricePoint {
  roundNumber: number;
  oldPrice: number;
  newPrice: number;
  variation: number;
  roundPoints: number;
}

export interface PlayerRoundScore {
  roundNumber: number;
  matchId: number;
  points: number;
  minutesPlayed: number;
  goals: number;
  assists: number;
  saves: number;
  yellowCards: number;
  redCards: number;
}

export interface PlayerDetail {
  player: Player;
  attributes: Attributes;
  priceHistory: PricePoint[];
  scores: PlayerRoundScore[];
}

export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface LineupPlayer {
  player: Player;
  livePoints: number | null;
  captain: boolean;
}

export type PositionMap = Partial<Record<Position, number>>;

export interface Lineup {
  teamId: number;
  teamName: string;
  formation: string;
  captainId: number | null;
  status: LineupStatus;
  balance: number;
  teamValue: number;
  patrimony: number;
  marketOpen: boolean;
  roundNumber: number;
  roundStatus: RoundStatus;
  players: LineupPlayer[];
  slots: PositionMap;
  adjustments: PositionMap;
  complete: boolean;
  issues: string[];
  liveRoundPoints: number | null;
}

export interface Formation {
  code: string;
  label: string;
  slots: PositionMap;
}

export interface MarketStatus {
  marketOpen: boolean;
  currentRound: number;
  totalRounds: number;
  roundStatus: RoundStatus;
  simulationRunning: boolean;
}

export interface Transaction {
  id: number;
  playerId: number;
  playerName: string;
  type: TransactionType;
  price: number;
  balanceAfter: number;
  roundNumber: number | null;
  createdAt: string;
}

export interface Team {
  id: number;
  name: string;
  ownerName: string;
  balance: number;
  totalPoints: number;
  lastRoundPoints: number;
  patrimony: number;
}

export interface Match {
  id: number;
  roundNumber: number;
  home: Club;
  away: Club;
  homeScore: number;
  awayScore: number;
  status: MatchStatus;
  minute: number;
}

export interface MatchEvent {
  id: number | null;
  matchId: number;
  sequence: number;
  minute: number;
  type: EventType;
  playerId: number;
  playerName: string;
  clubId: number;
  clubShortName: string;
  relatedPlayerId: number | null;
  relatedPlayerName: string | null;
  roundNumber: number;
}

export interface PlayerRoundScoreLine {
  playerId: number;
  playerName: string;
  clubId: number;
  position: Position;
  points: number;
  minutesPlayed: number;
  goals: number;
  assists: number;
}

export interface MatchDetail {
  match: Match;
  events: MatchEvent[];
  playerScores: PlayerRoundScoreLine[];
}

export interface Round {
  id: number;
  number: number;
  status: RoundStatus;
  startedAt: string | null;
  finishedAt: string | null;
  matches: Match[];
}

export interface Championship {
  id: number;
  name: string;
  season: number;
  totalRounds: number;
  currentRound: number;
  marketOpen: boolean;
  currentRoundStatus: RoundStatus;
  finishedRounds: number;
}

export interface Standing {
  position: number;
  club: Club;
  played: number;
  wins: number;
  draws: number;
  losses: number;
  goalsFor: number;
  goalsAgainst: number;
  goalDifference: number;
  points: number;
  form: string[];
}

export interface RankingRow {
  position: number;
  teamId: number;
  teamName: string;
  ownerName: string;
  roundPoints: number;
  totalPoints: number;
  patrimony: number;
  positionChange: number | null;
  me: boolean;
}

export interface Ranking {
  type: string;
  roundNumber: number | null;
  live: boolean;
  rows: RankingRow[];
}

export interface ChartPoint {
  roundNumber: number;
  value: number;
}

export interface Dashboard {
  teamId: number;
  teamName: string;
  ownerName: string;
  patrimony: number;
  balance: number;
  lastRoundPoints: number;
  totalPoints: number;
  rankingPosition: number | null;
  participants: number;
  marketOpen: boolean;
  nextRound: number;
  nextRoundStatus: RoundStatus;
  totalRounds: number;
  topValued: Player[];
  topScorers: Player[];
  patrimonyEvolution: ChartPoint[];
  scoreEvolution: ChartPoint[];
  lineup: Lineup | null;
  nextMatches: Match[];
}

export interface SnapshotPlayer {
  playerId: number;
  playerName: string;
  club: Club;
  position: Position;
  price: number;
  points: number | null;
  captain: boolean;
  avatarSeed: number;
}

export interface LineupHistory {
  roundNumber: number;
  formation: string;
  captainId: number | null;
  teamValue: number;
  points: number | null;
  rankingPosition: number | null;
  players: SnapshotPlayer[];
}

export interface TeamRoundHistory {
  roundNumber: number;
  points: number;
  totalPoints: number;
  position: number | null;
  patrimony: number | null;
}

export interface ScoringRule {
  eventType: EventType;
  points: number;
}

export interface LiveState {
  executionId: number | null;
  roundId: number | null;
  roundNumber: number;
  roundStatus: RoundStatus;
  status: SimulationStatus | null;
  speed: SimulationSpeed | null;
  minute: number;
  progress: number;
  matches: Match[];
  feed: MatchEvent[];
  myTeamPoints: number | null;
  myPlayers: LineupPlayer[];
  ranking: Ranking | null;
  serverTime: string;
}

export interface Execution {
  id: number;
  roundId: number;
  roundNumber: number;
  status: SimulationStatus;
  speed: SimulationSpeed;
  minute: number;
  progress: number;
  startedAt: string;
  finishedAt: string | null;
  lastProgressAt: string | null;
  errorMessage: string | null;
  attempts: number;
  startedBy: string | null;
  eventCount: number;
}

export interface SimulationError {
  id: number;
  executionId: number;
  roundNumber: number | null;
  message: string;
  occurredAt: string;
}

export interface AdminOverview {
  championship: Championship;
  activeExecution: Execution | null;
  executions: Execution[];
  users: number;
  teams: number;
  clubs: number;
  players: number;
  events: number;
  resetAllowed: boolean;
  speeds: { speed: SimulationSpeed; approximateSeconds: number }[];
}

export interface ProblemDetail {
  status: number;
  title?: string;
  detail?: string;
  code?: string;
  params?: Record<string, unknown>;
  errors?: Record<string, string>;
}

export interface MarketFilter {
  name?: string;
  clubId?: number | null;
  position?: Position | null;
  minPrice?: number | null;
  maxPrice?: number | null;
  minAverage?: number | null;
  status?: PlayerStatus | null;
  onlyValued?: boolean;
  sort?: string;
  direction?: 'asc' | 'desc';
  page?: number;
  size?: number;
}

/** Envelope of every Server-Sent Event published by the backend. */
export interface LiveEvent<T = unknown> {
  id: string;
  type: string;
  roundId: number | null;
  timestamp: string;
  payload: T;
}
