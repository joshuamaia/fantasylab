-- FantasyLab initial schema

CREATE TABLE users (
    id            BIGSERIAL PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    display_name  VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL CHECK (role IN ('PLAYER', 'ADMIN')),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uk_users_username UNIQUE (username)
);

CREATE TABLE clubs (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(80) NOT NULL,
    short_name      VARCHAR(3)  NOT NULL,
    city            VARCHAR(80) NOT NULL,
    primary_color   VARCHAR(7)  NOT NULL,
    secondary_color VARCHAR(7)  NOT NULL,
    crest_pattern   VARCHAR(20) NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uk_clubs_name UNIQUE (name),
    CONSTRAINT uk_clubs_short_name UNIQUE (short_name)
);

CREATE TABLE players (
    id             BIGSERIAL PRIMARY KEY,
    club_id        BIGINT        NOT NULL REFERENCES clubs (id),
    name           VARCHAR(100)  NOT NULL,
    position       VARCHAR(20)   NOT NULL CHECK (position IN ('GOALKEEPER', 'FULLBACK', 'DEFENDER', 'MIDFIELDER', 'FORWARD')),
    age            INT           NOT NULL CHECK (age BETWEEN 15 AND 45),
    shirt_number   INT           NOT NULL CHECK (shirt_number BETWEEN 1 AND 99),
    price          NUMERIC(10, 2) NOT NULL CHECK (price >= 1),
    previous_price NUMERIC(10, 2) NOT NULL,
    average_score  NUMERIC(8, 2)  NOT NULL DEFAULT 0,
    last_score     NUMERIC(8, 2)  NOT NULL DEFAULT 0,
    total_score    NUMERIC(10, 2) NOT NULL DEFAULT 0,
    games_played   INT           NOT NULL DEFAULT 0,
    status         VARCHAR(20)   NOT NULL CHECK (status IN ('AVAILABLE', 'DOUBTFUL', 'INJURED', 'SUSPENDED')),
    status_rounds  INT           NOT NULL DEFAULT 0,
    avatar_seed    INT           NOT NULL,
    version        BIGINT        NOT NULL DEFAULT 0,
    created_at     TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT uk_players_club_shirt UNIQUE (club_id, shirt_number)
);
CREATE INDEX ix_players_club ON players (club_id);
CREATE INDEX ix_players_position ON players (position);
CREATE INDEX ix_players_status ON players (status);
CREATE INDEX ix_players_price ON players (price);
CREATE INDEX ix_players_name ON players (lower(name));

CREATE TABLE player_attributes (
    player_id   BIGINT   PRIMARY KEY REFERENCES players (id) ON DELETE CASCADE,
    attack      SMALLINT NOT NULL CHECK (attack BETWEEN 1 AND 99),
    defense     SMALLINT NOT NULL CHECK (defense BETWEEN 1 AND 99),
    creativity  SMALLINT NOT NULL CHECK (creativity BETWEEN 1 AND 99),
    discipline  SMALLINT NOT NULL CHECK (discipline BETWEEN 1 AND 99),
    finishing   SMALLINT NOT NULL CHECK (finishing BETWEEN 1 AND 99),
    goalkeeping SMALLINT NOT NULL CHECK (goalkeeping BETWEEN 1 AND 99),
    involvement SMALLINT NOT NULL CHECK (involvement BETWEEN 1 AND 99)
);

