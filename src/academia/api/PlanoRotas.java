package academia.api;

import academia.dao.PlanoDAO;
import academia.infra.Servidor;

/** Rotas de planos: GET/POST /api/planos e PUT /api/planos/{id}/situacao. */
public final class PlanoRotas {

    private PlanoRotas() {
    }

    public static void registrar(Servidor servidor) {
        PlanoDAO dao = new PlanoDAO();

        servidor.get("/planos", r -> dao.listar(r.status()));
        servidor.post("/planos", r -> dao.inserir(r.corpo()));
        servidor.put("/planos/{id}/situacao", r -> dao.definirAtivo(r.id(), r.corpo().booleano("ativo", "ativo")));
    }
}
