import { Injectable, NgZone, inject, signal } from '@angular/core';
import { Observable, Subject, filter } from 'rxjs';
import { API } from './api.service';
import { AuthService } from './auth.service';
import { LiveEvent } from './models';

export type ConnectionState = 'idle' | 'connecting' | 'open' | 'reconnecting';

/** Max silence tolerated before the stream is considered dead (server heartbeat is every 15 s). */
const HEARTBEAT_TIMEOUT_MS = 40_000;
const RETRY_DELAYS_MS = [1_000, 2_000, 4_000, 8_000, 15_000];

interface RawEvent {
  id: string | null;
  event: string;
  data: string;
}

/**
 * Server-Sent Events client built on fetch() so the JWT travels in the Authorization header,
 * never in the URL (EventSource cannot send headers). Handles reconnection with back-off,
 * Last-Event-ID replay and heartbeat timeouts. Consumers re-read state from the REST API on
 * {@link reconnected$} to recover anything missed while offline.
 */
@Injectable({ providedIn: 'root' })
export class SseService {
  private readonly auth = inject(AuthService);
  private readonly zone = inject(NgZone);
  private readonly events = new Subject<LiveEvent>();
  private readonly reconnectedSubject = new Subject<void>();
  private controller: AbortController | null = null;
  private lastEventId: string | null = null;
  private attempt = 0;
  private retryTimer: ReturnType<typeof setTimeout> | null = null;
  private watchdog: ReturnType<typeof setTimeout> | null = null;
  private active = false;
  private everConnected = false;

  readonly state = signal<ConnectionState>('idle');
  readonly events$: Observable<LiveEvent> = this.events.asObservable();
  /** Emits after a reconnection: subscribers should reload their state from the API. */
  readonly reconnected$: Observable<void> = this.reconnectedSubject.asObservable();

  on<T = unknown>(...types: string[]): Observable<LiveEvent<T>> {
    return this.events$.pipe(filter(e => types.includes(e.type))) as Observable<LiveEvent<T>>;
  }

  connect(): void {
    if (this.active) {
      return;
    }
    this.active = true;
    this.open();
  }

  disconnect(): void {
    this.active = false;
    this.everConnected = false;
    this.lastEventId = null;
    this.clearTimers();
    this.controller?.abort();
    this.controller = null;
    this.state.set('idle');
  }

  private open(): void {
    const token = this.auth.token();
    if (!token || !this.active) {
      this.disconnect();
      return;
    }
    this.state.set(this.everConnected ? 'reconnecting' : 'connecting');
    const controller = new AbortController();
    this.controller = controller;
    const headers: Record<string, string> = {
      Accept: 'text/event-stream',
      Authorization: `Bearer ${token}`
    };
    if (this.lastEventId) {
      headers['Last-Event-ID'] = this.lastEventId;
    }
    this.zone.runOutsideAngular(() => {
      fetch(`${API}/events/stream`, { headers, signal: controller.signal, cache: 'no-store' })
        .then(response => {
          if (response.status === 401) {
            this.zone.run(() => this.auth.expire());
            this.disconnect();
            return;
          }
          if (!response.ok || !response.body) {
            throw new Error(`SSE HTTP ${response.status}`);
          }
          return this.read(response.body, controller);
        })
        .catch(() => undefined)
        .finally(() => {
          if (this.controller === controller) {
            this.scheduleReconnect();
          }
        });
    });
  }

  private async read(body: ReadableStream<Uint8Array>, controller: AbortController): Promise<void> {
    const reader = body.getReader();
    const decoder = new TextDecoder();
    let buffer = '';
    this.armWatchdog(controller);
    const wasReconnect = this.everConnected;
    this.everConnected = true;
    this.attempt = 0;
    this.zone.run(() => {
      this.state.set('open');
      if (wasReconnect) {
        this.reconnectedSubject.next();
      }
    });
    for (;;) {
      const { value, done } = await reader.read();
      if (done) {
        return;
      }
      this.armWatchdog(controller);
      buffer += decoder.decode(value, { stream: true }).replace(/\r\n?/g, '\n');
      let boundary = buffer.indexOf('\n\n');
      while (boundary >= 0) {
        const block = buffer.slice(0, boundary);
        buffer = buffer.slice(boundary + 2);
        const parsed = this.parse(block);
        if (parsed) {
          this.dispatch(parsed);
        }
        boundary = buffer.indexOf('\n\n');
      }
    }
  }

  /** Parses one SSE block following the WHATWG event-stream format. Comments (heartbeats) are ignored. */
  parse(block: string): RawEvent | null {
    let id: string | null = null;
    let event = 'message';
    const data: string[] = [];
    for (const line of block.split('\n')) {
      if (!line || line.startsWith(':')) {
        continue;
      }
      const colon = line.indexOf(':');
      const field = colon < 0 ? line : line.slice(0, colon);
      let value = colon < 0 ? '' : line.slice(colon + 1);
      if (value.startsWith(' ')) {
        value = value.slice(1);
      }
      if (field === 'id') {
        id = value;
      } else if (field === 'event') {
        event = value;
      } else if (field === 'data') {
        data.push(value);
      }
    }
    return data.length ? { id, event, data: data.join('\n') } : null;
  }

  private dispatch(raw: RawEvent): void {
    if (raw.id) {
      this.lastEventId = raw.id;
    }
    let payload: unknown;
    try {
      payload = JSON.parse(raw.data);
    } catch {
      return;
    }
    const envelope: LiveEvent = raw.event === 'CONNECTED'
      ? { id: raw.id ?? '', type: 'CONNECTED', roundId: null, timestamp: new Date().toISOString(), payload }
      : payload as LiveEvent;
    this.zone.run(() => this.events.next(envelope));
  }

  private armWatchdog(controller: AbortController): void {
    if (this.watchdog) {
      clearTimeout(this.watchdog);
    }
    this.watchdog = setTimeout(() => controller.abort(), HEARTBEAT_TIMEOUT_MS);
  }

  private scheduleReconnect(): void {
    this.clearTimers();
    this.controller = null;
    if (!this.active) {
      return;
    }
    this.zone.run(() => this.state.set('reconnecting'));
    const delay = RETRY_DELAYS_MS[Math.min(this.attempt, RETRY_DELAYS_MS.length - 1)];
    this.attempt++;
    this.retryTimer = setTimeout(() => this.open(), delay);
  }

  private clearTimers(): void {
    if (this.retryTimer) {
      clearTimeout(this.retryTimer);
      this.retryTimer = null;
    }
    if (this.watchdog) {
      clearTimeout(this.watchdog);
      this.watchdog = null;
    }
  }
}