CREATE TABLE championships (
    id            BIGSERIAL PRIMARY KEY,
    name          VARCHAR(80) NOT NULL,
    season        INT         NOT NULL,
    total_rounds  INT         NOT NULL,
    current_round INT         NOT NULL,
    market_open   BOOLEAN     NOT NULL,
    seed          BIGINT      NOT NULL,
    version       BIGINT      NOT NULL DEFAULT 0,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE rounds (
    id              BIGSERIAL PRIMARY KEY,
    championship_id BIGINT      NOT NULL REFERENCES championships (id),
    number          INT         NOT NULL,
    status          VARCHAR(20) NOT NULL CHECK (status IN ('SCHEDULED', 'OPEN', 'IN_PROGRESS', 'FINISHED')),
    started_at      TIMESTAMPTZ,
    finished_at     TIMESTAMPTZ,
    version         BIGINT      NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uk_rounds_number UNIQUE (championship_id, number)
);

CREATE TABLE matches (
    id             BIGSERIAL PRIMARY KEY,
    round_id       BIGINT      NOT NULL REFERENCES rounds (id),
    home_club_id   BIGINT      NOT NULL REFERENCES clubs (id),
    away_club_id   BIGINT      NOT NULL REFERENCES clubs (id),
    home_score     INT         NOT NULL DEFAULT 0,
    away_score     INT         NOT NULL DEFAULT 0,
    status         VARCHAR(20) NOT NULL CHECK (status IN ('SCHEDULED', 'LIVE', 'FINISHED')),
    current_minute INT         NOT NULL DEFAULT 0,
    version        BIGINT      NOT NULL DEFAULT 0,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_matches_distinct_clubs CHECK (home_club_id <> away_club_id),
    -- a club plays at most once per round (as home or away)
    CONSTRAINT uk_matches_round_home UNIQUE (round_id, home_club_id),
    CONSTRAINT uk_matches_round_away UNIQUE (round_id, away_club_id)
);
CREATE INDEX ix_matches_round ON matches (round_id);

CREATE TABLE match_events (
    id                BIGSERIAL PRIMARY KEY,
    match_id          BIGINT      NOT NULL REFERENCES matches (id),
    round_id          BIGINT      NOT NULL REFERENCES rounds (id),
    sequence          INT         NOT NULL,
    minute            INT         NOT NULL CHECK (minute BETWEEN 0 AND 90),
    type              VARCHAR(30) NOT NULL,
    player_id         BIGINT      NOT NULL REFERENCES players (id),
    club_id           BIGINT      NOT NULL REFERENCES clubs (id),
    related_player_id BIGINT REFERENCES players (id),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    -- guarantees that a re-processed tick never duplicates events
    CONSTRAINT uk_match_events_sequence UNIQUE (match_id, sequence)
);
CREATE INDEX ix_match_events_round ON match_events (round_id, id);
CREATE INDEX ix_match_events_player ON match_events (player_id, round_id);

CREATE TABLE fantasy_teams (
    id                BIGSERIAL PRIMARY KEY,
    user_id           BIGINT         NOT NULL REFERENCES users (id),
    name              VARCHAR(80)    NOT NULL,
    balance           NUMERIC(10, 2) NOT NULL CHECK (balance >= 0),
    total_points      NUMERIC(10, 2) NOT NULL DEFAULT 0,
    last_round_points NUMERIC(10, 2) NOT NULL DEFAULT 0,
    version           BIGINT         NOT NULL DEFAULT 0,
    created_at        TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT uk_fantasy_teams_user UNIQUE (user_id),
    CONSTRAINT uk_fantasy_teams_name UNIQUE (name)
);

CREATE TABLE lineups (
    id                BIGSERIAL PRIMARY KEY,
    fantasy_team_id   BIGINT      NOT NULL REFERENCES fantasy_teams (id),
    formation         VARCHAR(10) NOT NULL,
    captain_player_id BIGINT REFERENCES players (id),
    status            VARCHAR(20) NOT NULL CHECK (status IN ('DRAFT', 'CONFIRMED')),
    version           BIGINT      NOT NULL DEFAULT 0,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uk_lineups_team UNIQUE (fantasy_team_id)
);

CREATE TABLE lineup_players (
    id             BIGSERIAL PRIMARY KEY,
    lineup_id      BIGINT         NOT NULL REFERENCES lineups (id) ON DELETE CASCADE,
    player_id      BIGINT         NOT NULL REFERENCES players (id),
    position       VARCHAR(20)    NOT NULL,
    purchase_price NUMERIC(10, 2) NOT NULL,
    created_at     TIMESTAMPTZ    NOT NULL DEFAULT now(),
    -- no duplicated players in the same team
    CONSTRAINT uk_lineup_players UNIQUE (lineup_id, player_id)
);

CREATE TABLE lineup_snapshots (
    id                BIGSERIAL PRIMARY KEY,
    round_id          BIGINT         NOT NULL REFERENCES rounds (id),
    fantasy_team_id   BIGINT         NOT NULL REFERENCES fantasy_teams (id),
    formation         VARCHAR(10)    NOT NULL,
    captain_player_id BIGINT         NOT NULL REFERENCES players (id),
    team_value        NUMERIC(10, 2) NOT NULL,
    created_at        TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT uk_lineup_snapshots UNIQUE (round_id, fantasy_team_id)
);

CREATE TABLE lineup_snapshot_players (
    id          BIGSERIAL PRIMARY KEY,
    snapshot_id BIGINT         NOT NULL REFERENCES lineup_snapshots (id) ON DELETE CASCADE,
    player_id   BIGINT         NOT NULL REFERENCES players (id),
    player_name VARCHAR(100)   NOT NULL,
    club_id     BIGINT         NOT NULL REFERENCES clubs (id),
    position    VARCHAR(20)    NOT NULL,
    price       NUMERIC(10, 2) NOT NULL,
    CONSTRAINT uk_lineup_snapshot_players UNIQUE (snapshot_id, player_id)
);

CREATE TABLE player_scores (
    id             BIGSERIAL PRIMARY KEY,
    round_id       BIGINT        NOT NULL REFERENCES rounds (id),
    player_id      BIGINT        NOT NULL REFERENCES players (id),
    match_id       BIGINT        NOT NULL REFERENCES matches (id),
    club_id        BIGINT        NOT NULL REFERENCES clubs (id),
    points         NUMERIC(8, 2) NOT NULL,
    minutes_played INT           NOT NULL,
    goals          INT           NOT NULL DEFAULT 0,
    assists        INT           NOT NULL DEFAULT 0,
    saves          INT           NOT NULL DEFAULT 0,
    yellow_cards   INT           NOT NULL DEFAULT 0,
    red_cards      INT           NOT NULL DEFAULT 0,
    updated_at     TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT uk_player_scores UNIQUE (round_id, player_id)
);
CREATE INDEX ix_player_scores_player ON player_scores (player_id);

CREATE TABLE fantasy_team_scores (
    id              BIGSERIAL PRIMARY KEY,
    round_id        BIGINT        NOT NULL REFERENCES rounds (id),
    fantasy_team_id BIGINT        NOT NULL REFERENCES fantasy_teams (id),
    points          NUMERIC(8, 2) NOT NULL,
    final           BOOLEAN       NOT NULL DEFAULT FALSE,
    updated_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT uk_fantasy_team_scores UNIQUE (round_id, fantasy_team_id)
);

CREATE TABLE scoring_rules (
    id         BIGSERIAL PRIMARY KEY,
    event_type VARCHAR(30)   NOT NULL,
    points     NUMERIC(6, 2) NOT NULL,
    version    BIGINT        NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT uk_scoring_rules_type UNIQUE (event_type)
);

CREATE TABLE scoring_rule_snapshots (
    id         BIGSERIAL PRIMARY KEY,
    round_id   BIGINT        NOT NULL REFERENCES rounds (id),
    event_type VARCHAR(30)   NOT NULL,
    points     NUMERIC(6, 2) NOT NULL,
    created_at TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT uk_scoring_rule_snapshots UNIQUE (round_id, event_type)
);

CREATE TABLE player_price_history (
    id           BIGSERIAL PRIMARY KEY,
    player_id    BIGINT         NOT NULL REFERENCES players (id),
    round_id     BIGINT         NOT NULL REFERENCES rounds (id),
    old_price    NUMERIC(10, 2) NOT NULL,
    new_price    NUMERIC(10, 2) NOT NULL,
    variation    NUMERIC(10, 2) NOT NULL,
    round_points NUMERIC(8, 2)  NOT NULL,
    created_at   TIMESTAMPTZ    NOT NULL DEFAULT now(),
    -- a player is valued at most once per round
    CONSTRAINT uk_player_price_history UNIQUE (player_id, round_id)
);
CREATE INDEX ix_player_price_history_round ON player_price_history (round_id);

CREATE TABLE ranking_history (
    id              BIGSERIAL PRIMARY KEY,
    round_id        BIGINT         NOT NULL REFERENCES rounds (id),
    fantasy_team_id BIGINT         NOT NULL REFERENCES fantasy_teams (id),
    position        INT            NOT NULL,
    round_points    NUMERIC(8, 2)  NOT NULL,
    total_points    NUMERIC(10, 2) NOT NULL,
    patrimony       NUMERIC(10, 2) NOT NULL,
    created_at      TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT uk_ranking_history UNIQUE (round_id, fantasy_team_id)
);
CREATE INDEX ix_ranking_history_team ON ranking_history (fantasy_team_id);

CREATE TABLE market_transactions (
    id              BIGSERIAL PRIMARY KEY,
    fantasy_team_id BIGINT         NOT NULL REFERENCES fantasy_teams (id),
    player_id       BIGINT         NOT NULL REFERENCES players (id),
    round_number    INT,
    type            VARCHAR(10)    NOT NULL CHECK (type IN ('BUY', 'SELL')),
    price           NUMERIC(10, 2) NOT NULL,
    balance_after   NUMERIC(10, 2) NOT NULL,
    created_at      TIMESTAMPTZ    NOT NULL DEFAULT now()
);
CREATE INDEX ix_market_transactions_team ON market_transactions (fantasy_team_id, id DESC);

CREATE TABLE simulation_executions (
    id               BIGSERIAL PRIMARY KEY,
    round_id         BIGINT      NOT NULL REFERENCES rounds (id),
    status           VARCHAR(20) NOT NULL CHECK (status IN ('RUNNING', 'COMPLETED', 'INTERRUPTED', 'FAILED')),
    speed            VARCHAR(20) NOT NULL,
    current_minute   INT         NOT NULL DEFAULT 0,
    started_at       TIMESTAMPTZ NOT NULL,
    finished_at      TIMESTAMPTZ,
    last_progress_at TIMESTAMPTZ,
    error_message    TEXT,
    attempts         INT         NOT NULL DEFAULT 1,
    started_by       VARCHAR(50) NOT NULL,
    version          BIGINT      NOT NULL DEFAULT 0,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    -- a round can never be simulated twice
    CONSTRAINT uk_simulation_executions_round UNIQUE (round_id)
);
-- at most one running simulation at a time
CREATE UNIQUE INDEX ux_simulation_executions_running ON simulation_executions (status) WHERE status = 'RUNNING';

CREATE TABLE simulation_errors (
    id           BIGSERIAL PRIMARY KEY,
    execution_id BIGINT      NOT NULL REFERENCES simulation_executions (id),
    round_id     BIGINT      NOT NULL REFERENCES rounds (id),
    message      TEXT        NOT NULL,
    occurred_at  TIMESTAMPTZ NOT NULL
);
