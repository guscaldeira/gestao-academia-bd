async function paginaAulas(area) {
  let aba = 'grade';
  let aulas = [];
  let aulaAberta = null; 

  function desenhar() {
    if (aba === 'grade') {
      area.innerHTML = `
        <div class="cabecalho">
          <h1>Aulas e modalidades</h1>
          <button type="button" class="botao" data-acao="nova-aula">Nova aula</button>
        </div>
        ${abas([['grade', 'Grade de aulas'], ['modalidades', 'Modalidades']], aba)}
        <section class="bloco"><div id="lista"></div></section>
        <section class="bloco" id="inscritos" hidden></section>`;
      return carregarGrade();
    }

    area.innerHTML = `
      <div class="cabecalho">
        <h1>Aulas e modalidades</h1>
        <button type="button" class="botao" data-acao="nova-modalidade">Nova modalidade</button>
      </div>
      ${abas([['grade', 'Grade de aulas'], ['modalidades', 'Modalidades']], aba)}
      <section class="bloco"><div id="lista"></div></section>`;
    return carregarModalidades();
  }

  async function carregarModalidades() {
    const modalidades = await Api.get('/modalidades');
    area.querySelector('#lista').innerHTML =
      tabela([['Modalidade', m => esc(m.nome)]], modalidades, 'Nenhuma modalidade cadastrada.');
  }

  async function carregarGrade() {
    aulas = await Api.get('/aulas');

    area.querySelector('#lista').innerHTML = tabela([
      ['Dia', a => esc(DIAS_SEMANA[a.dia_semana])],
      ['Horário', a => esc(a.horario)],
      ['Modalidade', a => esc(a.modalidade)],
      ['Instrutor', a => esc(a.instrutor)],
      ['Capacidade', a => a.capacidade],
      ['Vagas livres', a => a.inscritos >= a.capacidade ? selo('lotada') : a.capacidade - a.inscritos],
      ['', a => `<div class="acoes">${botao('Ver inscritos', 'inscritos', a.id_aula)}</div>`]
    ], aulas, 'Nenhuma aula cadastrada.');

    if (aulaAberta) await carregarInscritos();
  }

  async function carregarInscritos() {
    const aula = aulas.find(a => a.id_aula === aulaAberta);
    const inscritos = await Api.get(`/aulas/${aulaAberta}/inscritos`);
    const aptos = (await Api.get('/alunos', { status: 'ativos' }))
      .filter(a => a.situacao_matricula === 'ativa')
      .filter(a => !inscritos.some(i => i.id_aluno === a.id_aluno));

    const vagas = aula.capacidade - inscritos.length;
    const bloco = area.querySelector('#inscritos');
    bloco.hidden = false;

    bloco.innerHTML = `
      <h2>${esc(aula.modalidade)} - ${esc(DIAS_SEMANA[aula.dia_semana])} às ${esc(aula.horario)}</h2>
      <p class="suave">Instrutor: ${esc(aula.instrutor)} | Inscritos: ${inscritos.length} |
        <b>Vagas livres: ${vagas}</b></p><br>

      <form class="filtros" id="inscrever">
        <label class="largo">Inscrever aluno (somente com matrícula ativa)
          <select name="id_aluno" required ${vagas > 0 ? '' : 'disabled'}>
            ${opcoesHTML(opcoesAlunos(aptos), '', vagas > 0 ? 'Selecione...' : 'Aula lotada')}
          </select>
        </label>
        <button type="submit" class="botao" ${vagas > 0 ? '' : 'disabled'}>Inscrever</button>
      </form>

      ${tabela([
        ['Aluno', i => esc(i.aluno)],
        ['', i => `<div class="acoes">${botao('Cancelar inscrição', 'remover', i.id_inscricao, 'perigo')}</div>`]
      ], inscritos, 'Nenhum aluno inscrito.')}`;

    const formulario = bloco.querySelector('#inscrever');
    formulario.onsubmit = async evento => {
      evento.preventDefault();
      try {
        await Api.post(`/aulas/${aula.id_aula}/inscritos`, { id_aluno: Number(formulario.id_aluno.value) });
        avisar('Aluno inscrito.');
        await carregarGrade();
      } catch (erro) {
        avisar(erro.message, true);
      }
    };
  }

  async function novaAula() {
    const modalidades = await Api.get('/modalidades');
    const instrutores = await Api.get('/instrutores', { status: 'ativos' });

    abrirFormulario({
      titulo: 'Nova aula',
      campos: [
        { nome: 'id_modalidade', rotulo: 'Modalidade', tipo: 'select', opcoes: modalidades.map(m => [m.id_modalidade, m.nome]) },
        { nome: 'id_instrutor', rotulo: 'Instrutor responsável', tipo: 'select', opcoes: instrutores.map(i => [i.id_instrutor, i.nome]) },
        { nome: 'dia_semana', rotulo: 'Dia da semana', tipo: 'select', opcoes: Object.entries(DIAS_SEMANA) },
        { nome: 'horario', rotulo: 'Horário', tipo: 'time' },
        { nome: 'capacidade', rotulo: 'Capacidade (vagas)', tipo: 'number', atributos: 'min="1" step="1"' }
      ],
      aoSalvar: async dados => {
        await Api.post('/aulas', {
          ...dados,
          id_modalidade: Number(dados.id_modalidade),
          id_instrutor: Number(dados.id_instrutor),
          capacidade: Number(dados.capacidade)
        });
        avisar('Aula cadastrada.');
        await carregarGrade();
      }
    });
  }

  function novaModalidade() {
    abrirFormulario({
      titulo: 'Nova modalidade',
      campos: [{ nome: 'nome', rotulo: 'Nome da modalidade', largo: true, atributos: 'maxlength="100"' }],
      aoSalvar: async dados => {
        await Api.post('/modalidades', dados);
        avisar('Modalidade cadastrada.');
        await carregarModalidades();
      }
    });
  }

  ligarCliques(area, {
    'nova-aula': novaAula,
    'nova-modalidade': novaModalidade,
    inscritos: async id => {
      aulaAberta = id;
      await carregarInscritos();
      area.querySelector('#inscritos').scrollIntoView({ behavior: 'smooth' });
    },
    remover: async id => {
      if (!confirm('Cancelar esta inscrição e liberar a vaga?')) return;
      await Api.excluir(`/inscricoes/${id}`);
      avisar('Inscrição cancelada.');
      await carregarGrade();
    }
  }, novaAba => {
    aba = novaAba;
    aulaAberta = null;
    desenhar().catch(erro => avisar(erro.message, true));
  });

  await desenhar();
}