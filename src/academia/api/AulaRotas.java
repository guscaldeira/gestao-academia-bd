package academia.api;

import academia.dao.AulaDAO;
import academia.dao.ModalidadeDAO;
import academia.infra.Servidor;

/** Rotas de modalidades, aulas e inscrições em aulas. */
public final class AulaRotas {

    private AulaRotas() {
    }

    public static void registrar(Servidor servidor) {
        ModalidadeDAO modalidades = new ModalidadeDAO();
        servidor.get("/modalidades", r -> modalidades.listar());
        servidor.post("/modalidades", r -> modalidades.inserir(r.corpo()));

        AulaDAO aulas = new AulaDAO();
        servidor.get("/aulas", r -> aulas.listar());
        servidor.post("/aulas", r -> aulas.criar(r.corpo()));
        servidor.get("/aulas/{id}/inscritos", r -> aulas.inscritos(r.id()));
        servidor.post("/aulas/{id}/inscritos",
                r -> aulas.inscrever(r.id(), r.corpo().inteiro("id_aluno", "aluno")));
        servidor.delete("/inscricoes/{id}", r -> {
            aulas.cancelarInscricao(r.id());
            return null;
        });
    }
}
