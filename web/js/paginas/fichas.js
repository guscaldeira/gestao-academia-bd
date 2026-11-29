function tabelaItens(itens) {
  return tabela([
    ['Exercício', i => esc(i.exercicio)],
    ['Grupo muscular', i => esc(i.grupo_muscular || '-')],
    ['Séries', i => i.series],
    ['Repetições', i => i.repeticoes],
    ['Carga', i => i.carga_kg === null ? '-' : `${Number(i.carga_kg).toLocaleString('pt-BR')} kg`]
  ], itens, 'Ficha sem exercícios.');
}

async function paginaFichas(area) {
  let aba = 'fichas';
  let idAluno = '';
  let fichas = [];

  const alunos = await Api.get('/alunos', { status: 'todos' });

  function desenhar() {
    const ehFichas = aba === 'fichas';

    area.innerHTML = `
      <div class="cabecalho">
        <h1>Fichas e exercícios</h1>
        <button type="button" class="botao" data-acao="${ehFichas ? 'nova-ficha' : 'novo-exercicio'}">
          ${ehFichas ? 'Nova ficha' : 'Novo exercício'}
        </button>
      </div>

      ${abas([['fichas', 'Fichas de treino'], ['exercicios', 'Exercícios']], aba)}

      ${ehFichas ? `
        <form class="filtros">
          <label class="largo">Aluno
            <select name="id_aluno">${opcoesHTML(opcoesAlunos(alunos), idAluno, 'Todos os alunos')}</select>
          </label>
        </form>
        <div id="lista"></div>`
      : '<section class="bloco"><div id="lista"></div></section>'}`;

    if (!ehFichas) return carregarExercicios();

    const filtros = area.querySelector('.filtros');
    aoFiltrar(filtros, async () => {
      idAluno = filtros.id_aluno.value;
      await carregarFichas();
    });
    return carregarFichas();
  }

  async function carregarExercicios() {
    const exercicios = await Api.get('/exercicios');

    area.querySelector('#lista').innerHTML = tabela([
      ['Exercício', e => esc(e.nome)],
      ['Grupo muscular', e => esc(e.grupo_muscular || '-')]
    ], exercicios, 'Nenhum exercício cadastrado.');
  }

  async function carregarFichas() {
    fichas = await Api.get('/fichas', { id_aluno: idAluno });

    area.querySelector('#lista').innerHTML = fichas.length
      ? fichas.map(f => {
          const situacao = situacaoFicha(f);
          return `
            <section class="bloco">
              <div class="bloco-titulo">
                <div>
                  <h2>${esc(f.aluno)} ${selo(situacao)}</h2>
                  <p class="suave">Instrutor: ${esc(f.instrutor)} |
                    Início: ${formatarData(f.data_inicio)} | Validade: ${formatarData(f.data_validade)}</p>
                </div>
                ${situacao === 'vigente' ? botao('Atualizar exercícios', 'editar', f.id_ficha) : ''}
              </div>
              ${tabelaItens(f.itens)}
            </section>`;
        }).join('')
      : '<p class="bloco vazio">Nenhuma ficha encontrada.</p>';
  }

  function linhaItem(exercicios, item = {}) {
    const opcoes = exercicios.map(e => [e.id_exercicio, `${e.nome} (${e.grupo_muscular || '-'})`]);

    return `
      <div class="item-ficha">
        <label>Exercício
          <select data-campo="id_exercicio" required>${opcoesHTML(opcoes, item.id_exercicio, 'Selecione...')}</select>
        </label>
        <label>Séries
          <input type="number" data-campo="series" min="1" step="1" required value="${item.series ?? ''}">
        </label>
        <label>Repetições
          <input type="number" data-campo="repeticoes" min="1" step="1" required value="${item.repeticoes ?? ''}">
        </label>
        <label>Carga (kg)
          <input type="number" data-campo="carga_kg" min="0" max="9999.99" step="0.01" value="${item.carga_kg ?? ''}">
        </label>
        <button type="button" class="botao pequeno perigo" data-remover>Remover</button>
      </div>`;
  }

  function lerItens(formulario) {
    return [...formulario.querySelectorAll('.item-ficha')].map(linha => {
      const valor = campo => linha.querySelector(`[data-campo="${campo}"]`).value;
      return {
        id_exercicio: Number(valor('id_exercicio')),
        series: Number(valor('series')),
        repeticoes: Number(valor('repeticoes')),
        carga_kg: valor('carga_kg') === '' ? null : Number(valor('carga_kg'))
      };
    });
  }

  async function formularioFicha(ficha) {
    const exercicios = await Api.get('/exercicios');
    const ativos = await Api.get('/alunos', { status: 'ativos' });
    const instrutores = await Api.get('/instrutores', { status: 'ativos' });
    const itens = ficha ? ficha.itens : [{}];

    const campos = ficha ? [] : [
      { nome: 'id_aluno', rotulo: 'Aluno', tipo: 'select', opcoes: opcoesAlunos(ativos) },
      { nome: 'id_instrutor', rotulo: 'Instrutor', tipo: 'select', opcoes: instrutores.map(i => [i.id_instrutor, i.nome]) },
      { nome: 'data_inicio', rotulo: 'Data de início', tipo: 'date' },
      { nome: 'data_validade', rotulo: 'Validade', tipo: 'date' }
    ];

    abrirFormulario({
      titulo: ficha ? `Atualizar ficha de ${ficha.aluno}` : 'Nova ficha de treino',
      campos,
      valores: ficha ? {} : { id_aluno: idAluno, data_inicio: hoje() },
      extra: `
        <h2>Exercícios</h2>
        <div id="itens">${itens.map(i => linhaItem(exercicios, i)).join('')}</div>
        <button type="button" class="botao pequeno claro" id="adicionar">Adicionar exercício</button>
        <br><br>`,
      aoAbrir: formulario => {
        const caixa = formulario.querySelector('#itens');

        formulario.querySelector('#adicionar').onclick = () => {
          caixa.insertAdjacentHTML('beforeend', linhaItem(exercicios));
        };
        caixa.onclick = evento => {
          if (evento.target.matches('[data-remover]')) evento.target.closest('.item-ficha').remove();
        };
      },
      aoSalvar: async (dados, formulario) => {
        const itens = lerItens(formulario);
        if (new Set(itens.map(i => i.id_exercicio)).size < itens.length) {
          throw new Error('O mesmo exercício não pode aparecer duas vezes na ficha.');
        }

        if (ficha) {
          await Api.put(`/fichas/${ficha.id_ficha}`, { itens });
        } else {
          await Api.post('/fichas', {
            id_aluno: Number(dados.id_aluno),
            id_instrutor: Number(dados.id_instrutor),
            data_inicio: dados.data_inicio,
            data_validade: dados.data_validade,
            itens
          });
        }
        avisar('Ficha salva com sucesso.');
        await carregarFichas();
      }
    });
  }

  function novoExercicio() {
    abrirFormulario({
      titulo: 'Novo exercício',
      campos: [
        { nome: 'nome', rotulo: 'Nome do exercício', atributos: 'maxlength="100"' },
        { nome: 'grupo_muscular', rotulo: 'Grupo muscular', atributos: 'maxlength="100"' }
      ],
      aoSalvar: async dados => {
        await Api.post('/exercicios', dados);
        avisar('Exercício cadastrado.');
        await carregarExercicios();
      }
    });
  }

  ligarCliques(area, {
    'nova-ficha': () => formularioFicha(),
    editar: id => formularioFicha(fichas.find(f => f.id_ficha === id)),
    'novo-exercicio': novoExercicio
  }, novaAba => {
    aba = novaAba;
    desenhar().catch(erro => avisar(erro.message, true));
  });

  await desenhar();
}