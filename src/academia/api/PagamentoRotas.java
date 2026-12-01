package academia.api;

import academia.dao.PagamentoDAO;
import academia.infra.Servidor;

/**
 * Rotas de pagamentos:
 *   GET  /api/pagamentos?id_aluno=1          pagamentos (de um aluno ou de todos)
 *   GET  /api/pagamentos/pendentes?mes&ano   mensalidades pendentes do mês
 *   POST /api/pagamentos                     registra um pagamento
 */
public final class PagamentoRotas {

    private PagamentoRotas() {
    }

    public static void registrar(Servidor servidor) {
        PagamentoDAO dao = new PagamentoDAO();

        servidor.get("/pagamentos", r -> dao.listar(r.filtroInteiro("id_aluno")));
        servidor.get("/pagamentos/pendentes", r -> dao.pendentes(r.mesAno()));
        servidor.post("/pagamentos", r -> dao.registrar(r.corpo()));
    }
}
