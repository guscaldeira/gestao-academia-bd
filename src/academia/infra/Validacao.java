package academia.infra;
/** Validações simples de campos de cadastro. Se o campo estiver errado, o usuário recebe a mensagem. */
public final class Validacao {
    
    private Validacao() {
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
