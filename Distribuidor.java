import java.util.*;
import java.io.File;
import java.io.IOException;
import java.net.Socket;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

/*
 * Distribuidor:
 * Recebe o vetor do Cliente, divide-o entre os servidores e coordena
 * os pedidos de ordenacao e merge enviados pela rede.
 */
public class Distribuidor extends Thread {
    private Vector<Byte> vetor;
    private int n;

    private String[] hosts;
    private int[] portas;

    private long duracao;
    private Scanner teclado;

    private Socket[] conexoes;
    private ObjectOutputStream[] transmissores;
    private ObjectInputStream[] receptores;

    private boolean sucesso = false;

    public Distribuidor(Scanner teclado) {
        this.teclado = teclado;
    }

    public Distribuidor(Vector<Byte> vetor, int n) {
        this.vetor = vetor;
        this.n = n;
    }

    public Distribuidor(Vector<Byte> vetor, String[] hosts, int[] portas) {
        this.vetor = vetor;
        this.n = vetor == null ? 0 : vetor.size();

        if (hosts == null || portas == null || hosts.length != portas.length) {
            throw new IllegalArgumentException("Cada host deve possuir uma porta correspondente.");
        }

        this.hosts = hosts;
        this.portas = portas;
        this.conexoes = new Socket[hosts.length];
        this.transmissores = new ObjectOutputStream[hosts.length];
        this.receptores = new ObjectInputStream[hosts.length];
    }

    public long getDuracao() {
        return duracao;
    }

    public Vector<Byte> getVetor() {
        return vetor;
    }

    public boolean foiBemSucedido() {
        return sucesso;
    }

    private Vector<Vector<Byte>> dividirVetor() {
        Vector<Vector<Byte>> segmentos = new Vector<>();

        if (vetor == null)
            throw new IllegalArgumentException("Vetor ausente.");

        if (vetor.isEmpty())
            throw new IllegalArgumentException("O vetor esta vazio.");

        if (hosts == null || hosts.length == 0)
            throw new IllegalArgumentException("Nenhum servidor foi informado.");

        ordenaHost();

        int quantidade = Math.min(hosts.length, vetor.size());
        int[] tamanhos = new int[quantidade];
        double[] pesos = new double[quantidade];
        double somaPesos = 0.0;

        long somaTempos = 0;
        int servidoresMedidos = 0;

        for (int i = 0; i < quantidade; i++) {
            long tempo = lerDesempenho(hosts[i], portas[i]);

            if (tempo != Long.MAX_VALUE && tempo > 0) {
                somaTempos += tempo;
                servidoresMedidos++;
            }
        }

        double tempoMedio = servidoresMedidos == 0
                ? 1.0
                : (double) somaTempos / servidoresMedidos;

        for (int i = 0; i < quantidade; i++) {
            long tempo = lerDesempenho(hosts[i], portas[i]);

            if (tempo == Long.MAX_VALUE || tempo <= 0)
                tempo = (long) tempoMedio;

            pesos[i] = 1.0 / tempo;
            somaPesos += pesos[i];
        }

        int[] inteiros = new int[quantidade];
        double[] restos = new double[quantidade];
        int elementosExtras = vetor.size() - quantidade;

        for (int i = 0; i < quantidade; i++) {
            double extraExato = elementosExtras * pesos[i] / somaPesos;
            inteiros[i] = (int) extraExato;
            restos[i] = extraExato - inteiros[i];
            tamanhos[i] = 1 + inteiros[i];
        }

        int tamanhoDistribuido = quantidade;

        for (int i = 0; i < quantidade; i++)
            tamanhoDistribuido += inteiros[i];

        int restante = vetor.size() - tamanhoDistribuido;

        Integer[] indices = new Integer[quantidade];

        for (int i = 0; i < quantidade; i++)
            indices[i] = i;

        Arrays.sort(indices, (a, b) ->
                Double.compare(restos[b], restos[a]));

        for (int i = 0; i < restante; i++)
            tamanhos[indices[i]]++;

        int inicio = 0;

        for (int i = 0; i < quantidade; i++) {
            int fim = inicio + tamanhos[i];

            segmentos.add(new Vector<>(
                    vetor.subList(inicio, fim)));

            inicio = fim;
        }

        return segmentos;
    }

