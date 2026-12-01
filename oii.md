for (int i = 0; i < segmentos.size(); i++) {
    final int indice = i;

    Thread thread = new Thread(() -> {
        try {
            solicitarOrdenacao(indice);
        } catch (Exception e) {
            e.printStackTrace();
        }
    });

    threads.add(thread);
    thread.start();
}

// Aguarda todos os servidores terminarem
for (Thread thread : threads) {
    thread.join();
}