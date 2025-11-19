import java.util.concurrent.Semaphore;
import java.util.concurrent.locks.ReentrantLock;
import java.util.Random;

// Classe da Barbearia (O Barbeiro)
class Barbearia implements Runnable {
    public static Semaphore clienteSemaforo = new Semaphore(0);
    public static Semaphore barbeiroSemaforo = new Semaphore(0);
    public static ReentrantLock mutex = new ReentrantLock();
    public static int esperando = 0;
    public static int cadeiras = 10; // Requisito: Máximo 10 clientes na fila
    public static boolean terminar = false;
    private static Random random = new Random();

    @Override
    public void run() {
        while (!terminar) {
            try {
                // Barbeiro tenta adquirir um cliente. Se não houver, ele dorme aqui.
                clienteSemaforo.acquire();
                
                mutex.lock();
                esperando--; // Cliente sai da sala de espera e vai para a cadeira do barbeiro
                mutex.unlock();
                
                System.out.println("✂️ Barbeiro " + Thread.currentThread().getName() + " começa a cortar o cabelo...");
                
                // Requisito: Tempo de corte entre 1s (1000ms) e 10s (10000ms)
                // Cálculo: (Max - Min + 1) + Min -> (10000 - 1000 + 1) + 1000 = 9001 + 1000
                int tempoCorte = random.nextInt(9001) + 1000; 
                Thread.sleep(tempoCorte);
                
                System.out.println("✅ Barbeiro " + Thread.currentThread().getName() + " terminou em " + (tempoCorte/1000.0) + "s.");
                
                barbeiroSemaforo.release(); // Avisa ao cliente que o corte acabou
                
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
    }
}

// Classe do Cliente
class Cliente implements Runnable {
    @Override
    public void run() {
        try {
            Barbearia.mutex.lock(); // Garante acesso exclusivo à contagem de cadeiras
            
            System.out.println("Cliente " + Thread.currentThread().getName() + " chegou.");

            if (Barbearia.esperando < Barbearia.cadeiras) {
                // Há vagas na fila
                Barbearia.esperando++;
                System.out.println("Cliente " + Thread.currentThread().getName() + " sentou na espera. (Fila: " + Barbearia.esperando + ")");
                
                Barbearia.clienteSemaforo.release(); // Acorda o barbeiro (se ele estiver dormindo)
                Barbearia.mutex.unlock(); // Libera o mutex para outros clientes entrarem ou barbeiro pegar cliente
                
                Barbearia.barbeiroSemaforo.acquire(); // Espera o barbeiro terminar o corte (Rendezvous)
                System.out.println("Cliente " + Thread.currentThread().getName() + " pagou e foi embora satisfeito.");
                
            } else {
                // Requisito: Se a fila estiver cheia, exibe mensagem informativa
                System.out.println("⚠️  FILA CHEIA! Cliente " + Thread.currentThread().getName() + " foi embora sem cortar.");
                Barbearia.mutex.unlock(); // Importante liberar o mutex antes de sair
            }
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }
}

public class Main {
    public static void main(String[] args) throws InterruptedException {
        Random random = new Random();

        // Inicia a thread do Barbeiro (neste exemplo, mantivemos 2 barbeiros como no seu original)
        Barbearia barbearia = new Barbearia();
        new Thread(barbearia, "João").start();
        new Thread(barbearia, "Carlos").start();

        System.out.println("--- Barbearia Aberta ---");

        // Loop para gerar clientes
        for (int i = 0; i < 30; i++) {
            Cliente cliente = new Cliente();
            new Thread(cliente, "" + (i + 1)).start();
            
            // Requisito: Novo cliente chega entre 3s (3000ms) e 7s (7000ms)
            // Cálculo: (7000 - 3000 + 1) + 3000 = 4001 + 3000
            int tempoChegada = random.nextInt(4001) + 3000;
            Thread.sleep(tempoChegada);
        }
        
        // Mantém o programa rodando um pouco mais para terminar os cortes pendentes
        Thread.sleep(20000);
        System.out.println("Expediente encerrado.");
        System.exit(0);
    }
}