    private ResultadoOrdenacao solicitarOrdenacao(String host, int porta, Vector<Byte> segmento) throws Exception {
        abrirConexao(host, porta);

        int indice = indiceServidor(host, porta);
        transmissores[indice].writeObject(new PedidoOrdenacao(segmento));
        transmissores[indice].flush();

        Comunicado resposta = (Comunicado) receptores[indice].readObject();

        if (resposta instanceof AvisoDesativacao)
            throw new Exception("SERVIDOR_DESATIVANDO: o servidor "
                    + host + ":" + porta
                    + " esta sendo desativado.");

        if (!(resposta instanceof ResultadoOrdenacao))
            throw new Exception("Resposta inesperada do servidor " + host + ":" + porta);

        return (ResultadoOrdenacao) resposta;
    }

    private ResultadoMerge solicitarMerge(
            String host,
            int porta,
            Vector<Byte> primeiro,
            Vector<Byte> segundo) throws Exception {
        abrirConexao(host, porta);

        int indice = indiceServidor(host, porta);
        transmissores[indice].writeObject(new PedidoMerge(primeiro, segundo));
        transmissores[indice].flush();

        Comunicado resposta = (Comunicado) receptores[indice].readObject();

        if (resposta instanceof AvisoDesativacao)
            throw new Exception("SERVIDOR_DESATIVANDO: o servidor "
                    + host + ":" + porta
                    + " esta sendo desativado.");

        if (!(resposta instanceof ResultadoMerge))
            throw new Exception("Resposta inesperada do servidor " + host + ":" + porta);

        return (ResultadoMerge) resposta;
    }

    private Vector<Byte> juntarResultados(
            Vector<Vector<Byte>> resultadosOrdenados) throws Exception {

        while (resultadosOrdenados.size() > 1) {
            Vector<Vector<Byte>> proximaRodada = new Vector<>();

            for (int i = 0; i + 1 < resultadosOrdenados.size(); i += 2) {
                int servidor = i / 2 % hosts.length;

                ResultadoMerge resultado = solicitarMerge(
                        hosts[servidor],
                        portas[servidor],
                        resultadosOrdenados.get(i),
                        resultadosOrdenados.get(i + 1));

                if (resultado.getVetor() == null) {
                    throw new Exception("Servidor retornou um merge vazio.");
                }

                proximaRodada.add(resultado.getVetor());
            }

            if (resultadosOrdenados.size() % 2 != 0) {
                proximaRodada.add(
                        resultadosOrdenados.get(resultadosOrdenados.size() - 1));
            }

            resultadosOrdenados = proximaRodada;
        }

        if (resultadosOrdenados.isEmpty())
            return new Vector<>();

        return resultadosOrdenados.get(0);
    }

    private long lerDesempenho(String host, int porta) {
        File arquivo = new File("rating.txt");

        if (!arquivo.exists())
            return Long.MAX_VALUE;

        try (Scanner leitor = new Scanner(arquivo)) {
            while (leitor.hasNextLine()) {
                String linha = leitor.nextLine().trim();
                String[] campos = linha.split(",");

                if (campos.length == 3
                        && campos[0].equals(host)
                        && Integer.parseInt(campos[1]) == porta) {
                    return Long.parseLong(campos[2]);
                }
            }
        } catch (IOException | NumberFormatException erro) {
            System.err.println("Erro ao ler rating.txt: " + erro.getMessage());
        }

        return Long.MAX_VALUE;
    }

