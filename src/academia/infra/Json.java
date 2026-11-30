package academia.infra;
import java.lang.reflect.RecordComponent;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Leitura e escrita de JSON feitas à mão (o projeto não usa bibliotecas externas).
 *
 * escrever(): transforma objetos Java em texto JSON. Os "records" do pacote model
 *             viram objetos JSON com os nomes em snake_case (idAluno -> id_aluno),
 *             que é o formato que o front-end espera.
 * ler():      transforma texto JSON em Map, List, String, BigDecimal, Boolean ou null.
 */
public final class Json {
    
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    private Json() {
    }

    // ================================================================ escrever

    public static String escrever(Object valor) {
        StringBuilder sb = new StringBuilder();
        escrever(sb, valor);
        return sb.toString();
    }

    private static void escrever(StringBuilder sb, Object v) {
        if (v == null) {
            sb.append("null");
        } else if (v instanceof String s) {
            texto(sb, s);
        } else if (v instanceof Boolean || v instanceof Integer || v instanceof Long) {
            sb.append(v);
        } else if (v instanceof BigDecimal b) {
            sb.append(b.toPlainString());
        } else if (v instanceof Number n) {
            sb.append(n);
        } else if (v instanceof LocalDate d) {
            texto(sb, d.toString());
        } else if (v instanceof LocalTime t) {
            texto(sb, t.format(HORA));
        } else if (v instanceof LocalDateTime dt) {
            texto(sb, dt.truncatedTo(ChronoUnit.SECONDS).toString());
        } else if (v instanceof Map<?, ?> mapa) {
            escreverMapa(sb, mapa);
        } else if (v instanceof Collection<?> colecao) {
            escreverLista(sb, colecao);
        } else if (v.getClass().isRecord()) {
            escreverRecord(sb, v);
        } else {
            texto(sb, v.toString());
        }
    }

    private static void escreverMapa(StringBuilder sb, Map<?, ?> mapa) {
        sb.append('{');
        boolean primeiro = true;
        for (Map.Entry<?, ?> entrada : mapa.entrySet()) {
            if (!primeiro) {
                sb.append(',');
            }
            primeiro = false;
            texto(sb, String.valueOf(entrada.getKey()));
            sb.append(':');
            escrever(sb, entrada.getValue());
        }
        sb.append('}');
    }

    private static void escreverLista(StringBuilder sb, Collection<?> itens) {
        sb.append('[');
        boolean primeiro = true;
        for (Object item : itens) {
            if (!primeiro) {
                sb.append(',');
            }
            primeiro = false;
            escrever(sb, item);
        }
        sb.append(']');
    }

    /** Cada campo do record vira um campo do JSON, com o nome em snake_case. */
    private static void escreverRecord(StringBuilder sb, Object registro) {
        sb.append('{');
        boolean primeiro = true;
        for (RecordComponent campo : registro.getClass().getRecordComponents()) {
            if (!primeiro) {
                sb.append(',');
            }
            primeiro = false;
            texto(sb, paraSnakeCase(campo.getName()));
            sb.append(':');
            escrever(sb, valorDoCampo(campo, registro));
        }
        sb.append('}');
    }

    /**
     * Lê o valor de um campo do record. É o único try/catch deste arquivo: o Java obriga a
     * tratar o erro de "reflexão" (a técnica usada para descobrir os campos de um record).
     */
    private static Object valorDoCampo(RecordComponent campo, Object registro) {
        try {
            return campo.getAccessor().invoke(registro);
        } catch (ReflectiveOperationException e) {
            ErroNegocio.exigir(false, 500, "Não foi possível converter para JSON o campo " + campo.getName() + ".");
            return null;
        }
    }

