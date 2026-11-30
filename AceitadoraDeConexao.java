import java.net.*;
import java.util.*;

public class AceitadoraDeConexao extends Thread
{
    private ServerSocket pedido;
    private volatile boolean ativa = true;

    public AceitadoraDeConexao(String porta) throws Exception {
        if (porta == null)
            throw new Exception("Porta ausente.");
<<<<<<< HEAD

        try {
            this.pedido = new ServerSocket(Integer.parseInt(porta));
        } catch (Exception erro) {
            throw new Exception("Porta invalida");
=======
        }
        try
        {
            this.pedido = new ServerSocket (Integer.parseInt(porta));
        }
        catch (Exception  erro)
        {
            throw new Exception ("Porta invalida ou indisponivel (" + porta + "): " + erro, erro);
>>>>>>> faaf8e6 (tratamento de erros)
        }
    }

    public void desativar() {
        ativa = false;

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
<<<<<<< HEAD
            } catch (Exception ex) {
                if (ativa)
                    System.err.println("Erro ao aceitar conexao: " + ex.getMessage());
=======
            }
            catch (Exception ex)
            {
                System.err.println("Erro ao aceitar conexao: " + ex);
>>>>>>> faaf8e6 (tratamento de erros)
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
<<<<<<< HEAD
                supervisoraDeConexao = new SupervisoraDeConexao(conexao);
            } catch (Exception ex) {
                System.err.println("Erro ao criar supervisora: " + ex.getMessage());
                continue;
=======
                supervisoraDeConexao =
                new SupervisoraDeConexao (conexao);
            }
            catch (Exception ex)
            {
                System.err.println("Erro ao criar supervisora de conexao: " + ex);
                try {
                    conexao.close();
                } catch (Exception erroFechar) {
                    System.err.println("Erro ao fechar conexao: " + erroFechar);
                }
                continue; // antes seguia com supervisora null e dava NullPointerException
>>>>>>> faaf8e6 (tratamento de erros)
            }

            supervisoraDeConexao.start();

            try {
                supervisoraDeConexao.join();
            } catch (InterruptedException erro) {
<<<<<<< HEAD
                Thread.currentThread().interrupt();
                break;
            }
=======
            System.err.println("Aceitadora interrompida: encerrando.");
            Thread.currentThread().interrupt();
            break;
}
            
>>>>>>> faaf8e6 (tratamento de erros)
        }
    }
}