    private void ordenaHost() {
        Integer[] indices = new Integer[hosts.length];

        for (int i = 0; i < indices.length; i++)
            indices[i] = i;

        Arrays.sort(indices, (a, b) -> Long.compare(
                lerDesempenho(hosts[a], portas[a]),
                lerDesempenho(hosts[b], portas[b])));

        String[] hostsOrdenados = new String[hosts.length];
        int[] portasOrdenadas = new int[portas.length];

        for (int i = 0; i < indices.length; i++) {
            int indiceOriginal = indices[i];
            hostsOrdenados[i] = hosts[indiceOriginal];
            portasOrdenadas[i] = portas[indiceOriginal];
        }

        hosts = hostsOrdenados;
        portas = portasOrdenadas;
    }

    private int indiceServidor(String host, int porta) {
        for (int i = 0; i < hosts.length; i++) {
            if (hosts[i].equals(host) && portas[i] == porta)
                return i;
        }

        throw new IllegalArgumentException("Servidor nao encontrado: "
                + host + ":" + porta);
    }

    private void abrirConexao(String host, int porta) throws Exception {
        int indice = indiceServidor(host, porta);

        if (conexoes[indice] != null)
            return;

        try {
            conexoes[indice] = new Socket(host, porta);
        } catch (java.net.ConnectException erro) {
            throw new Exception("SERVIDOR_INDISPONIVEL: o servidor "
                    + host + ":" + porta
                    + " esta desativado ou nao esta aceitando conexoes.");
        }

        transmissores[indice] = new ObjectOutputStream(
                conexoes[indice].getOutputStream());
        receptores[indice] = new ObjectInputStream(
                conexoes[indice].getInputStream());
    }

    public void encerrarConexoes() {
        if (conexoes == null)
            return;

        for (int i = 0; i < conexoes.length; i++) {
            if (conexoes[i] == null)
                continue;

            try {
                if (transmissores[i] != null)
                    transmissores[i].writeObject(new PedidoSaida());

                if (transmissores[i] != null)
                    transmissores[i].flush();
            } catch (Exception erro) {
                System.err.println("Erro ao enviar PedidoSaida para "
                        + hosts[i] + ":" + portas[i]);
            }

            try {
                if (receptores[i] != null)
                    receptores[i].close();
                if (transmissores[i] != null)
                    transmissores[i].close();
                conexoes[i].close();
            } catch (Exception erro) {
                System.err.println("Erro ao fechar conexao com "
                        + hosts[i] + ":" + portas[i]);
            }

            receptores[i] = null;
            transmissores[i] = null;
            conexoes[i] = null;
        }
    }

    @Override
    public void run() {
        long inicioTempo = System.currentTimeMillis();

        try {
            ordenaHost();
            Vector<Vector<Byte>> segmentos = dividirVetor();
            Vector<Vector<Byte>> resultadosOrdenados = new Vector<>();

            for (int i = 0; i < segmentos.size(); i++) {
                ResultadoOrdenacao resultado = solicitarOrdenacao(
                        hosts[i],
                        portas[i],
                        segmentos.get(i));

                if (resultado.getVetor() == null)
                    throw new Exception(
                            "Servidor " + hosts[i] + ":" + portas[i]
                                    + " retornou uma ordenacao vazia.");

                resultadosOrdenados.add(resultado.getVetor());
            }

            vetor = juntarResultados(resultadosOrdenados);
            sucesso = vetor != null && !vetor.isEmpty();
        } catch (Exception erro) {
            sucesso = false;

            if (erro.getMessage() != null
                    && erro.getMessage().startsWith("SERVIDOR_DESATIVANDO")) {
                System.out.println(erro.getMessage());
                System.out.println("Operacao encerrada: o servidor foi desativado.");
            } else if (erro.getMessage() != null
                    && erro.getMessage().startsWith("SERVIDOR_INDISPONIVEL")) {
                System.out.println(erro.getMessage());
            } else if (erro.getMessage() != null
                    && erro.getMessage().contains("Connection refused")) {
                System.out.println("SERVIDOR_INDISPONIVEL: nenhum servidor esta aceitando conexoes nessa porta.");
            } else {
                System.err.println("Erro no distribuidor: " + erro.getMessage());
            }
        } finally {
            encerrarConexoes();
        }

        duracao = System.currentTimeMillis() - inicioTempo;
    }
}
