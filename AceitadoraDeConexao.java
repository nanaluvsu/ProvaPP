import java.net.*;
import java.util.*;

public class AceitadoraDeConexao extends Thread
{
    private ServerSocket pedido;
    private volatile boolean ativa = true;
    private volatile SupervisoraDeConexao supervisoraAtual;

    public AceitadoraDeConexao(String porta) throws Exception {
        if (porta == null)
            throw new Exception("Porta ausente.");

        try {
            this.pedido = new ServerSocket(Integer.parseInt(porta));
        } catch (Exception erro) {
            throw new Exception ("Porta invalida ou indisponivel (" + porta + "): " + erro, erro);
        }
    }

    public void desativar() {
        ativa = false;

        if (supervisoraAtual != null)
            supervisoraAtual.desativar();

        try {
            if (pedido != null && !pedido.isClosed())
                pedido.close();
        } catch (Exception erro) {
            System.err.println("Erro ao desativar a aceitadora: " + erro.getMessage());
        }
    }

    public void run() {
        while (ativa) {
            Socket conexao = null;

            try {
                conexao = this.pedido.accept();
            } catch (Exception ex) {
                if (ativa)
                    System.err.println("Erro ao aceitar conexao: " + ex.getMessage());
                continue;
            }

            if (!ativa) {
                try {
                    conexao.close();
                } catch (Exception erro) {
                }
                break;
            }

            SupervisoraDeConexao supervisoraDeConexao = null;

            try {
                supervisoraDeConexao = new SupervisoraDeConexao(conexao);
            } catch (Exception ex) {
                System.err.println("Erro ao criar supervisora: " + ex.getMessage());
                try {
                    conexao.close();
                } catch (Exception e) {
                    System.err.println("Erro ao fechar conexao: " + e.getMessage());
                }
                continue;
            }

            supervisoraAtual = supervisoraDeConexao;
            supervisoraDeConexao.start();

            try {
                supervisoraDeConexao.join();
            } catch (InterruptedException erro) {
                Thread.currentThread().interrupt();
                break;
            }

            if (supervisoraAtual == supervisoraDeConexao)
                supervisoraAtual = null;
        }

        
    }
}
