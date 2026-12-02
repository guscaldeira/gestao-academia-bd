package academia.infra;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Validações simples de campos de cadastro. Se o campo estiver errado, o usuário recebe a mensagem. */
public final class Validacao {

    private static final Pattern PADRAO_DATA = Pattern.compile("(\\d{4})-(\\d{2})-(\\d{2})");

    private Validacao() {
    }

    /** Data no formato AAAA-MM-DD. Confere também se o dia existe no calendário (ex.: 30/02 é inválido). */
    public static LocalDate data(String texto, String mensagem) {
        Matcher partes = PADRAO_DATA.matcher(texto);
        ErroNegocio.exigir(partes.matches(), mensagem);

        int ano = Integer.parseInt(partes.group(1));
        int mes = Integer.parseInt(partes.group(2));
        int dia = Integer.parseInt(partes.group(3));

        ErroNegocio.exigir(mes >= 1 && mes <= 12, mensagem);
        ErroNegocio.exigir(dia >= 1 && dia <= YearMonth.of(ano, mes).lengthOfMonth(), mensagem);
        return LocalDate.of(ano, mes, dia);
    }

    /** Aceita o formato 000.000.000-00 (não confere os dígitos verificadores). */
    public static String cpf(String cpf) {
        ErroNegocio.exigir(cpf.matches("\\d{3}\\.\\d{3}\\.\\d{3}-\\d{2}"),
                "CPF inválido. Use o formato 000.000.000-00.");
        return cpf;
    }

    /** O texto pode ser null (campo opcional); se existir, não pode passar do limite. */
    public static String tamanho(String texto, int maximo, String rotulo) {
        ErroNegocio.exigir(texto == null || texto.length() <= maximo,
                "O campo " + rotulo + " aceita no máximo " + maximo + " caracteres.");
        return texto;
    }

    /** O e-mail pode ser null (campo opcional); se existir, precisa ter o formato nome@dominio.com. */
    public static String email(String email) {
        ErroNegocio.exigir(email == null || email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"),
                "E-mail inválido.");
        return email;
    }
}
