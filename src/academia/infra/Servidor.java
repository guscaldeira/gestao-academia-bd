package academia.infra;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;

/**
 * Servidor HTTP (o que já vem no JDK, sem frameworks).
 *
 * - Endereços que começam com /api são rotas da aplicação (respondem em JSON).
 * - Os demais endereços entregam os arquivos da pasta web (HTML, CSS e JS).
 */

public final class Servidor {
    
    /** Código que trata uma rota. O que ele devolver é enviado ao front-end como JSON. */
    @FunctionalInterface
    public interface Tratador {
        Object tratar(Requisicao requisicao) throws Exception;
    }

    private record Rota(String metodo, String[] partes, Tratador tratador) {
    }

    private final List<Rota> rotas = new ArrayList<>();
    private final Path pastaWeb;
    private final int porta;

    public Servidor(int porta, Path pastaWeb) {
        this.porta = porta;
        this.pastaWeb = pastaWeb.toAbsolutePath().normalize();
    }

    // ------------------------------------------------------------ cadastro de rotas

    public void get(String padrao, Tratador tratador) {
        rotas.add(new Rota("GET", dividir(padrao), tratador));
    }

    public void post(String padrao, Tratador tratador) {
        rotas.add(new Rota("POST", dividir(padrao), tratador));
    }

    public void put(String padrao, Tratador tratador) {
        rotas.add(new Rota("PUT", dividir(padrao), tratador));
    }

    public void delete(String padrao, Tratador tratador) {
        rotas.add(new Rota("DELETE", dividir(padrao), tratador));
    }

    private static String[] dividir(String caminho) {
        return caminho.replaceAll("^/+|/+$", "").split("/");
    }

    // --------------------------------------------------------------------- execução

    public void iniciar() throws IOException {
        HttpServer servidor = HttpServer.create(new InetSocketAddress(porta), 0);
        servidor.createContext("/", this::atender);
        servidor.setExecutor(Executors.newFixedThreadPool(8));
        servidor.start();
    }

    private void atender(HttpExchange troca) throws IOException {
        String caminho = troca.getRequestURI().getPath();
        if (caminho.equals("/api") || caminho.startsWith("/api/")) {
            atenderApi(troca, caminho.substring(4));
        } else {
            entregarArquivo(troca, caminho);
        }
    }

    // ------------------------------------------------------------------------ API

