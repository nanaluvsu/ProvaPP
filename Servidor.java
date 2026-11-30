import java.util.Scanner;

public class Servidor
{
    public static void main(String[] args) throws Exception
    {
        if (args.length != 1) {
            System.out.println("Uso: java Servidor porta");
            return;
        }

        String porta = args[0];

        AceitadoraDeConexao a = new AceitadoraDeConexao(porta);
        a.start();

        System.out.println("Servidor ativo na porta " + porta);
        System.out.println("Digite DESATIVAR para encerrar o servidor.");

        boolean desativado = false;

        try (Scanner teclado = new Scanner(System.in)) {
            while (teclado.hasNextLine()) {
                if (teclado.nextLine().trim().equalsIgnoreCase("DESATIVAR")) {
                    System.out.println("Desativando servidor...");
                    desativado = true;
                    a.desativar();
                    a.join();
                    break;
                }
            }
        }

        if (desativado)
            System.out.println("Servidor encerrado.");
    }
}
