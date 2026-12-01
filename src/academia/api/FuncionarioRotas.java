package academia.api;

import academia.dao.AtendenteDAO;
import academia.dao.InstrutorDAO;
import academia.infra.Servidor;

/** Rotas de atendentes e instrutores (mesmo formato das rotas de alunos). */
public final class FuncionarioRotas {

    private FuncionarioRotas() {
    }

    public static void registrar(Servidor servidor) {
        AtendenteDAO atendentes = new AtendenteDAO();
        servidor.get("/atendentes", r -> atendentes.listar(r.status()));
        servidor.post("/atendentes", r -> atendentes.inserir(r.corpo()));
        servidor.put("/atendentes/{id}", r -> atendentes.atualizar(r.id(), r.corpo()));
        servidor.put("/atendentes/{id}/situacao",
                r -> atendentes.definirAtivo(r.id(), r.corpo().booleano("ativo", "ativo")));

        InstrutorDAO instrutores = new InstrutorDAO();
        servidor.get("/instrutores", r -> instrutores.listar(r.status()));
        servidor.post("/instrutores", r -> instrutores.inserir(r.corpo()));
        servidor.put("/instrutores/{id}", r -> instrutores.atualizar(r.id(), r.corpo()));
        servidor.put("/instrutores/{id}/situacao",
                r -> instrutores.definirAtivo(r.id(), r.corpo().booleano("ativo", "ativo")));
    }
}
