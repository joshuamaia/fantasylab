package br.com.fantasylab.domain.service;

import java.util.SplittableRandom;

/** Deterministic random generators derived from a base seed and a set of keys. */
public final class SeededRandom {

    private SeededRandom() {
    }

    public static SplittableRandom of(long seed, long... keys) {
        long h = seed ^ 0x9E3779B97F4A7C15L;
        for (long k : keys) {
            h = mix(h + k * 0xBF58476D1CE4E5B9L);
        }
        return new SplittableRandom(h);
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
