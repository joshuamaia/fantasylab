package br.com.fantasylab.domain.port.out;

import java.time.Instant;

public interface ClockPort {
    Instant now();
}
