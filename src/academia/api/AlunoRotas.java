package academia.api;

import academia.dao.AlunoDAO;
import academia.infra.Servidor;

/** Rotas de alunos: GET/POST /api/alunos, PUT /api/alunos/{id} e PUT /api/alunos/{id}/situacao. */
public final class AlunoRotas {

    private AlunoRotas() {
    }

    public static void registrar(Servidor servidor) {
        AlunoDAO dao = new AlunoDAO();

        servidor.get("/alunos", r -> dao.listar(r.status(), r.filtro("busca")));
        servidor.post("/alunos", r -> dao.inserir(r.corpo()));
        servidor.put("/alunos/{id}", r -> dao.atualizar(r.id(), r.corpo()));
        servidor.put("/alunos/{id}/situacao", r -> dao.definirAtivo(r.id(), r.corpo().booleano("ativo", "ativo")));
    }
}
