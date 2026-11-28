async function paginaMatriculas(area) {
  const agora = new Date();
  let aba = 'mes';
  let mes = agora.getMonth() + 1;
  let ano = agora.getFullYear();
  let idAluno = '';
  let matriculas = [];

  const alunos = await Api.get('/alunos', { status: 'todos' });

  function desenhar() {
    const filtros = aba === 'mes'
      ? camposMesAno(mes, ano)
      : `<label class="largo">Aluno
           <select name="id_aluno">${opcoesHTML(opcoesAlunos(alunos), idAluno, 'Selecione um aluno...')}</select>
         </label>`;

    area.innerHTML = `
      <div class="cabecalho">
        <h1>Matrículas</h1>
        <button type="button" class="botao" data-acao="nova">Nova matrícula</button>
      </div>

      ${abas([['mes', 'Matrículas e renovações do mês'], ['aluno', 'Por aluno']], aba)}

      <section class="bloco">
        <form class="filtros">${filtros}</form>
        <div id="lista"></div>
      </section>`;

    aoFiltrar(area.querySelector('.filtros'), async () => {
      const form = area.querySelector('.filtros');
      if (aba === 'mes') [mes, ano] = [form.mes.value, form.ano.value];
      else idAluno = form.id_aluno.value;
      await carregar();
    });

    return carregar();
  }

  async function carregar() {
    const lista = area.querySelector('#lista');

    if (aba === 'mes' && String(ano).length !== 4) {
      lista.innerHTML = '<p class="vazio">Informe o ano com 4 números.</p>';
      return;
    }
    if (aba === 'aluno' && !idAluno) {
      lista.innerHTML = '<p class="vazio">Escolha um aluno para ver, renovar ou cancelar matrículas.</p>';
      return;
    }

    matriculas = await Api.get('/matriculas', aba === 'mes' ? { mes, ano } : { id_aluno: idAluno });

    lista.innerHTML = tabela([
      ['Aluno', m => esc(m.aluno)],
      ['Plano', m => esc(m.plano)],
      ['Registro', m => formatarData(m.data_registro)],
      ['Tipo', m => m.tipo === 'RENOVACAO' ? 'Renovação' : 'Nova'],
      ['Vigência', m => `${formatarData(m.data_inicio)} a ${formatarData(m.data_fim)}`],
      ['Situação', m => selo(situacaoMatricula(m)) +
        (m.data_cancelamento ? `<br><small class="suave">em ${formatarData(m.data_cancelamento)}</small>` : '')],
      ['', m => `<div class="acoes">
        ${m.renovavel ? botao('Renovar', 'renovar', m.id_matricula) : ''}
        ${situacaoMatricula(m) === 'ativa' ? botao('Cancelar', 'cancelar', m.id_matricula, 'perigo') : ''}
      </div>`]
    ], matriculas, aba === 'mes' ? 'Nenhuma matrícula registrada neste mês.' : 'Este aluno não tem matrículas.');
  }

  async function novaMatricula() {
    const ativos = await Api.get('/alunos', { status: 'ativos' });
    const planos = await Api.get('/planos', { status: 'ativos' });

    abrirFormulario({
      titulo: 'Nova matrícula',
      valores: { data_inicio: hoje(), id_aluno: idAluno },
      campos: [
        { nome: 'id_aluno', rotulo: 'Aluno', tipo: 'select', opcoes: opcoesAlunos(ativos), largo: true },
        { nome: 'id_plano', rotulo: 'Plano', tipo: 'select', opcoes: opcoesPlanos(planos), largo: true },
        { nome: 'data_inicio', rotulo: 'Data de início', tipo: 'date' }
      ],
      textoBotao: 'Matricular',
      aoSalvar: async dados => {
        await Api.post('/matriculas', {
          id_aluno: Number(dados.id_aluno),
          id_plano: Number(dados.id_plano),
          data_inicio: dados.data_inicio
        });
        avisar('Matrícula realizada.');
        await desenhar();
      }
    });
  }

  async function renovar(id) {
    const anterior = matriculas.find(m => m.id_matricula === id);
    const planos = await Api.get('/planos', { status: 'ativos' });
    const venceu = anterior.data_fim < hoje();

    abrirFormulario({
      titulo: `Renovar matrícula de ${anterior.aluno}`,
      valores: {
        id_plano: anterior.id_plano,
        data_inicio: venceu ? hoje() : somarDias(anterior.data_fim, 1)
      },
      campos: [
        { nome: 'id_plano', rotulo: 'Plano', tipo: 'select', opcoes: opcoesPlanos(planos), largo: true },
        {
          nome: 'data_inicio', rotulo: 'Início da nova vigência', tipo: 'date',
          atributos: venceu ? `min="${somarDias(anterior.data_fim, 1)}"` : 'readonly'
        }
      ],
      extra: `<p class="suave">Matrícula anterior: ${formatarData(anterior.data_inicio)} a ${formatarData(anterior.data_fim)}.
        ${venceu ? 'Como já venceu, informe a data de início.' : 'A nova vigência começa no dia seguinte ao fim.'}</p><br>`,
      textoBotao: 'Renovar',
      aoSalvar: async dados => {
        await Api.post(`/matriculas/${id}/renovar`, {
          id_plano: Number(dados.id_plano),
          data_inicio: dados.data_inicio
        });
        avisar('Matrícula renovada.');
        await desenhar();
      }
    });
  }

  function cancelar(id) {
    const matricula = matriculas.find(m => m.id_matricula === id);

    abrirFormulario({
      titulo: 'Cancelar matrícula',
      extra: `<p>Confirma o cancelamento da matrícula de <b>${esc(matricula.aluno)}</b> no plano <b>${esc(matricula.plano)}</b>?
        O histórico e os pagamentos serão mantidos.</p><br>`,
      textoBotao: 'Confirmar cancelamento',
      aoSalvar: async () => {
        await Api.post(`/matriculas/${id}/cancelar`);
        avisar('Matrícula cancelada.');
        await carregar();
      }
    });
  }

  ligarCliques(area, { nova: novaMatricula, renovar, cancelar }, novaAba => {
    aba = novaAba;
    desenhar().catch(erro => avisar(erro.message, true));
  });

  await desenhar();
}