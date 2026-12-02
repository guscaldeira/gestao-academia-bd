async function paginaEquipe(area) {
  const camposComuns = [
    { nome: 'nome', rotulo: 'Nome completo', largo: true, atributos: 'maxlength="100"' },
    { nome: 'cpf', rotulo: 'CPF', atributos: 'placeholder="000.000.000-00" minlength="14" maxlength="14"' },
    { nome: 'telefone', rotulo: 'Telefone', tipo: 'tel', atributos: 'maxlength="20"' }
  ];

  const grupos = {
    atendentes: {
      titulo: 'Atendentes / Recepção',
      singular: 'atendente',
      chave: 'id_atendente',
      campos: [
        ...camposComuns,
        {
          nome: 'turno', rotulo: 'Turno', tipo: 'select',
          opcoes: ['Manhã', 'Tarde', 'Noite', 'Integral'].map(t => [t, t])
        }
      ],
      colunas: [['Turno', p => esc(p.turno || '-')]]
    },
    instrutores: {
      titulo: 'Instrutores',
      singular: 'instrutor',
      chave: 'id_instrutor',
      campos: [
        ...camposComuns,
        { nome: 'cref', rotulo: 'CREF (registro profissional)', atributos: 'maxlength="30"' },
        { nome: 'especialidade', rotulo: 'Especialidade', atributos: 'maxlength="100"' }
      ],
      colunas: [
        ['CREF', p => esc(p.cref)],
        ['Especialidade', p => esc(p.especialidade || '-')]
      ]
    }
  };

  area.innerHTML = `
    <div class="cabecalho"><h1>Equipe</h1></div>

    <form class="filtros">
      <label>Mostrar
        <select name="status">
          <option value="ativos">Funcionários ativos</option>
          <option value="inativos">Funcionários inativos</option>
          <option value="todos">Todos</option>
        </select>
      </label>
    </form>

    ${Object.entries(grupos).map(([nome, g]) => `
      <section class="bloco">
        <div class="bloco-titulo">
          <h2>${g.titulo}</h2>
          <button type="button" class="botao" data-acao="novo-${nome}">Novo ${g.singular}</button>
        </div>
        <div id="lista-${nome}"></div>
      </section>`).join('')}`;

  const filtros = area.querySelector('.filtros');
  const pessoas = {};

  async function carregar() {
    for (const [nome, g] of Object.entries(grupos)) {
      pessoas[nome] = await Api.get(`/${nome}`, { status: filtros.status.value });

      area.querySelector(`#lista-${nome}`).innerHTML = tabela([
        ['Nome', p => esc(p.nome)],
        ['CPF', p => esc(p.cpf)],
        ['Contato', p => esc(p.telefone || '-')],
        ...g.colunas,
        ['Situação', p => seloAtivo(p.ativo)],
        ['', p => `<div class="acoes">
          ${botao('Editar', `editar-${nome}`, p[g.chave])}
          ${p.ativo ? botao('Inativar', `inativar-${nome}`, p[g.chave], 'perigo') : botao('Reativar', `reativar-${nome}`, p[g.chave])}
        </div>`]
      ], pessoas[nome]);
    }
  }

  function formulario(nome, pessoa) {
    const g = grupos[nome];

    abrirFormulario({
      titulo: `${pessoa ? 'Editar' : 'Novo'} ${g.singular}`,
      campos: g.campos,
      valores: pessoa || {},
      aoSalvar: async dados => {
        if (pessoa) await Api.put(`/${nome}/${pessoa[g.chave]}`, dados);
        else await Api.post(`/${nome}`, dados);

        avisar('Cadastro salvo com sucesso.');
        await carregar();
      }
    });
  }

  const acoes = {};

  Object.entries(grupos).forEach(([nome, g]) => {
    const encontrar = id => pessoas[nome].find(p => p[g.chave] === id);

    acoes[`novo-${nome}`] = () => formulario(nome);
    acoes[`editar-${nome}`] = id => formulario(nome, encontrar(id));
    acoes[`inativar-${nome}`] = async id => {
      const pessoa = encontrar(id);
      if (!confirm(`Inativar ${pessoa.nome}? Os registros antigos serão mantidos.`)) return;

      await Api.put(`/${nome}/${id}/situacao`, { ativo: false });
      avisar('Funcionário inativado.');
      await carregar();
    };
    acoes[`reativar-${nome}`] = async id => {
      await Api.put(`/${nome}/${id}/situacao`, { ativo: true });
      avisar('Funcionário reativado.');
      await carregar();
    };
  });

  ligarCliques(area, acoes);
  aoFiltrar(filtros, carregar);
  await carregar();
}