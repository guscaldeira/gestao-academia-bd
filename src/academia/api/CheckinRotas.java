package academia.api;

import academia.dao.CheckinDAO;
import academia.infra.Corpo;
import academia.infra.ErroNegocio;
import academia.infra.Servidor;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/** Rotas de check-ins: GET /api/checkins?data=AAAA-MM-DD&id_aluno=1 e POST /api/checkins. */
public final class CheckinRotas {

    private CheckinRotas() {
    }

    public static void registrar(Servidor servidor) {
        CheckinDAO dao = new CheckinDAO();

        servidor.get("/checkins", r -> {
            LocalDate data = null;
            if (r.filtro("data") != null) {
                try {
                    data = LocalDate.parse(r.filtro("data"));
                } catch (DateTimeParseException e) {
                    throw new ErroNegocio("Data inválida no filtro.");
                }
            }
            return dao.listar(data, r.filtroInteiro("id_aluno"));
        });

        servidor.post("/checkins", r -> {
            Corpo c = r.corpo();
            return dao.registrar(c.inteiro("id_aluno", "aluno"), c.inteiro("id_atendente", "atendente"));
        });
    }
}
