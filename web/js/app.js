const ROTAS = {
  alunos: paginaAlunos,
  equipe: paginaEquipe,
  planos: paginaPlanos,
  matriculas: paginaMatriculas,
  checkins: paginaCheckins,
  pagamentos: paginaPagamentos,
  aulas: paginaAulas,
  fichas: paginaFichas,
  acompanhamento: paginaAcompanhamento
};

async function navegar() {
  let [nome, id] = location.hash.slice(1).split('/');
  if (!ROTAS[nome]) nome = 'alunos';

  document.querySelectorAll('#menu a').forEach(link => {
    link.classList.toggle('ativo', link.getAttribute('href') === '#' + nome);
  });

  document.getElementById('janela').close();

  const area = document.createElement('div');
  document.getElementById('conteudo').replaceChildren(area);

  try {
    await ROTAS[nome](area, Number(id) || null);
  } catch (erro) {
    area.insertAdjacentHTML('beforeend', `<p class="erro">${esc(erro.message)}</p>`);
  }
}

window.addEventListener('hashchange', navegar);
navegar();