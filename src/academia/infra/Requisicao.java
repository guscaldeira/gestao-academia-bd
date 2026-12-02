package academia.infra;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Map;

/** Dados de uma chamada à API: parâmetros do endereço, filtros (?a=b) e corpo JSON. */
public final class Requisicao {

    private final Map<String, String> caminho;
    private final Map<String, String> consulta;
    private final String textoCorpo;

    public Requisicao(Map<String, String> caminho, Map<String, String> consulta, String textoCorpo) {
        this.caminho = caminho;
        this.consulta = consulta;
        this.textoCorpo = textoCorpo;
    }

    /** Número que vem no endereço, ex.: /alunos/{id}. */
    public int id() {
        String texto = caminho.get("id");
        ErroNegocio.exigir(texto != null && texto.matches("\\d{1,9}"), "Identificador inválido.");
        return Integer.parseInt(texto);
    }

    /** Filtro do endereço (?nome=valor). Devolve null se não veio ou está vazio. */
    public String filtro(String nome) {
        String valor = consulta.get(nome);
        return (valor == null || valor.isBlank()) ? null : valor.trim();
    }

    public Integer filtroInteiro(String nome) {
        String valor = filtro(nome);
        if (valor == null) {
            return null;
        }
        ErroNegocio.exigir(valor.matches("-?\\d{1,9}"), "O filtro '" + nome + "' deve ser um número.");
        return Integer.valueOf(valor);
    }

    /** Filtro de data (AAAA-MM-DD). Devolve null se não veio. */
    public LocalDate filtroData(String nome) {
        String valor = filtro(nome);
        if (valor == null) {
            return null;
        }
        return Validacao.data(valor, "Data inválida no filtro '" + nome + "'.");
    }

    /** Filtro "status": ativos (padrão), inativos ou todos. */
    public String status() {
        String valor = filtro("status");
        if (valor == null) {
            return "ativos";
        }
        ErroNegocio.exigir(valor.equals("ativos") || valor.equals("inativos") || valor.equals("todos"),
                "O filtro 'status' deve ser ativos, inativos ou todos.");
        return valor;
    }

    /** Filtros mes e ano juntos (ex.: ?mes=11&ano=2026). */
    public YearMonth mesAno() {
        Integer mes = filtroInteiro("mes");
        Integer ano = filtroInteiro("ano");
        ErroNegocio.exigir(mes != null && ano != null, "Informe o mês e o ano.");
        ErroNegocio.exigir(mes >= 1 && mes <= 12 && ano >= 1000 && ano <= 9999, "Mês ou ano inválido.");
        return YearMonth.of(ano, mes);
    }

    /** Corpo JSON da requisição. */
    @SuppressWarnings("unchecked")
    public Corpo corpo() {
        if (textoCorpo == null || textoCorpo.isBlank()) {
            return new Corpo(Map.of());
        }
        Object lido = Json.ler(textoCorpo);
        ErroNegocio.exigir(lido instanceof Map, "O corpo da requisição deve ser um objeto JSON.");
        return new Corpo((Map<String, Object>) lido);
    }
}
