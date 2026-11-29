import java.net.*;
import java.util.*;

public class AceitadoraDeConexao extends Thread
{
    private ServerSocket        pedido;

    public AceitadoraDeConexao(String porta) throws Exception {
        if (porta==null) {
            throw new Exception("Porta ausente.");
        }
        try
        {
            this.pedido = new ServerSocket (Integer.parseInt(porta));
        }
        catch (Exception  erro)
        {
            throw new Exception ("Porta invalida");
        }
    }

    public void run ()
    {
        for(;;)
        {
            Socket conexao=null;
            try {
                conexao = this.pedido.accept();
            }
            catch (Exception ex)
            {
                continue;
            }

            SupervisoraDeConexao supervisoraDeConexao=null;
            try {
                supervisoraDeConexao =
                new SupervisoraDeConexao (conexao);
            }
            catch (Exception ex)
            {
                
            }
            supervisoraDeConexao.start();
            try {
                supervisoraDeConexao.join();
            } catch (InterruptedException erro) {
            Thread.currentThread().interrupt();
            break;
}
            
        }
    }
}
