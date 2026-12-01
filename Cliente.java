/*
    Cliente:
    Solicita o tamanho do vetor ao usuário.
    Solicita a população de forma manual ou automática.
    Envia para o Distribuidor um segmento do vetor para ser ordenado, assim como na parte 1.
*/

import java.util.*;

public class Cliente extends Thread {
    // mover parte de solicitar o tamanho do vetor desejado e a parte de popular o
    // vetor manual ou automaticamente
    private String[] hosts;
    private int[] portas;
    Scanner teclado = new Scanner(System.in);

    public Cliente(String[] hosts, int[] portas) {
        this.hosts = hosts;
        this.portas = portas;
    }

    public static void main(String[] args) {
        if (args.length < 1) {
            System.out.println("Uso esperado: java Cliente host:porta [host:porta ...]");
            return;
        }
        String[] hosts = new String[args.length];
        int[] portas = new int[args.length];
    
        try {
            for (int i = 0; i < args.length; i++) {
                String[] hostPorta = args[i].split(":", 2);

                if (hostPorta.length != 2) {
                    throw new Exception("'" + args[i] + "' nao esta no formato host:porta");
                }

                hosts[i] = hostPorta[0];
                portas[i] = Integer.parseInt(hostPorta[1]);

                if (portas[i] < 1 || portas[i] > 65535)
                    throw new Exception();
            }
        } catch (Exception erro) {
            System.out.println(
                    "Indique os servidores como host:porta. Detalhe: " + erro);
            return;
        }

        Cliente cliente = new Cliente(hosts, portas);
        cliente.start();
    }

    public void run() {
        int size = 0;
        long inicioTempo = System.currentTimeMillis();
        Vector<Byte> vetor = new Vector<>();
        Vector<Vector<Byte>> vetorJoin = new Vector<>();

        while (true) {
            System.out.println("Digite o tamanho do vetor: ");
            try {
                size = teclado.nextInt();
                if (size <= 0) {
                    System.out.println("Tamanho do vetor deve ser um numero positivo.");
                    teclado.nextLine();
                    continue;
                }
                break;
            } catch (InputMismatchException ex) {
                System.out.println("Entrada invalida. Digite um numero inteiro.");
                teclado.nextLine();
            }
        }

        int opcao = 0;

        while (true) {
            try {
                System.out.println("Deseja preencher o vetor manualmente ou com valores aleatorios?");
                System.out.println("[1] Manualmente [2] Aleatorios");
                opcao = teclado.nextInt();

                if (opcao == 1 || opcao == 2)
                    break;

                System.out.println("Opcao invalida. Digite 1 ou 2.");
            } catch (InputMismatchException ex) {
                System.out.println("Entrada invalida. Digite 1 ou 2.");
                teclado.nextLine();
            }
        }
        if (opcao == 1) {
            for (int i = 0; i < size; i++) {
                try {
                    System.out.printf("Digite o valor do elemento %d: ", i);
                    byte valor = teclado.nextByte();
                    vetor.add(valor);
                } catch (InputMismatchException ex) {
                    System.out.println("Valor excede range de byte.");
                    teclado.nextLine();
                    i--;
                }
            }
        } else {
            for (int i = 0; i < size; i++) {
                byte valor = (byte) (Math.random() * 256 - 128);
                vetor.add(valor);
            }
        }
        // Aqui, vetor já é preenchido.

        // Agora, resta enviar ao servidor. (Distribuidor)

        Distribuidor distribuidor = new Distribuidor(vetor, hosts, portas);
        distribuidor.start();

        try {
            distribuidor.join();
        } catch (Exception ex) {
            Thread.currentThread().interrupt();
        }

        if (!distribuidor.foiBemSucedido()) {
            System.out.println("Cliente encerrado sem resultado.");
            teclado.close();
            return;
        }

        Vector<Byte> vetorOrdenado = distribuidor.getVetor();

        if (vetorOrdenado == null || vetorOrdenado.isEmpty()) {
            System.out.println(
                    "Nao foi possivel obter o vetor ordenado.");
            return;
        }

        System.out.println("Ordenacao concluida. Elementos: "
                + vetorOrdenado.size());
        System.out.println("Tempo distribuido: " + distribuidor.getDuracao() + " ms");

        int opcaoImpressao = 0;

        while (true) {
            try {
                System.out.println("Deseja imprimir:");
                System.out.println("[1] Todo o vetor");
                System.out.println("[2] Parte especifica do vetor");
                System.out.println("[3] Nao imprimir");
                opcaoImpressao = teclado.nextInt();

                if (opcaoImpressao >= 1 && opcaoImpressao <= 3)
                    break;

                System.out.println("Opcao invalida. Digite 1, 2 ou 3.");
            } catch (InputMismatchException ex) {
                System.out.println("Entrada invalida. Digite 1, 2 ou 3.");
                teclado.nextLine();
            }
        }

        if (opcaoImpressao == 1) {
            for (Byte valor : vetorOrdenado)
                System.out.print(valor + " ");
            System.out.println();
        } else if (opcaoImpressao == 2) {
            int inicio = 0;
            int fim = 0;

            while (true) {
                try {
                    System.out.print("Indice inicial: ");
                    inicio = teclado.nextInt();

                    System.out.print("Indice final: ");
                    fim = teclado.nextInt();

                    if (inicio >= 0 && inicio <= fim
                            && fim < vetorOrdenado.size())
                        break;

                    System.out.println("Intervalo invalido.");
                } catch (InputMismatchException ex) {
                    System.out.println("Digite indices inteiros validos.");
                    teclado.nextLine();
                }
            }

            for (int i = inicio; i <= fim; i++)
                System.out.print(vetorOrdenado.get(i) + " ");

            System.out.println();
        }
    }

}
