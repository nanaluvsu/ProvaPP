import java.util.Vector;
public class ResultadoMerge extends Comunicado {
    private Vector<Byte> vetor;

    public Vector<Byte> getVetor() {
        return vetor;
    }

    public void setVetor(Vector<Byte> vetor) {
        this.vetor = vetor;
    }

    public ResultadoMerge(Vector<Byte> vetor) {
        setVetor(vetor);
    }
}
