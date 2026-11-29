import java.util.Vector;

public class PedidoMerge extends Comunicado {
    private Vector<Byte> primeiro;
    private Vector<Byte> segundo;
    public Vector<Byte> getPrimeiro() {
        return primeiro;
    }
    public void setPrimeiro(Vector<Byte> primeiro) {
        this.primeiro = primeiro;
    }
    public Vector<Byte> getSegundo() {
        return segundo;
    }
    public void setSegundo(Vector<Byte> segundo) {
        this.segundo = segundo;
    }

    public PedidoMerge(Vector<Byte> primeiro, Vector<Byte> segundo) {
        setPrimeiro(primeiro);
        setSegundo(segundo);
    }
}
