package academia.api;

import academia.dao.CheckinDAO;
import academia.infra.Corpo;
import academia.infra.Servidor;

/** Rotas de check-ins: GET /api/checkins?data=AAAA-MM-DD&id_aluno=1 e POST /api/checkins. */
public final class CheckinRotas {

    private CheckinRotas() {
    }

    public static void registrar(Servidor servidor) {
        CheckinDAO dao = new CheckinDAO();

        servidor.get("/checkins", r -> dao.listar(r.filtroData("data"), r.filtroInteiro("id_aluno")));

        servidor.post("/checkins", r -> {
            Corpo c = r.corpo();
            return dao.registrar(c.inteiro("id_aluno", "aluno"), c.inteiro("id_atendente", "atendente"));
        });
    }
}
