import java.io.*;
import java.net.*;
import java.util.*;
public class Rating {
    private static final int TEST_SIZE = 100_000_000;
    private static final int N_ROUNDS = 3;

    private final String[] hosts;
    private final int[] portas;
    private final long[] tempos;

    public Rating(String[] hosts, int[] portas) {
        if (hosts == null || portas == null)
            throw new IllegalArgumentException("Servidores ausentes");

        if (hosts.length == 0 || hosts.length != portas.length)
            throw new IllegalArgumentException(
                    "Deve haver exatamente uma porta para cada host");

        this.hosts = hosts;
        this.portas = portas;
        this.tempos = new long[hosts.length];
    }

}