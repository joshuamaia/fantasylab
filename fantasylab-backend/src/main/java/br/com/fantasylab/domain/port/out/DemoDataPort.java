package br.com.fantasylab.domain.port.out;

/** Removes every row of the database (used by the demo reset). */
public interface DemoDataPort {
    void wipeAll();
}
