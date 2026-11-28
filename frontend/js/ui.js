const MESES = ['Janeiro', 'Fevereiro', 'Março', 'Abril', 'Maio', 'Junho',
  'Julho', 'Agosto', 'Setembro', 'Outubro', 'Novembro', 'Dezembro'];

const DIAS_SEMANA = {
  SEGUNDA: 'Segunda-feira',
  TERCA: 'Terça-feira',
  QUARTA: 'Quarta-feira',
  QUINTA: 'Quinta-feira',
  SEXTA: 'Sexta-feira',
  SABADO: 'Sábado',
  DOMINGO: 'Domingo'
};

const FORMAS_PAGAMENTO = {
  PIX: 'Pix',
  CARTAO_CREDITO: 'Cartão de crédito',
  CARTAO_DEBITO: 'Cartão de débito',
  DINHEIRO: 'Dinheiro',
  BOLETO: 'Boleto'
};

function esc(valor) {
  return String(valor ?? '')
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;');
}

function paraISO(data) {
  const mes = String(data.getMonth() + 1).padStart(2, '0');
  const dia = String(data.getDate()).padStart(2, '0');
  return `${data.getFullYear()}-${mes}-${dia}`;
}

function hoje() {
  return paraISO(new Date());
}

function somarDias(iso, dias) {
  const [ano, mes, dia] = iso.split('-').map(Number);
  return paraISO(new Date(ano, mes - 1, dia + dias));
}

function formatarData(iso) {
  return iso ? iso.slice(0, 10).split('-').reverse().join('/') : '-';
}

function formatarHora(dataHora) {
  return dataHora ? dataHora.slice(11, 16) : '-';
}

function formatarMoeda(valor) {
  return Number(valor).toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' });
}

function mesReferencia(mes, ano) {
  return `${ano}-${String(mes).padStart(2, '0')}`;
}

function formatarMesReferencia(referencia) {
  const [ano, mes] = referencia.split('-');
  return `${MESES[mes - 1]}/${ano}`;
}

function mascaraCPF(valor) {
  return valor
    .replace(/\D/g, '')
    .slice(0, 11)
    .replace(/(\d{3})(\d)/, '$1.$2')
    .replace(/(\d{3})(\d)/, '$1.$2')
    .replace(/(\d{3})(\d{1,2})$/, '$1-$2');
}

function situacaoFicha(ficha) {
  if (hoje() < ficha.data_inicio) return 'agendada';
  if (hoje() > ficha.data_validade) return 'vencida';
  return 'vigente';
}


function situacaoMatricula(m) {
  if (m.data_cancelamento) return 'cancelada';
  if (hoje() < m.data_inicio) return 'futura';
  if (hoje() > m.data_fim) return 'vencida';
  return 'ativa';
}

function selo(texto) {
  const cores = {
    ativa: 'verde', ativo: 'verde', vigente: 'verde',
    cancelada: 'vermelho', inativo: 'vermelho', lotada: 'vermelho',
    vencida: 'amarelo', futura: 'amarelo', agendada: 'amarelo', desativado: 'amarelo'
  };
  return `<span class="selo ${cores[texto] || ''}">${esc(texto)}</span>`;
}

function seloAtivo(ativo) {
  return selo(ativo ? 'ativo' : 'inativo');
}

function tabela(colunas, linhas, textoVazio = 'Nenhum registro encontrado.') {
  if (!linhas.length) {
    return `<p class="vazio">${esc(textoVazio)}</p>`;
  }

  const titulos = colunas.map(([titulo]) => `<th>${titulo}</th>`).join('');
  const corpo = linhas.map(linha =>
    `<tr>${colunas.map(([, conteudo]) => `<td>${conteudo(linha)}</td>`).join('')}</tr>`
  ).join('');

  return `<div class="tabela"><table><thead><tr>${titulos}</tr></thead><tbody>${corpo}</tbody></table></div>`;
}

function botao(texto, acao, id = '', estilo = 'claro') {
  return `<button type="button" class="botao pequeno ${estilo}" data-acao="${acao}" data-id="${id}">${texto}</button>`;
}

function opcoesHTML(opcoes, selecionado, textoVazio) {
  const vazio = textoVazio !== undefined ? `<option value="">${esc(textoVazio)}</option>` : '';

  return vazio + opcoes.map(([valor, texto]) =>
    `<option value="${esc(valor)}" ${String(valor) === String(selecionado) ? 'selected' : ''}>${esc(texto)}</option>`
  ).join('');
}

