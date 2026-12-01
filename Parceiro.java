import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.Semaphore;
public class Parceiro {
    private Socket conexao;
    private ObjectInputStream receptor; //receptor
    private ObjectOutputStream transmissor; // transmissor
    private Comunicado proxComunicado = null;

    private Semaphore mutex = new Semaphore(1, true); //pesquisar o que a 2 variavel quer dizer.

    public Socket getConexao() {
        return conexao;
    }
    public void setConexao(Socket conexao) {
        this.conexao = conexao;
    }
    public ObjectInputStream getReceptor() {
        return receptor;
    }
    
    public void setReceptor(ObjectInputStream receptor) {
        this.receptor = receptor;
    }
    public ObjectOutputStream getTransmissor() {
        return transmissor;
    }
    public void setTransmissor(ObjectOutputStream transmissor) {
        this.transmissor = transmissor;
    }

    public Parceiro(Socket conexao, ObjectInputStream receptor, ObjectOutputStream input) {
        setConexao(conexao);
        setReceptor(receptor);
        setTransmissor(input);
    }
    
    public void recebeComunicado(Comunicado com) throws Exception {
        try {
            transmissor = getTransmissor();
            transmissor.writeObject(com);
            transmissor.flush();
        } catch (IOException ex) {
            System.err.println("Erro na transmissao: " + ex.getMessage());
            throw new Exception("Erro na transmissao: " + ex.getMessage());
        }
        
    }

    public Comunicado lookAhead() throws Exception {
        try {
            this.mutex.acquireUninterruptibly();
            try {
                if (this.proxComunicado == null) {
                    this.proxComunicado = (Comunicado) getReceptor().readObject();
                }
            } finally {
                this.mutex.release(); // libera mesmo se a leitura falhar (antes o mutex ficava preso)
            }
            return this.proxComunicado;

        } catch (Exception ex) {
            throw new Exception("Erro ao ler mensagem: " + ex, ex);
        }
    }

    public Comunicado enviaComunicado() throws Exception
    {
        try
        {
            if (this.proxComunicado==null) this.proxComunicado = (Comunicado)this.receptor.readObject();
            Comunicado com = this.proxComunicado;
            this.proxComunicado = null;
            return com;
        }
        catch (Exception erro)
        {
             throw new Exception ("Erro de recepcao (conexao encerrada ou mensagem invalida): " + erro.getMessage());
        }
    }

    public void goodbye() throws Exception //omg goodbye by Sewerslvt
    {
        try
        {
            this.transmissor.close();
            this.receptor.close();
            this.conexao.close();
        }
        catch (Exception erro)
        {
            throw new Exception ("Erro na desconexao: " + erro.getMessage());
        }
    }
}
