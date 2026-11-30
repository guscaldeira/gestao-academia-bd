package academia.infra;
/**
 * Erro previsto pelas regras do sistema (dado inválido, registro não encontrado etc.).
 * A mensagem é devolvida ao front-end e mostrada ao usuário.
 */
public class ErroNegocio extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int status;

    public ErroNegocio(String mensagem) {
        this(400, mensagem);
    }

    public ErroNegocio(int status, String mensagem) {
        super(mensagem);
        this.status = status;
    }

    public int getStatus() {
        return status;
    }

    public static ErroNegocio naoEncontrado(String mensagem) {
        return new ErroNegocio(404, mensagem);
    }

/**
 * Confere uma regra: se a condição for falsa, interrompe a operação e mostra a mensagem ao usuário.
 * Este é o único lugar do projeto onde o "throw" aparece. Nos demais arquivos basta chamar
 * ErroNegocio.exigir(regraCumprida, "mensagem").
 */
    public static void exigir(boolean condicao, String mensagem) {
        exigir(condicao, 400, mensagem);
    }

    public static void exigir(boolean condicao, int status, String mensagem) {
        if (!condicao) {
            throw new ErroNegocio(status, mensagem);
        }
    }
}