    private static String paraSnakeCase(String nome) {
        StringBuilder sb = new StringBuilder();
        for (char c : nome.toCharArray()) {
            if (Character.isUpperCase(c)) {
                sb.append('_').append(Character.toLowerCase(c));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private static void texto(StringBuilder sb, String s) {
        sb.append('"');
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        sb.append('"');
    }

    // ===================================================================== ler

    public static Object ler(String json) {
        Leitor leitor = new Leitor(json);
        Object resultado = leitor.valor();
        leitor.pularEspacos();
        leitor.conferir(leitor.fim(), "texto extra depois do JSON");
        return resultado;
    }

    /** Leitor recursivo simples (suficiente para o que o front-end envia). */
    private static final class Leitor {
        private final String texto;
        private int posicao = 0;

        Leitor(String texto) {
            this.texto = texto;
        }

        boolean fim() {
            return posicao >= texto.length();
        }

        char atual() {
            return texto.charAt(posicao);
        }

        /** Se a condição for falsa, o JSON está errado: o usuário recebe a posição do problema. */
        void conferir(boolean condicao, String motivo) {
            ErroNegocio.exigir(condicao, "JSON inválido (" + motivo + ", posição " + posicao + ").");
        }

        void pularEspacos() {
            while (!fim() && Character.isWhitespace(atual())) {
                posicao++;
            }
        }

        Object valor() {
            pularEspacos();
            conferir(!fim(), "fim inesperado");

            char c = atual();
            if (c == '{') {
                return objeto();
            }
            if (c == '[') {
                return lista();
            }
            if (c == '"') {
                return string();
            }
            if (texto.startsWith("true", posicao)) {
                posicao += 4;
                return Boolean.TRUE;
            }
            if (texto.startsWith("false", posicao)) {
                posicao += 5;
                return Boolean.FALSE;
            }
            if (texto.startsWith("null", posicao)) {
                posicao += 4;
                return null;
            }
            return numero();
        }

        Map<String, Object> objeto() {
            Map<String, Object> mapa = new LinkedHashMap<>();
            posicao++; // {
            pularEspacos();
            if (!fim() && atual() == '}') {
                posicao++;
                return mapa;
            }

            boolean terminou = false;
            while (!terminou) {
                pularEspacos();
                conferir(!fim() && atual() == '"', "esperava um nome entre aspas");
                String chave = string();
                pularEspacos();
                conferir(!fim() && atual() == ':', "esperava ':'");
                posicao++;
                mapa.put(chave, valor());
                pularEspacos();
                conferir(!fim(), "objeto não terminou");
                char c = texto.charAt(posicao++);
                conferir(c == '}' || c == ',', "esperava ',' ou '}'");
                terminou = (c == '}');
            }
            return mapa;
        }

        List<Object> lista() {
            List<Object> itens = new ArrayList<>();
            posicao++; // [
            pularEspacos();
            if (!fim() && atual() == ']') {
                posicao++;
                return itens;
            }

            boolean terminou = false;
            while (!terminou) {
                itens.add(valor());
                pularEspacos();
                conferir(!fim(), "lista não terminou");
                char c = texto.charAt(posicao++);
                conferir(c == ']' || c == ',', "esperava ',' ou ']'");
                terminou = (c == ']');
            }
            return itens;
        }

        String string() {
            StringBuilder sb = new StringBuilder();
            posicao++; // aspas de abertura
            boolean fechou = false;
            while (!fim() && !fechou) {
                char c = texto.charAt(posicao++);
                if (c == '"') {
                    fechou = true;
                } else if (c != '\\') {
                    sb.append(c);
                } else {
                    sb.append(caractereEscapado());
                }
            }
            conferir(fechou, "texto sem aspas de fechamento");
            return sb.toString();
        }

        /** Trata o que vem depois de uma barra invertida: \n, \t, \" e também \u00e9 (acentos). */
        char caractereEscapado() {
            conferir(!fim(), "texto terminou depois de uma barra");
            char e = texto.charAt(posicao++);
            return switch (e) {
                case 'n' -> '\n';
                case 'r' -> '\r';
                case 't' -> '\t';
                case 'b' -> '\b';
                case 'f' -> '\f';
                case 'u' -> {
                    conferir(posicao + 4 <= texto.length(), "sequência \\u incompleta");
                    String hexadecimal = texto.substring(posicao, posicao + 4);
                    conferir(hexadecimal.matches("[0-9a-fA-F]{4}"), "sequência \\u inválida");
                    posicao += 4;
                    yield (char) Integer.parseInt(hexadecimal, 16);
                }
                default -> e;
            };
        }

        BigDecimal numero() {
            int inicio = posicao;
            while (!fim() && "+-0123456789.eE".indexOf(atual()) >= 0) {
                posicao++;
            }
            conferir(inicio != posicao, "valor inesperado");

            String numero = texto.substring(inicio, posicao);
            conferir(numero.matches("-?\\d+(\\.\\d+)?([eE][+-]?\\d{1,3})?"), "número inválido");
            return new BigDecimal(numero);
        }
    }
}