function opcoesAlunos(alunos) {
  return alunos.map(a => [a.id_aluno, `${a.nome} (${a.cpf})${a.ativo ? '' : ' - inativo'}`]);
}

function opcoesPlanos(planos) {
  return planos.map(p => [p.id_plano, `${p.nome} - ${formatarMoeda(p.valor_mensal)}/mês (${p.duracao_meses} ${p.duracao_meses > 1 ? 'meses' : 'mês'})`]);
}

function camposMesAno(mes, ano) {
  const meses = MESES.map((nome, i) => [i + 1, nome]);
  return `
    <label>Mês <select name="mes">${opcoesHTML(meses, mes)}</select></label>
    <label>Ano <input type="number" name="ano" min="2000" max="2100" value="${ano}"></label>`;
}

function abas(lista, ativa) {
  return `<div class="abas">${lista.map(([chave, texto]) =>
    `<button type="button" data-aba="${chave}" class="${chave === ativa ? 'ativa' : ''}">${texto}</button>`
  ).join('')}</div>`;
}

let temporizadorMensagem;

function avisar(texto, falhou = false) {
  const caixa = document.getElementById('mensagem');
  caixa.textContent = texto;
  caixa.classList.toggle('falha', falhou);

  caixa.hidePopover?.();
  caixa.showPopover?.();

  clearTimeout(temporizadorMensagem);
  temporizadorMensagem = setTimeout(() => caixa.hidePopover?.(), 4000);
}

function ligarCliques(area, acoes, trocarAba) {
  area.onclick = async evento => {
    const aba = evento.target.closest('[data-aba]');
    if (aba) return trocarAba(aba.dataset.aba);

    const alvo = evento.target.closest('[data-acao]');
    if (!alvo || !acoes[alvo.dataset.acao]) return;

    try {
      await acoes[alvo.dataset.acao](Number(alvo.dataset.id));
    } catch (erro) {
      avisar(erro.message, true);
    }
  };
}

function aoFiltrar(formulario, funcao) {
  const executar = () => funcao().catch(erro => avisar(erro.message, true));
  formulario.oninput = executar;
  formulario.onsubmit = evento => { evento.preventDefault(); executar(); };
}

function campoHTML(campo, valor) {
  const obrigatorio = campo.obrigatorio === false ? '' : 'required';
  const extras = `name="${campo.nome}" ${obrigatorio} ${campo.atributos || ''}`;
  let controle;

  if (campo.tipo === 'select') {
    controle = `<select ${extras}>${opcoesHTML(campo.opcoes, valor, 'Selecione...')}</select>`;
  } else if (campo.tipo === 'textarea') {
    controle = `<textarea rows="3" ${extras}>${esc(valor)}</textarea>`;
  } else {
    controle = `<input type="${campo.tipo || 'text'}" value="${esc(valor)}" ${extras}>`;
  }

  return `<label class="${campo.largo ? 'largo' : ''}">${campo.rotulo} ${controle}</label>`;
}

function abrirFormulario({ titulo, campos = [], valores = {}, extra = '', textoBotao = 'Salvar', aoAbrir, aoSalvar }) {
  const janela = document.getElementById('janela');

  janela.innerHTML = `
    <form>
      <h2>${esc(titulo)}</h2>
      <div class="campos">${campos.map(c => campoHTML(c, valores[c.nome])).join('')}</div>
      ${extra}
      <p class="erro" hidden></p>
      <div class="acoes">
        <button type="button" class="botao claro" data-fechar>Voltar</button>
        <button type="submit" class="botao">${textoBotao}</button>
      </div>
    </form>`;

  const formulario = janela.querySelector('form');
  const caixaErro = janela.querySelector('.erro');
  const botaoSalvar = janela.querySelector('[type="submit"]');

  janela.querySelector('[data-fechar]').onclick = () => janela.close();

  formulario.querySelectorAll('[name="cpf"]').forEach(campo => {
    campo.oninput = () => { campo.value = mascaraCPF(campo.value); };
  });

  formulario.onsubmit = async evento => {
    evento.preventDefault();

    const dados = Object.fromEntries(new FormData(formulario));
    Object.keys(dados).forEach(chave => { dados[chave] = dados[chave].trim(); });

    caixaErro.hidden = true;
    botaoSalvar.disabled = true;

    try {
      await aoSalvar(dados, formulario);
      janela.close();
    } catch (erro) {
      caixaErro.textContent = erro.message;
      caixaErro.hidden = false;
    } finally {
      botaoSalvar.disabled = false;
    }
  };

  janela.showModal();
  if (aoAbrir) aoAbrir(formulario);
}