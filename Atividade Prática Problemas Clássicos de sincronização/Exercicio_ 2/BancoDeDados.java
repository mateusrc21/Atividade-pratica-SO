import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantReadWriteLock;

class BancoDeDados {

    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock(true); 
    private final Semaphore limite = new Semaphore(10, true); 
    // Uso de AtomicInteger para performance e simplicidade
    private final AtomicInteger leitoresAtivos = new AtomicInteger(0);

    // Métodos CRUD
    public void create(String escritor) {
        escrever(escritor, "CREATE");
    }

    public void update(String escritor) {
        escrever(escritor, "UPDATE");
    }

    public void delete(String escritor) {
        escrever(escritor, "DELETE");
    }

    private void escrever(String nomeEscritor, String tipoOperacao) {
        // Tenta adquirir o lock de escrita
        lock.writeLock().lock();
        try {
            System.out.println("🔴 " + nomeEscritor + " INICIOU operação de " + tipoOperacao + " (Banco TRAVADO para leitores).");
            Thread.sleep(2000); // Simula operação pesada de escrita
            System.out.println("🟢 " + nomeEscritor + " FINALIZOU operação de " + tipoOperacao + ".");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            lock.writeLock().unlock();
        }
    }

    public void read(String leitor) {
        try {
            // 1. Tenta pegar uma das 10 vagas
            limite.acquire(); 
            
            // 2. Tenta entrar no banco (se houver escritor, espera aqui)
            lock.readLock().lock();
            
            try {
                int ativos = leitoresAtivos.incrementAndGet();
                System.out.println("   👀 " + leitor + " lendo... [Leitores Ativos: " + ativos + "]");
                
                Thread.sleep(1000); // Simula tempo de leitura
                
                ativos = leitoresAtivos.decrementAndGet();
                System.out.println("   🏁 " + leitor + " terminou. [Leitores Ativos: " + ativos + "]");
                
            } finally {
                // Sempre libera o lock de leitura e o semáforo no finally
                lock.readLock().unlock();
                limite.release();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}

public class Main {

    public static void main(String[] args) throws InterruptedException {
        BancoDeDados banco = new BancoDeDados();
        // Pool aumentado para garantir que todas as threads possam existir simultaneamente
        ExecutorService pool = Executors.newFixedThreadPool(30);

        System.out.println("--- Iniciando Teste de Concorrência ---");

        // Disparar 15 leitores rapidamente para testar o limite de 10
        for (int i = 1; i <= 15; i++) {
            final int id = i;
            pool.execute(() -> banco.read("Leitor " + id));
        }

        // Pequena pausa para garantir que os leitores encheram as vagas
        Thread.sleep(200);

        // Tenta disparar Escritores (devem esperar os leitores soltarem o ReadLock se a política for justa, ou competir)
        pool.execute(() -> banco.create("ADMIN 1"));
        pool.execute(() -> banco.update("ADMIN 2"));

        // Mais leitores para ver se bloqueiam durante a escrita
        for (int i = 16; i <= 20; i++) {
            final int id = i;
            pool.execute(() -> banco.read("Leitor " + id));
        }

        pool.shutdown();
    }
}