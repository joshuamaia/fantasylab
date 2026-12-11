import { LineupPlayer, SnapshotPlayer } from '../core/models';
import { PitchPlayer } from './pitch.component';

/** Reads a CSS custom property from the document (theme-aware chart colours). */
export function cssVar(name: string): string {
  return getComputedStyle(document.documentElement).getPropertyValue(name).trim();
}

/** Shared Chart.js options matching the FantasyLab look in both themes. */
export function baseChartOptions(extra: { suggestedMin?: number; money?: boolean } = {}): Record<string, unknown> {
  const text = cssVar('--fl-muted') || '#8ba196';
  const grid = cssVar('--fl-border') || '#1f2d26';
  return {
    maintainAspectRatio: false,
    responsive: true,
    animation: { duration: 500 },
    interaction: { intersect: false, mode: 'index' },
    plugins: {
      legend: { display: false },
      tooltip: {
        backgroundColor: '#0b120f',
        titleColor: '#e6efe9',
        bodyColor: '#e6efe9',
        borderColor: '#22c56f',
        borderWidth: 1,
        padding: 10,
        displayColors: false
      }
    },
    scales: {
      x: { ticks: { color: text }, grid: { display: false }, border: { display: false } },
      y: {
        suggestedMin: extra.suggestedMin,
        ticks: { color: text },
        grid: { color: grid },
        border: { display: false }
      }
    }
  };
}

export function lineDataset(label: string, data: number[], color = '#22c56f'): Record<string, unknown> {
  return {
    label,
    data,
    borderColor: color,
    backgroundColor: (context: { chart: { ctx: CanvasRenderingContext2D; chartArea?: { top: number; bottom: number } } }) => {
      const area = context.chart.chartArea;
      if (!area) {
        return 'rgba(34,197,111,.15)';
      }
      const gradient = context.chart.ctx.createLinearGradient(0, area.top, 0, area.bottom);
      gradient.addColorStop(0, 'rgba(34,197,111,.35)');
      gradient.addColorStop(1, 'rgba(34,197,111,0)');
      return gradient;
    },
    fill: true,
    tension: 0.35,
    borderWidth: 3,
    pointRadius: 4,
    pointBackgroundColor: color,
    pointBorderColor: '#ffffff',
    pointBorderWidth: 2
  };
}

export function barDataset(label: string, data: number[]): Record<string, unknown> {
  return {
    label,
    data,
    backgroundColor: data.map(v => (v >= 0 ? 'rgba(34,197,111,.85)' : 'rgba(251,90,124,.85)')),
    borderRadius: 8,
    maxBarThickness: 38
  };
}

export function toPitchPlayers(players: LineupPlayer[], usePoints: boolean): PitchPlayer[] {
  return players.map(lp => ({
    id: lp.player.id,
    name: lp.player.name,
    club: lp.player.club,
    position: lp.player.position,
    avatarSeed: lp.player.avatarSeed,
    price: lp.player.price,
    points: usePoints ? lp.livePoints : null,
    captain: lp.captain,
    status: lp.player.status
  }));
}

export function snapshotToPitch(players: SnapshotPlayer[]): PitchPlayer[] {
  return players.map(p => ({
    id: p.playerId,
    name: p.playerName,
    club: p.club,
    position: p.position,
    avatarSeed: p.avatarSeed,
    price: p.price,
    points: p.points,
    captain: p.captain
  }));
}
