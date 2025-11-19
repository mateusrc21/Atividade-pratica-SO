import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class TesteThreadSafe {

    public static void main(String[] args) throws InterruptedException {
        System.out.println("--- Teste com ArrayList comum ---");
        List<Integer> listaNaoSegura = new ArrayList<>();
        testarLista(listaNaoSegura);

        System.out.println("\n Teste com Collections.synchronizedList ---");
        List<Integer> listaSegura = Collections.synchronizedList(new ArrayList<>());
        testarLista(listaSegura);
    }

    public static void testarLista(List<Integer> lista) throws InterruptedException {
        final int NUMERO_DE_THREADS = 100;
        final int OPERACOES_POR_THREAD = 1000;

        // É criada uma lista para guardar nossas threads
        List<Thread> threads = new ArrayList<>();

        // Cria e inicia todas as threads
        for (int i = 0; i < NUMERO_DE_THREADS; i++) {
            Runnable tarefa = () -> {
                for (int j = 0; j < OPERACOES_POR_THREAD; j++) {
                    lista.add(1);
                }
            };

            Thread t = new Thread(tarefa);
            threads.add(t); 
            t.start();      
        }

        for (Thread t : threads) {
            t.join(); // A thread 'main' vai bloquear aqui até a thread 't' morrer.
        }

        int tamanhoEsperado = NUMERO_DE_THREADS * OPERACOES_POR_THREAD;
        System.out.println("Tamanho esperado da lista: " + tamanhoEsperado);
        System.out.println("Tamanho final da lista:   " + lista.size());
        if (lista.size() != tamanhoEsperado) {
            System.out.println(">>>>> FALHOU! Ocorreu uma race condition!");
        } else {
            System.out.println(">>>>> SUCESSO! A lista se comportou como esperado.");
        }
    }
}
