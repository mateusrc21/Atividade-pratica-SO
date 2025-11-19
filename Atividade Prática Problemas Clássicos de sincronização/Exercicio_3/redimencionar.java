import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Scanner;
import javax.imageio.ImageIO;

public class RedimensionadorImagens {

    public static void main(String[] args) throws InterruptedException {
        Scanner scanner = new Scanner(System.in);

        System.out.println("--- Redimensionador de Imagens Multi-Thread ---");
        System.out.print("Digite o caminho da pasta com as imagens: ");
        String caminhoPasta = scanner.nextLine();

        File pasta = new File(caminhoPasta);

        // 1. Validação básica da pasta
        if (!pasta.exists() || !pasta.isDirectory()) {
            System.out.println("Erro: Pasta não encontrada ou inválida.");
            return;
        }

        // 2. Carregar arquivos de imagem para uma lista Segura (Thread-Safe)
        List<File> listaImagens = Collections.synchronizedList(new ArrayList<>());
        
        File[] arquivos = pasta.listFiles((dir, nome) -> 
            nome.toLowerCase().endsWith(".jpg") || 
            nome.toLowerCase().endsWith(".png") || 
            nome.toLowerCase().endsWith(".jpeg"));

        if (arquivos != null) {
            Collections.addAll(listaImagens, arquivos);
        }

        int totalImagens = listaImagens.size();
        System.out.println("Encontradas " + totalImagens + " imagens para processar.");

        // Cria a pasta de saída para não sobrescrever os originais
        File pastaSaida = new File(pasta, "redimensionadas");
        if (!pastaSaida.exists()) {
            pastaSaida.mkdir();
        }

        // 3. Configuração das Threads
        int NUMERO_DE_THREADS = 4; // Requisito: Apenas 4 threads
        List<Thread> threads = new ArrayList<>();

        long inicio = System.currentTimeMillis();

        for (int i = 0; i < NUMERO_DE_THREADS; i++) {
            Runnable tarefa = () -> {
                // Enquanto houver imagens na lista, a thread pega uma e processa
                while (true) {
                    File imagemArquivo = null;

                    // Bloco sincronizado para retirar da lista com segurança
                    synchronized (listaImagens) {
                        if (listaImagens.isEmpty()) {
                            break; // Sai do loop se acabou
                        }
                        imagemArquivo = listaImagens.remove(0);
                    }

                    // O processamento pesado (IO e Resize) fica fora do synchronized
                    // para aproveitar o paralelismo
                    if (imagemArquivo != null) {
                        redimensionarSalvar(imagemArquivo, pastaSaida);
                    }
                }
            };

            Thread t = new Thread(tarefa);
            threads.add(t);
            t.start();
        }

        // 4. Aguardar todas as threads terminarem (join)
        for (Thread t : threads) {
            t.join();
        }

        long fim = System.currentTimeMillis();
        System.out.println("------------------------------------------------");
        System.out.println("Concluído! " + totalImagens + " imagens processadas.");
        System.out.println("Tempo total: " + (fim - inicio) + "ms");
        System.out.println("Imagens salvas em: " + pastaSaida.getAbsolutePath());
    }

    // Método auxiliar para redimensionar e salvar
    private static void redimensionarSalvar(File arquivoOriginal, File pastaDestino) {
        try {
            BufferedImage imagemOriginal = ImageIO.read(arquivoOriginal);
            if (imagemOriginal == null) return;

            // Cálculo: 35% menor = 65% do tamanho original
            double escala = 0.65;
            int novaLargura = (int) (imagemOriginal.getWidth() * escala);
            int novaAltura = (int) (imagemOriginal.getHeight() * escala);

            // Cria nova imagem em branco
            BufferedImage imagemRedimensionada = new BufferedImage(novaLargura, novaAltura, imagemOriginal.getType());

            // Desenha a original redimensionada na nova
            Graphics2D g = imagemRedimensionada.createGraphics();
            g.drawImage(imagemOriginal, 0, 0, novaLargura, novaAltura, null);
            g.dispose();

            // Salva no HD
            File arquivoSaida = new File(pastaDestino, "small_" + arquivoOriginal.getName());
            // Detecta extensão simples
            String extensao = arquivoOriginal.getName().substring(arquivoOriginal.getName().lastIndexOf(".") + 1);
            ImageIO.write(imagemRedimensionada, extensao, arquivoSaida);

            System.out.println(Thread.currentThread().getName() + " processou: " + arquivoOriginal.getName());

        } catch (IOException e) {
            System.err.println("Erro ao processar " + arquivoOriginal.getName() + ": " + e.getMessage());
        }
    }
}