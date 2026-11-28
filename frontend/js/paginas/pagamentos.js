async function paginaPagamentos(area) {
  const agora = new Date();
  let mes = agora.getMonth() + 1;
  let ano = agora.getFullYear();
  let linhas = [];

  area.innerHTML = `
    <div class="cabecalho">
      <h1>Pagamentos</h1>
      <button type="button" class="botao" data-acao="novo">Registrar pagamento</button>
    </div>

    <section class="bloco">
      <h2>Mensalidades pendentes do mês</h2>
      <form class="filtros">${camposMesAno(mes, ano)}</form>
      <div id="lista"></div>
    </section>`;

  const filtros = area.querySelector('.filtros');

  async function carregar() {
    const lista = area.querySelector('#lista');

    if (String(ano).length !== 4) {
      lista.innerHTML = '<p class="vazio">Informe o ano com 4 números.</p>';
      return;
    }

    linhas = await Api.get('/pagamentos/pendentes', { mes, ano });

    lista.innerHTML = tabela([
      ['Aluno', l => esc(l.aluno)],
      ['Plano', l => esc(l.plano)],
      ['Valor da mensalidade', l => formatarMoeda(l.valor_mensal)],
      ['', l => `<div class="acoes">${botao('Registrar pagamento', 'pagar', l.id_matricula)}</div>`]
    ], linhas, 'Nenhuma mensalidade pendente neste mês.');
  }

  async function registrar(idMatricula = '') {
    const alunos = await Api.get('/alunos', { status: 'todos' });

    const matriculas = (await Api.get('/matriculas')).filter(
      m => m.situacao !== 'cancelada' && !m.data_cancelamento
    );
    const cpf = id => alunos.find(a => a.id_aluno === id)?.cpf || '';
    
    abrirFormulario({
      titulo: 'Registrar pagamento',
      valores: {
        id_matricula: idMatricula,
        data_pagamento: hoje(),
        mes: Number(mes),
        ano
      },
      campos: [
        {
          nome: 'id_matricula', rotulo: 'Matrícula', tipo: 'select', largo: true,
          opcoes: matriculas.map(m => [m.id_matricula,
            `${m.aluno} (${cpf(m.id_aluno)}) - ${m.plano}: ${formatarData(m.data_inicio)} a ${formatarData(m.data_fim)}`])
        },
        { nome: 'valor', rotulo: 'Valor (R$)', tipo: 'number', atributos: 'min="0.01" step="0.01"' },
        { nome: 'data_pagamento', rotulo: 'Data do pagamento', tipo: 'date', atributos: `max="${hoje()}"` },
        {
          nome: 'forma_pagamento', rotulo: 'Forma de pagamento', tipo: 'select', largo: true,
          opcoes: Object.entries(FORMAS_PAGAMENTO)
        },
        { nome: 'mes', rotulo: 'Mês de referência', tipo: 'select', opcoes: MESES.map((m, i) => [i + 1, m]) },
        { nome: 'ano', rotulo: 'Ano de referência', tipo: 'number', atributos: 'min="2000" max="2100"' }
      ],
      aoSalvar: async dados => {
        await Api.post('/pagamentos', {
          id_matricula: Number(dados.id_matricula),
          valor: Number(dados.valor),
          data_pagamento: dados.data_pagamento,
          forma_pagamento: dados.forma_pagamento,
          mes_referencia: mesReferencia(Number(dados.mes), dados.ano)
        });
        avisar('Pagamento registrado.');
        await carregar();
      }
    });
  }

  ligarCliques(area, { novo: () => registrar(), pagar: id => registrar(id) });

  aoFiltrar(filtros, async () => {
    [mes, ano] = [filtros.mes.value, filtros.ano.value];
    await carregar();
  });
  await carregar();
}