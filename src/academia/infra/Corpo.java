package academia.infra;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Corpo (JSON) de uma requisição, com métodos que já validam e convertem os campos.
 * Quando um campo obrigatório falta ou é inválido, o usuário recebe uma mensagem clara.
 */
public final class Corpo {
    

    private static final Pattern PADRAO_DATA = Pattern.compile("(\\d{4})-(\\d{2})-(\\d{2})");
    private static final String PADRAO_HORA = "([01]\\d|2[0-3]):[0-5]\\d(:[0-5]\\d)?";
    private static final String PADRAO_NUMERO = "[+-]?\\d+(\\.\\d+)?([eE][+-]?\\d{1,3})?";
    private static final BigDecimal MAIOR_INTEIRO = BigDecimal.valueOf(Integer.MAX_VALUE);

    private final Map<String, Object> dados;

    public Corpo(Map<String, Object> dados) {
        this.dados = dados;
    }

    // ------------------------------------------------------------------ texto

    public String texto(String campo, String rotulo) {
        String valor = textoOpcional(campo);
        ErroNegocio.exigir(valor != null, "Preencha o campo: " + rotulo + ".");
        return valor;
    }

    /** Texto sem espaços nas pontas; devolve null se não veio ou está em branco. */
    public String textoOpcional(String campo) {
        Object valor = dados.get(campo);
        if (valor == null) {
            return null;
        }
        String texto = valor.toString().trim();
        return texto.isEmpty() ? null : texto;
    }

    // ----------------------------------------------------------------- números

    public int inteiro(String campo, String rotulo) {
        BigDecimal numero = decimal(campo, rotulo);
        boolean ehInteiro = numero.stripTrailingZeros().scale() <= 0;
        ErroNegocio.exigir(ehInteiro && numero.abs().compareTo(MAIOR_INTEIRO) <= 0,
                "O campo " + rotulo + " deve ser um número inteiro.");
        return numero.intValue();
    }

    public BigDecimal decimal(String campo, String rotulo) {
        BigDecimal valor = decimalOpcional(campo, rotulo);
        ErroNegocio.exigir(valor != null, "Preencha o campo: " + rotulo + ".");
        return valor;
    }

    public BigDecimal decimalOpcional(String campo, String rotulo) {
        Object valor = dados.get(campo);
        if (valor == null || valor.toString().isBlank()) {
            return null;
        }
        String texto = valor.toString().trim();
        ErroNegocio.exigir(texto.matches(PADRAO_NUMERO), "O campo " + rotulo + " deve ser um número.");
        return new BigDecimal(texto);
    }

    // ------------------------------------------------------------------ datas

    public LocalDate data(String campo, String rotulo) {
        LocalDate valor = dataOpcional(campo, rotulo);
        ErroNegocio.exigir(valor != null, "Preencha o campo: " + rotulo + ".");
        return valor;
    }

    /** Data no formato AAAA-MM-DD. Confere também se o dia existe no calendário (ex.: 30/02 é inválido). */
    public LocalDate dataOpcional(String campo, String rotulo) {
        String texto = textoOpcional(campo);
        if (texto == null) {
            return null;
        }

        String mensagem = "Data inválida no campo: " + rotulo + ".";
        Matcher partes = PADRAO_DATA.matcher(texto);
        ErroNegocio.exigir(partes.matches(), mensagem);

        int ano = Integer.parseInt(partes.group(1));
        int mes = Integer.parseInt(partes.group(2));
        int dia = Integer.parseInt(partes.group(3));

        ErroNegocio.exigir(mes >= 1 && mes <= 12, mensagem);
        ErroNegocio.exigir(dia >= 1 && dia <= YearMonth.of(ano, mes).lengthOfMonth(), mensagem);
        return LocalDate.of(ano, mes, dia);
    }

    /** Horário no formato HH:mm. */
    public LocalTime hora(String campo, String rotulo) {
        String texto = texto(campo, rotulo);
        ErroNegocio.exigir(texto.matches(PADRAO_HORA), "Horário inválido no campo: " + rotulo + ".");
        return LocalTime.parse(texto);
    }

    // ---------------------------------------------------------------- outros

    public boolean booleano(String campo, String rotulo) {
        Object valor = dados.get(campo);
        ErroNegocio.exigir(valor instanceof Boolean, "Informe true ou false no campo: " + rotulo + ".");
        return (Boolean) valor;
    }

    /** Lista de objetos (ex.: os itens de uma ficha). */
    public List<Corpo> lista(String campo, String rotulo) {
        Object valor = dados.get(campo);
        ErroNegocio.exigir(valor instanceof List, "Informe a lista: " + rotulo + ".");

        List<Corpo> resultado = new ArrayList<>();
        for (Object item : (List<?>) valor) {
            ErroNegocio.exigir(item instanceof Map, "A lista " + rotulo + " tem um item inválido.");
            @SuppressWarnings("unchecked")
            Map<String, Object> mapa = (Map<String, Object>) item;
            resultado.add(new Corpo(mapa));
        }
        return resultado;
    }
}
