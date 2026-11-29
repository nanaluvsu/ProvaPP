import java.util.Vector;

public class ResultadoOrdenacao extends Comunicado {
    private Vector<Byte> vetor;

    public Vector<Byte> getVetor() {
        return vetor;
    }

    public void setVetor(Vector<Byte> vetor) {
        this.vetor = vetor;
    }

    public ResultadoOrdenacao(Vector<Byte> vetor) {
        setVetor(vetor);
    }

}