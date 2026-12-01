package academia.api;

import academia.dao.MatriculaDAO;
import academia.infra.Corpo;
import academia.infra.Servidor;

/**
 * Rotas de matrículas:
 *   GET  /api/matriculas?mes=11&ano=2026   matrículas e renovações do mês
 *   GET  /api/matriculas?id_aluno=1        matrículas de um aluno
 *   GET  /api/matriculas                   todas
 *   POST /api/matriculas                   nova matrícula
 *   POST /api/matriculas/{id}/renovar      renovação
 *   POST /api/matriculas/{id}/cancelar     cancelamento
 */
public final class MatriculaRotas {

    private MatriculaRotas() {
    }

    public static void registrar(Servidor servidor) {
        MatriculaDAO dao = new MatriculaDAO();

        servidor.get("/matriculas", r -> {
            if (r.filtro("mes") != null || r.filtro("ano") != null) {
                return dao.listarPorMes(r.mesAno());
            }
            Integer idAluno = r.filtroInteiro("id_aluno");
            return idAluno != null ? dao.listarPorAluno(idAluno) : dao.listarTodas();
        });

        servidor.post("/matriculas", r -> {
            Corpo c = r.corpo();
            return dao.matricular(c.inteiro("id_aluno", "aluno"), c.inteiro("id_plano", "plano"), c.data("data_inicio", "data de início"));
        });

        servidor.post("/matriculas/{id}/renovar", r -> {
            Corpo c = r.corpo();
            return dao.renovar(r.id(), c.inteiro("id_plano", "plano"), c.data("data_inicio", "data de início"));
        });

        servidor.post("/matriculas/{id}/cancelar", r -> dao.cancelar(r.id()));
    }
}
