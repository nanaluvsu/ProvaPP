import java.io.*;
import java.net.*;
import java.util.*;

public class Rating {
    private static final int TEST_SIZE = 500_000;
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

    private Vector<Byte> gerarVetor() {
        System.out.println("Gerando vetor de tamanho " + TEST_SIZE);

        Vector<Byte> vetor = new Vector<>(TEST_SIZE);
        Random random = new Random();

        for (int i = 0; i < TEST_SIZE; i++) {
            byte elem = (byte) (random.nextInt(256) - 128);
            vetor.add(elem);
        }

        return vetor;
    }

    private Vector<Byte> gerarSegmento(Vector<Byte> vetor, int inicio, int fim) {
        Vector<Byte> segmento = new Vector<>(fim - inicio);

        for (int i = inicio; i < fim; i++) {
            segmento.add(vetor.get(i));
        }

        return segmento;
    }

    private long testarServidor(String host, int porta, Vector<Byte> segmento)
            throws Exception {
        Socket socket = null;
        Parceiro servidor = null;

        try {
            socket = new Socket(host, porta);

            ObjectOutputStream saida =
                    new ObjectOutputStream(socket.getOutputStream());

            ObjectInputStream entrada =
                    new ObjectInputStream(socket.getInputStream());

            servidor = new Parceiro(socket, entrada, saida);

            long inicio = System.nanoTime();

            servidor.recebeComunicado(new PedidoOrdenacao(segmento));

            Comunicado resposta = servidor.enviaComunicado();

            long fim = System.nanoTime();

            if (!(resposta instanceof ResultadoOrdenacao)) {
                throw new Exception("Resposta inesperada do servidor "
                        + host + ":" + porta);
            }

            servidor.recebeComunicado(new PedidoSaida());

            return (fim - inicio) / 1_000_000;
        } finally {
            if (servidor != null) {
                try {
                    servidor.goodbye();
                } catch (Exception erro) {
                    System.err.println("Erro ao fechar " + host + ":" + porta);
                }
            } else if (socket != null) {
                try {
                    socket.close();
                } catch (IOException erro) {
                    System.err.println("Erro ao fechar o socket.");
                }
            }
        }
    }

    public long[] executar() throws Exception {
        Vector<Byte> vetor = gerarVetor();

        for (int i = 0; i < hosts.length; i++) {
            int inicio = i * vetor.size() / hosts.length;
            int fim = (i + 1) * vetor.size() / hosts.length;

            Vector<Byte> segmento = gerarSegmento(vetor, inicio, fim);
            long soma = 0;

            for (int rodada = 1; rodada <= N_ROUNDS; rodada++) {
                System.out.println("Servidor " + hosts[i] + ":" + portas[i]
                        + " - rodada " + rodada);

                long tempo = testarServidor(
                        hosts[i], portas[i], segmento);

                soma += tempo;

                System.out.println(hosts[i] + ":" + portas[i]
                        + " levou " + tempo + " ms");
            }

            tempos[i] = soma / N_ROUNDS;
        }

        return tempos;
    }

    public void salvarResultado(String nomeArquivo) throws IOException {
        try (PrintWriter arquivo = new PrintWriter(
                new BufferedWriter(new FileWriter(nomeArquivo)))) {
            arquivo.println("host,porta,tempo_medio_ms");

            for (int i = 0; i < hosts.length; i++) {
                arquivo.println(hosts[i] + "," + portas[i] + "," + tempos[i]);
            }
        }

        System.out.println("Resultados salvos em " + nomeArquivo);
    }

    public long[] getTempos() {
        return tempos;
    }

    public static void main(String[] args) {
        if (args.length < 1) {
            System.out.println(
                    "Uso: java Rating host:porta [host:porta ...]");
            return;
        }

        String[] hosts = new String[args.length];
        int[] portas = new int[args.length];

        try {
            for (int i = 0; i < args.length; i++) {
                String[] endereco = args[i].split(":", 2);

                if (endereco.length != 2)
                    throw new Exception();

                hosts[i] = endereco[0];
                portas[i] = Integer.parseInt(endereco[1]);

                if (portas[i] < 1 || portas[i] > 65535)
                    throw new Exception();
            }

            Rating rating = new Rating(hosts, portas);
            rating.executar();
            rating.salvarResultado("rating.txt");
        } catch (Exception erro) {
            System.err.println("Falha no benchmark: " + erro.getMessage());
        }
    }
}