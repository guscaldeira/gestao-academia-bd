async function paginaAlunos(area) {
  area.innerHTML = `
    <div class="cabecalho">
      <h1>Alunos</h1>
      <button type="button" class="botao" data-acao="novo">Novo aluno</button>
    </div>

    <section class="bloco">
      <form class="filtros">
        <label class="largo">Buscar por nome ou CPF
          <input type="search" name="busca" placeholder="Digite parte do nome ou do CPF">
        </label>
        <label>Mostrar
          <select name="status">
            <option value="ativos">Alunos ativos</option>
            <option value="inativos">Alunos inativos</option>
            <option value="todos">Todos</option>
          </select>
        </label>
      </form>
      <div id="lista"></div>
    </section>`;

  const filtros = area.querySelector('.filtros');
  const lista = area.querySelector('#lista');
  let alunos = [];

  async function carregar() {
    alunos = await Api.get('/alunos', Object.fromEntries(new FormData(filtros)));

    lista.innerHTML = tabela([
      ['Nome', a => esc(a.nome)],
      ['CPF', a => esc(a.cpf)],
      ['Telefone', a => esc(a.telefone || '-')],
      ['Matrícula', a => selo(a.situacao_matricula)],
      ['Cadastro', a => seloAtivo(a.ativo)],
      ['', a => `<div class="acoes">
        <a class="botao pequeno" href="#acompanhamento/${a.id_aluno}">Acompanhar</a>
        ${botao('Editar', 'editar', a.id_aluno)}
        ${a.ativo ? botao('Inativar', 'inativar', a.id_aluno, 'perigo') : botao('Reativar', 'reativar', a.id_aluno)}
      </div>`]
    ], alunos);
  }

  function formulario(aluno) {
    abrirFormulario({
      titulo: aluno ? 'Editar aluno' : 'Novo aluno',
      valores: aluno || {},
      campos: [
        { nome: 'nome', rotulo: 'Nome completo', largo: true, atributos: 'maxlength="100"' },
        { nome: 'cpf', rotulo: 'CPF', atributos: 'placeholder="000.000.000-00" minlength="14" maxlength="14"' },
        { nome: 'data_nascimento', rotulo: 'Data de nascimento', tipo: 'date', atributos: `max="${hoje()}"` },
        { nome: 'telefone', rotulo: 'Telefone', tipo: 'tel', atributos: 'maxlength="20"' },
        { nome: 'email', rotulo: 'E-mail', tipo: 'email', atributos: 'maxlength="100"' },
        { nome: 'endereco', rotulo: 'Endereço', largo: true, atributos: 'maxlength="200"' }
      ],
      aoSalvar: async dados => {
        if (aluno) await Api.put(`/alunos/${aluno.id_aluno}`, dados);
        else await Api.post('/alunos', dados);

        avisar('Aluno salvo com sucesso.');
        await carregar();
      }
    });
  }

  ligarCliques(area, {
    novo: () => formulario(),
    editar: id => formulario(alunos.find(a => a.id_aluno === id)),
    inativar: async id => {
      const aluno = alunos.find(a => a.id_aluno === id);
      if (!confirm(`Inativar ${aluno.nome}? O histórico será mantido.`)) return;

      await Api.put(`/alunos/${id}/situacao`, { ativo: false });
      avisar('Aluno inativado.');
      await carregar();
    },
    reativar: async id => {
      await Api.put(`/alunos/${id}/situacao`, { ativo: true });
      avisar('Aluno reativado.');
      await carregar();
    }
  });

  aoFiltrar(filtros, carregar);
  await carregar();
}