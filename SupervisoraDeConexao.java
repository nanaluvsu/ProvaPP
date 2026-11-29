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
    private ArrayList<Parceiro> usuarios;

    public SupervisoraDeConexao(Parceiro parceiro, Socket conexao, ArrayList<Parceiro> usuarios) {
        this.parceiro = parceiro;
        this.conexao = conexao;
        this.usuarios = usuarios;
    }

    public SupervisoraDeConexao(Socket conexao, ArrayList<Parceiro> usuarios) {
        this.conexao = conexao;
        this.usuarios = usuarios;
    }
    
    @Override
    public void run() {
        ObjectOutputStream saida = null;
        ObjectInputStream entrada = null;

        try {
            saida = new ObjectOutputStream(
                conexao.getOutputStream()
            );

            entrada = new ObjectInputStream(
                conexao.getInputStream()
            );

            parceiro = new Parceiro(conexao, saida, entrada);

            while (true) {
                Comunicado comunicado = parceiro.enviaComunicado();

                if (comunicado instanceof PedidoOrdenacao) {
                    PedidoOrdenacao pedido =
                        (PedidoOrdenacao) comunicado;

                    Vector<Byte> vetorOrdenado =
                        ordenar(pedido.getVetor());

                    parceiro.recebeMensagem(
                        new ResultadoOrdenacao(vetorOrdenado)
                    );
                } else if (comunicado instanceof PedidoMerge) {
                    PedidoMerge pedido =
                        (PedidoMerge) comunicado;

                    Juntadora juntadora = new Juntadora(
                        pedido.getPrimeiro(),
                        pedido.getSegundo()
                    );

                    juntadora.start();
                    juntadora.join();

                    parceiro.recebeMensagem(
                        new ResultadoMerge(juntadora.getResultado())
                    );
                } else if (comunicado instanceof PedidoParaSair) {
                    break;
                }
            }
        } catch (Exception erro) {
            System.err.println(
                "Erro na supervisora: " + erro.getMessage()
            );
        } finally {
            try {
                parceiro.adeus();
            } catch (Exception erro) {
                System.err.println(
                    "Erro ao fechar conexão: " + erro.getMessage()
                );
            }
        }
    }
}