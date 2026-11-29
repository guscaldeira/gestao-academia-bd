async function paginaCheckins(area) {
  const alunos = await Api.get('/alunos', { status: 'todos' });
  const alunosAtivos = alunos.filter(a => a.ativo);
  const atendentes = await Api.get('/atendentes', { status: 'ativos' });

  area.innerHTML = `
    <div class="cabecalho"><h1>Check-ins</h1></div>

    <section class="bloco">
      <h2>Registrar entrada</h2>
      <form id="registrar" class="filtros">
        <label class="largo">Aluno
          <select name="id_aluno" required>${opcoesHTML(opcoesAlunos(alunosAtivos), '', 'Selecione...')}</select>
        </label>
        <label>Atendente
          <select name="id_atendente" required>
            ${opcoesHTML(atendentes.map(a => [a.id_atendente, a.nome]), '', 'Selecione...')}
          </select>
        </label>
        <button type="submit" class="botao">Registrar check-in</button>
      </form>
      <p class="suave">A data e a hora são gravadas automaticamente.</p>
      <div id="resultado" role="alert"></div>
    </section>

    <section class="bloco">
      <h2>Check-ins registrados</h2>
      <form id="filtros" class="filtros">
        <label>Data <input type="date" name="data"></label>
        <label class="largo">Aluno
          <select name="id_aluno">${opcoesHTML(opcoesAlunos(alunos), '', 'Todos os alunos')}</select>
        </label>
      </form>
      <div id="lista"></div>
    </section>`;

  const registrar = area.querySelector('#registrar');
  const filtros = area.querySelector('#filtros');
  const resultado = area.querySelector('#resultado');

  async function carregar() {
    const checkins = await Api.get('/checkins', Object.fromEntries(new FormData(filtros)));

    area.querySelector('#lista').innerHTML = tabela([
      ['Aluno', c => esc(c.aluno)],
      ['Data', c => formatarData(c.data_hora)],
      ['Hora', c => formatarHora(c.data_hora)],
      ['Atendente', c => esc(c.atendente)]
    ], checkins, 'Nenhum check-in encontrado.');
  }

  registrar.onsubmit = async evento => {
    evento.preventDefault();
    const botaoSalvar = registrar.querySelector('[type="submit"]');
    botaoSalvar.disabled = true;

    try {
      await Api.post('/checkins', {
        id_aluno: Number(registrar.id_aluno.value),
        id_atendente: Number(registrar.id_atendente.value)
      });
      resultado.innerHTML = '<p class="sucesso">Check-in registrado. Entrada liberada.</p>';
      registrar.id_aluno.value = '';
      await carregar();
    } catch (erro) {
      resultado.innerHTML = `<br><p class="erro">${esc(erro.message)}</p>`;
    } finally {
      botaoSalvar.disabled = false;
    }
  };

  aoFiltrar(filtros, carregar);
  await carregar();
}