import java.util.Scanner;
import java.util.Vector;
import java.util.InputMismatchException;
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

        if (hosts == null || portas == null || hosts.length != portas.length)  {
            throw new IllegalArgumentException("Cada host deve possuir uma porta correspondente.");
        }
            
        this.hosts = hosts;
        this.portas = portas;
    }

    public long getDuracao() {
        return duracao;
    }

    public Vector<Byte> getVetor() {
        return vetor;
    }

    private Vector<Vector<Byte>> dividirVetor() {
        Vector<Vector<Byte>> segmentos = new Vector<>();

        if (vetor == null)
            throw new IllegalArgumentException("Vetor ausente.");

        int quantidade = hosts.length;

        if (quantidade == 0)
            throw new IllegalArgumentException("Nenhum servidor foi informado.");

        for (int i = 0; i < quantidade; i++) {
            int inicio = i * vetor.size() / quantidade;
            int fim = (i + 1) * vetor.size() / quantidade;

            segmentos.add(new Vector<>(vetor.subList(inicio, fim)));
        }

        return segmentos;
    }

    private ResultadoOrdenacao solicitarOrdenacao (String host, int porta, Vector<Byte> segmento) throws Exception {

        try (Socket socket = new Socket(host, porta);
             ObjectOutputStream saida = new ObjectOutputStream(socket.getOutputStream());
             ObjectInputStream entrada = new ObjectInputStream(socket.getInputStream())) {
            PedidoOrdenacao pedido = new PedidoOrdenacao(segmento);
            saida.writeObject(pedido);
            saida.flush();
            Comunicado resposta = (Comunicado) entrada.readObject();
            if (!(resposta instanceof ResultadoOrdenacao))
                throw new Exception("Resposta inesperada do servidor " + host + ":" + porta);

            return (ResultadoOrdenacao) resposta;
        }
    }

    private ResultadoMerge solicitarMerge(
        String host,
        int porta,
        Vector<Byte> primeiro,
        Vector<Byte> segundo
    ) throws Exception {

        try (Socket socket = new Socket(host, porta);
             ObjectOutputStream saida = new ObjectOutputStream(socket.getOutputStream());
             ObjectInputStream entrada = new ObjectInputStream(socket.getInputStream())) {

            PedidoMerge pedido = new PedidoMerge(primeiro, segundo);
            saida.writeObject(pedido);
            saida.flush();

            Object resposta = entrada.readObject();

            if (!(resposta instanceof ResultadoMerge)) {
                throw new Exception("Resposta inesperada do servidor " + host + ":" + porta);
            }
                

            return (ResultadoMerge) resposta;
        }
    }

    private Vector<Byte> juntarResultados(
        Vector<Vector<Byte>> resultadosOrdenados
    ) throws Exception {

        while (resultadosOrdenados.size() > 1) {
            Vector<Vector<Byte>> proximaRodada = new Vector<>();

            for (int i = 0; i + 1 < resultadosOrdenados.size(); i += 2) {
                int servidor = i / 2 % hosts.length;

                ResultadoMerge resultado = solicitarMerge(
                    hosts[servidor],
                    portas[servidor],
                    resultadosOrdenados.get(i),
                    resultadosOrdenados.get(i + 1)
                );

                if (resultado.getVetor() == null) {
                    throw new Exception("Servidor retornou um merge vazio.");
                }
                    

                proximaRodada.add(resultado.getVetor());
            }

            if (resultadosOrdenados.size() % 2 != 0) {
                proximaRodada.add(
                    resultadosOrdenados.get(resultadosOrdenados.size() - 1)
                );
            }

            resultadosOrdenados = proximaRodada;
        }

        if (resultadosOrdenados.isEmpty())
            return new Vector<>();

        return resultadosOrdenados.get(0);
    }

    @Override
    public void run() {
        long inicioTempo = System.currentTimeMillis();

        try {
            Vector<Vector<Byte>> segmentos = dividirVetor();
            Vector<Vector<Byte>> resultadosOrdenados = new Vector<>();

            for (int i = 0; i < segmentos.size(); i++) {
                ResultadoOrdenacao resultado = solicitarOrdenacao(
                    hosts[i],
                    portas[i],
                    segmentos.get(i)
                );

                if (resultado.getVetor() == null)
                    throw new Exception(
                        "Servidor " + hosts[i] + ":" + portas[i]
                        + " retornou uma ordenacao vazia."
                    );

                resultadosOrdenados.add(resultado.getVetor());
            }

            vetor = juntarResultados(resultadosOrdenados);
        } catch (Exception erro) {
            System.err.println("Erro no distribuidor: " + erro.getMessage());
        }

        duracao = System.currentTimeMillis() - inicioTempo;
    }
}
