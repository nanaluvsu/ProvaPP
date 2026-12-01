/* SupervisoraDeConexao
    Atende às mensagens solicitando ordenação ou merge.
*/

/*
    "Classe que deverá conter um vetor": Supervisora será ligada ao socket. Dentro do socket, ocorre a ordenação do vetor. 
*/
import java.io.*;
import java.net.*;
import java.util.*;

public class SupervisoraDeConexao extends Thread {
    private Parceiro parceiro;
    private Socket conexao;
    private volatile boolean desativada;

    public SupervisoraDeConexao(Parceiro parceiro, Socket conexao ) {
        this.parceiro = parceiro;
        this.conexao = conexao;
    }

    public SupervisoraDeConexao(Socket conexao) {
        this.conexao = conexao;
    }

    public Vector<Byte> ordenar(Vector<Byte> vetor) throws Exception {
        if (vetor == null)
            throw new Exception("Vetor ausente.");

        if (vetor.isEmpty())
            return new Vector<>();

        int quantidade = Math.max(1, Runtime.getRuntime().availableProcessors() - 1);

        quantidade = Math.min(quantidade, vetor.size());

        int inicio = 0;
        Processadora[] processadoras = new Processadora[quantidade];

        for (int i = 0; i < quantidade; i++) {
            int fim = (i + 1) * vetor.size() / quantidade;

            processadoras[i] = new Processadora(vetor, inicio, fim);

            processadoras[i].setName(
                    "Processadora " + (i + 1));

            processadoras[i].start();
            inicio = fim;
        }

        Vector<Vector<Byte>> partes = new Vector<>();

        for (Processadora processadora : processadoras) {
            processadora.join();

            partes.add(
                    processadora.getParteVetor());
        }

        while (partes.size() > 1) {
            Vector<Vector<Byte>> novaRodada = new Vector<>();

            Juntadora[] juntadoras = new Juntadora[partes.size() / 2];

            for (int i = 0; i < juntadoras.length; i++) {
                juntadoras[i] = new Juntadora(
                        partes.get(i * 2),
                        partes.get(i * 2 + 1));

                juntadoras[i].setName(
                        "Juntadora " + (i + 1));

                juntadoras[i].start();
            }

            for (Juntadora juntadora : juntadoras) {
                juntadora.join();

                novaRodada.add(juntadora.getResultado());
            }

            if (partes.size() % 2 != 0) {
                novaRodada.add(
                        partes.lastElement());
            }

            partes = novaRodada;
        }

        return partes.get(0);
    }

    public void desativar() {
        desativada = true;

        if (parceiro != null) {
            try {
                parceiro.recebeComunicado(new AvisoDesativacao());
                parceiro.goodbye();
            } catch (Exception erro) {
                System.err.println("Erro ao avisar desativacao: "
                        + erro.getMessage());
            }
        }
    }

    @Override
    public void run() {
        ObjectOutputStream saida = null;
        ObjectInputStream entrada = null;

        try {
            saida = new ObjectOutputStream(
                    conexao.getOutputStream());

            entrada = new ObjectInputStream(
                    conexao.getInputStream());

            parceiro = new Parceiro(conexao, entrada, saida);

            while (true) {
                Comunicado comunicado = parceiro.enviaComunicado();

                if (comunicado instanceof PedidoOrdenacao) {
                    PedidoOrdenacao pedido = (PedidoOrdenacao) comunicado;

                    Vector<Byte> vetorOrdenado = ordenar(pedido.getVetor());

                    parceiro.recebeComunicado(
                            new ResultadoOrdenacao(vetorOrdenado));
                } else if (comunicado instanceof PedidoMerge) {
                    PedidoMerge pedido = (PedidoMerge) comunicado;

                    Juntadora juntadora = new Juntadora(
                            pedido.getPrimeiro(),
                            pedido.getSegundo());

                    juntadora.start();
                    juntadora.join();

                    parceiro.recebeComunicado(
                            new ResultadoMerge(juntadora.getResultado()));
                } else if (comunicado instanceof PedidoSaida) {
                    break;
                }
            }
        } catch (Exception ex) {
            System.err.println("Erro na supervisora: " + ex.getMessage());
        } finally {
            try {
                parceiro.goodbye();
            } catch (Exception ex) {
                System.err.println("Erro ao fechar conexao: " + ex.getMessage());
            }
        }
    }
}