    private void atenderApi(HttpExchange troca, String caminho) throws IOException {
        String metodo = troca.getRequestMethod();
        String[] partes = dividir(caminho);

        Rota escolhida = null;
        Map<String, String> parametros = null;
        boolean caminhoExiste = false;

        for (Rota rota : rotas) {
            Map<String, String> encontrados = casar(rota.partes(), partes);
            if (encontrados != null) {
                caminhoExiste = true;
                if (escolhida == null && rota.metodo().equals(metodo)) {
                    escolhida = rota;
                    parametros = encontrados;
                }
            }
        }

        if (escolhida == null) {
            String mensagem = caminhoExiste ? "Método não permitido." : "Endereço não encontrado.";
            enviarJson(troca, caminhoExiste ? 405 : 404, erro(mensagem));
            return;
        }

        String corpo = new String(troca.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Requisicao requisicao = new Requisicao(parametros, lerConsulta(troca.getRequestURI().getRawQuery()), corpo);

        int status = 200;
        String json;

        // Único try/catch do servidor: qualquer erro das regras ou do banco vira uma mensagem para a tela.
        try {
            json = Json.escrever(escolhida.tratador().tratar(requisicao));
        } catch (ErroNegocio e) {
            status = e.getStatus();
            json = erro(e.getMessage());
        } catch (SQLException e) {
            ErroNegocio traduzido = TradutorErros.traduzir(e);
            if (traduzido != null) {
                status = traduzido.getStatus();
                json = erro(traduzido.getMessage());
            } else {
                e.printStackTrace();
                status = 500;
                json = erro("Erro no banco de dados. Veja o console do servidor.");
            }
        } catch (Exception e) {
            e.printStackTrace();
            status = 500;
            json = erro("Erro interno no servidor. Veja o console do servidor.");
        }

        enviarJson(troca, status, json);
    }

    /** Compara o padrão da rota (/alunos/{id}) com o endereço pedido. Devolve os parâmetros ou null. */
    private static Map<String, String> casar(String[] padrao, String[] pedido) {
        if (padrao.length != pedido.length) {
            return null;
        }

        Map<String, String> parametros = new LinkedHashMap<>();
        for (int i = 0; i < padrao.length; i++) {
            boolean ehParametro = padrao[i].startsWith("{") && padrao[i].endsWith("}");
            if (ehParametro) {
                parametros.put(padrao[i].substring(1, padrao[i].length() - 1), pedido[i]);
            } else if (!padrao[i].equals(pedido[i])) {
                return null;
            }
        }
        return parametros;
    }

    private static Map<String, String> lerConsulta(String consulta) {
        Map<String, String> filtros = new LinkedHashMap<>();
        if (consulta == null || consulta.isEmpty()) {
            return filtros;
        }
        for (String par : consulta.split("&")) {
            int igual = par.indexOf('=');
            String nome = igual < 0 ? par : par.substring(0, igual);
            String valor = igual < 0 ? "" : par.substring(igual + 1);
            filtros.put(URLDecoder.decode(nome, StandardCharsets.UTF_8), URLDecoder.decode(valor, StandardCharsets.UTF_8));
        }
        return filtros;
    }

    private static String erro(String mensagem) {
        return Json.escrever(Map.of("erro", mensagem));
    }

    private void enviarJson(HttpExchange troca, int status, String json) throws IOException {
        troca.getResponseHeaders().set("Cache-Control", "no-store");
        enviar(troca, status, "application/json; charset=utf-8", json.getBytes(StandardCharsets.UTF_8));
    }

    // ------------------------------------------------------------ arquivos estáticos

    private void entregarArquivo(HttpExchange troca, String caminho) throws IOException {
        if (!troca.getRequestMethod().equals("GET")) {
            enviarTexto(troca, 405, "Método não permitido.");
            return;
        }

        String relativo = caminho.equals("/") ? "index.html" : caminho.replaceFirst("^/+", "");
        Path arquivo = pastaWeb.resolve(URLDecoder.decode(relativo, StandardCharsets.UTF_8)).normalize();

        // Os navegadores pedem o ícone da aba sozinhos; sem ícone, respondemos "sem conteúdo"
        if (caminho.equals("/favicon.ico") && !Files.isRegularFile(arquivo)) {
            enviar(troca, 204, "image/x-icon", new byte[0]);
            return;
        }

        // Segurança: só entrega arquivos de dentro da pasta web
        if (!arquivo.startsWith(pastaWeb) || !Files.isRegularFile(arquivo)) {
            enviarTexto(troca, 404, "Arquivo não encontrado.");
            return;
        }

        troca.getResponseHeaders().set("Cache-Control", "no-cache");
        enviar(troca, 200, tipoDoArquivo(arquivo.getFileName().toString()), Files.readAllBytes(arquivo));
    }

    private void enviarTexto(HttpExchange troca, int status, String texto) throws IOException {
        enviar(troca, status, "text/plain; charset=utf-8", texto.getBytes(StandardCharsets.UTF_8));
    }

    /** Todas as respostas passam por aqui: cabeçalhos, conteúdo e encerramento da conexão. */
    private void enviar(HttpExchange troca, int status, String tipo, byte[] conteudo) throws IOException {
        troca.getResponseHeaders().set("Content-Type", tipo);
        troca.sendResponseHeaders(status, conteudo.length == 0 ? -1 : conteudo.length);
        troca.getResponseBody().write(conteudo);
        troca.close();
    }

    private static String tipoDoArquivo(String nome) {
        String minusculo = nome.toLowerCase();
        if (minusculo.endsWith(".html")) return "text/html; charset=utf-8";
        if (minusculo.endsWith(".css")) return "text/css; charset=utf-8";
        if (minusculo.endsWith(".js")) return "text/javascript; charset=utf-8";
        if (minusculo.endsWith(".json")) return "application/json; charset=utf-8";
        if (minusculo.endsWith(".svg")) return "image/svg+xml";
        if (minusculo.endsWith(".png")) return "image/png";
        if (minusculo.endsWith(".jpg") || minusculo.endsWith(".jpeg")) return "image/jpeg";
        if (minusculo.endsWith(".ico")) return "image/x-icon";
        return "application/octet-stream";
    }
}
