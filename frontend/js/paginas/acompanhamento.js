async function paginaAcompanhamento(area, idAluno) {
  const alunos = await Api.get('/alunos', { status: 'todos' });

  area.innerHTML = `
    <div class="cabecalho"><h1>Acompanhamento do aluno</h1></div>

    <form class="filtros">
      <label class="largo">Aluno
        <select name="id_aluno">${opcoesHTML(opcoesAlunos(alunos), idAluno, 'Selecione um aluno...')}</select>
      </label>
    </form>
    <div id="painel"></div>`;

  const seletor = area.querySelector('select');
  seletor.onchange = () => {
    location.hash = seletor.value ? `acompanhamento/${seletor.value}` : 'acompanhamento';
  };
  area.querySelector('form').onsubmit = evento => evento.preventDefault();

  const painel = area.querySelector('#painel');

  if (!idAluno) {
    painel.innerHTML = '<p class="bloco vazio">Escolha um aluno para ver a ficha de treino, os planos, os pagamentos e as presenças.</p>';
    return;
  }

  const [fichas, matriculas, pagamentos, checkins] = await Promise.all([
    Api.get('/fichas', { id_aluno: idAluno }),
    Api.get('/matriculas', { id_aluno: idAluno }),
    Api.get('/pagamentos', { id_aluno: idAluno }),
    Api.get('/checkins', { id_aluno: idAluno })
  ]);

  const vigente = fichas.find(f => situacaoFicha(f) === 'vigente');
  const planos = [...matriculas].sort((a, b) => b.data_inicio.localeCompare(a.data_inicio));

  painel.innerHTML = `
    <section class="bloco">
      <h2>Ficha de treino vigente</h2>
      ${vigente ? `
        <p class="suave">Instrutor: ${esc(vigente.instrutor)} |
          Início: ${formatarData(vigente.data_inicio)} | Validade: ${formatarData(vigente.data_validade)}</p>
        ${tabelaItens(vigente.itens)}`
      : '<p class="vazio">Este aluno não tem ficha vigente.</p>'}
    </section>

    <section class="bloco">
      <h2>Histórico de planos contratados</h2>
      ${tabela([
        ['Plano', m => esc(m.plano)],
        ['Período', m => `${formatarData(m.data_inicio)} a ${formatarData(m.data_fim)}`],
        ['Valor mensal', m => formatarMoeda(m.valor_mensal)],
        ['Registro', m => formatarData(m.data_registro)],
        ['Tipo', m => m.tipo === 'RENOVACAO' ? 'Renovação' : 'Nova'],
        ['Situação', m => selo(situacaoMatricula(m)) +
          (m.data_cancelamento ? ` <small class="suave">em ${formatarData(m.data_cancelamento)}</small>` : '')]
      ], planos, 'Nenhum plano contratado.')}
    </section>

    <section class="bloco">
      <h2>Pagamentos / mensalidades</h2>
      ${tabela([
        ['Data', p => formatarData(p.data_pagamento)],
        ['Valor', p => formatarMoeda(p.valor)],
        ['Referência', p => formatarMesReferencia(p.mes_referencia)],
        ['Plano', p => esc(p.plano)],
        ['Forma', p => esc(FORMAS_PAGAMENTO[p.forma_pagamento])]
      ], pagamentos, 'Nenhum pagamento registrado.')}
    </section>

    <section class="bloco">
      <h2>Presenças</h2>
      ${tabela([
        ['Data', c => formatarData(c.data_hora)],
        ['Hora', c => formatarHora(c.data_hora)],
        ['Atendente', c => esc(c.atendente)]
      ], checkins, 'Nenhuma presença registrada.')}
    </section>`;
}