package academia;

import academia.api.AlunoRotas;
import academia.api.AulaRotas;
import academia.api.CheckinRotas;
import academia.api.FichaRotas;
import academia.api.FuncionarioRotas;
import academia.api.MatriculaRotas;
import academia.api.PagamentoRotas;
import academia.api.PlanoRotas;
import academia.infra.Banco;
import academia.infra.Config;
import academia.infra.Servidor;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Ponto de partida do sistema de gestão de academia.
 * Conecta no PostgreSQL, registra as rotas da API e sobe o servidor
 * (que também entrega as páginas da pasta web).
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) throws IOException {
        int porta = Config.inteiro("servidor.porta", 8080);
        Path pastaWeb = Path.of(Config.texto("servidor.web", "web"));

        if (!Files.isDirectory(pastaWeb)) {
            System.err.println("Pasta das páginas não encontrada: " + pastaWeb.toAbsolutePath());
            System.err.println("Execute o programa a partir da pasta raiz do projeto (a que contém src, web e sql).");
            System.exit(1);
        }

        String problema = Banco.testarConexao();
        if (problema != null) {
            System.err.println("Não foi possível conectar ao banco de dados: " + Banco.urlConfigurada());
            System.err.println("Motivo: " + problema);
            System.err.println("Confira se o PostgreSQL está ligado, se o banco 'academia' existe com o DDL executado");
            System.err.println("e se o usuário e a senha em config.properties estão corretos.");
            System.exit(1);
        }
        System.out.println("Banco de dados conectado: " + Banco.urlConfigurada());

        Servidor servidor = new Servidor(porta, pastaWeb);
        AlunoRotas.registrar(servidor);
        FuncionarioRotas.registrar(servidor);
        PlanoRotas.registrar(servidor);
        MatriculaRotas.registrar(servidor);
        CheckinRotas.registrar(servidor);
        PagamentoRotas.registrar(servidor);
        AulaRotas.registrar(servidor);
        FichaRotas.registrar(servidor);

        servidor.iniciar();
        System.out.println("Sistema no ar: http://localhost:" + porta);
    }
}
