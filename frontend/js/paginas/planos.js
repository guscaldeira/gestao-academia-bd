async function paginaPlanos(area) {
  area.innerHTML = `
    <div class="cabecalho">
      <h1>Planos</h1>
      <button type="button" class="botao" data-acao="novo">Novo plano</button>
    </div>

    <section class="bloco">
      <h2>Planos ativos</h2>
      <div id="ativos"></div>
    </section>

    <section class="bloco">
      <h2>Todos os planos</h2>
      <div id="lista"></div>
    </section>`;

  let planos = [];

  const duracao = p => `${p.duracao_meses} ${p.duracao_meses > 1 ? 'meses' : 'mês'}`;

  async function carregar() {
    planos = await Api.get('/planos', { status: 'todos' });
    const ativos = await Api.get('/planos', { status: 'ativos' });

    area.querySelector('#ativos').innerHTML = ativos.length
      ? `<div class="cartoes">${ativos.map(p => `
          <article class="cartao">
            <h2>${esc(p.nome)}</h2>
            <strong>${formatarMoeda(p.valor_mensal)} <small>por mês</small></strong>
            <p>${esc(p.descricao || '')}</p>
            <p class="suave">Duração: ${duracao(p)}</p>
          </article>`).join('')}</div>`
      : '<p class="vazio">Nenhum plano ativo.</p>';

    area.querySelector('#lista').innerHTML = tabela([
      ['Nome', p => esc(p.nome)],
      ['Descrição', p => esc(p.descricao || '-')],
      ['Valor mensal', p => formatarMoeda(p.valor_mensal)],
      ['Duração', duracao],
      ['Situação', p => selo(p.ativo ? 'ativo' : 'desativado')],
      ['', p => `<div class="acoes">${p.ativo
        ? botao('Desativar', 'situacao', p.id_plano, 'perigo')
        : botao('Ativar', 'situacao', p.id_plano)}</div>`]
    ], planos);
  }

  ligarCliques(area, {
    novo: () => abrirFormulario({
      titulo: 'Novo plano',
      campos: [
        { nome: 'nome', rotulo: 'Nome do plano', largo: true, atributos: 'maxlength="100"' },
        { nome: 'descricao', rotulo: 'Descrição', tipo: 'textarea', largo: true },
        { nome: 'valor_mensal', rotulo: 'Valor mensal (R$)', tipo: 'number', atributos: 'min="0.01" step="0.01"' },
        { nome: 'duracao_meses', rotulo: 'Duração (meses)', tipo: 'number', atributos: 'min="1" step="1"' }
      ],
      aoSalvar: async dados => {
        await Api.post('/planos', {
          ...dados,
          valor_mensal: Number(dados.valor_mensal),
          duracao_meses: Number(dados.duracao_meses)
        });
        avisar('Plano cadastrado.');
        await carregar();
      }
    }),

    situacao: async id => {
      const plano = planos.find(p => p.id_plano === id);
      await Api.put(`/planos/${id}/situacao`, { ativo: !plano.ativo });
      avisar(plano.ativo ? 'Plano desativado.' : 'Plano ativado.');
      await carregar();
    }
  });

  await carregar();
}