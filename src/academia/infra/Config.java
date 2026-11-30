package academia.infra;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ResourceBundle;

public final class Config {

    private static final ResourceBundle PROPRIEDADES = carregar();

    private Config() {
    }

    /** Devolve o conteúdo do config.properties, ou null se o arquivo não existir. */
    private static ResourceBundle carregar() {
        boolean arquivoExiste = Files.exists(Path.of("config.properties"));
        boolean estaNoClasspath = Config.class.getClassLoader().getResource("config.properties") != null;

        if (arquivoExiste && estaNoClasspath) {
            return ResourceBundle.getBundle("config");
        }
        return null;
    }

    public static String texto(String chave, String padrao) {
        if (PROPRIEDADES == null || !PROPRIEDADES.containsKey(chave)) {
            return padrao;
        }
        return PROPRIEDADES.getString(chave).trim();
    }

    public static int inteiro(String chave, int padrao) {
        return Integer.parseInt(texto(chave, String.valueOf(padrao)));
    }
}
