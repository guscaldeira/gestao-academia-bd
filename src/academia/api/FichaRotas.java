package academia.api;

import academia.dao.ExercicioDAO;
import academia.dao.FichaDAO;
import academia.infra.Servidor;

/** Rotas de fichas de treino e exercícios. */
public final class FichaRotas {

    private FichaRotas() {
    }

    public static void registrar(Servidor servidor) {
        FichaDAO fichas = new FichaDAO();
        servidor.get("/fichas", r -> fichas.listar(r.filtroInteiro("id_aluno")));
        servidor.post("/fichas", r -> fichas.criar(r.corpo()));
        servidor.put("/fichas/{id}", r -> fichas.atualizarItens(r.id(), r.corpo()));

        ExercicioDAO exercicios = new ExercicioDAO();
        servidor.get("/exercicios", r -> exercicios.listar());
        servidor.post("/exercicios", r -> exercicios.inserir(r.corpo()));
    }
}
