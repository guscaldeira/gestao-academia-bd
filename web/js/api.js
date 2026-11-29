const URL_API = '/api';

const Api = {
  get(caminho, filtros) {
    return Api.enviar('GET', caminho + Api.montarFiltros(filtros));
  },

  post(caminho, dados = {}) {
    return Api.enviar('POST', caminho, dados);
  },

  put(caminho, dados) {
    return Api.enviar('PUT', caminho, dados);
  },

  excluir(caminho) {
    return Api.enviar('DELETE', caminho);
  },

  montarFiltros(filtros = {}) {
    const parametros = new URLSearchParams();

    Object.entries(filtros).forEach(([nome, valor]) => {
      if (valor !== '' && valor !== null && valor !== undefined) {
        parametros.set(nome, valor);
      }
    });

    const texto = parametros.toString();
    return texto ? '?' + texto : '';
  },

  async enviar(metodo, url, dados) {
    let resposta;
    try {
      resposta = await fetch(URL_API + url, {
        method: metodo,
        headers: { 'Content-Type': 'application/json; charset=utf-8' },
        body: dados ? JSON.stringify(dados) : undefined
      });
    } catch {
      throw new Error('Não foi possível conectar ao servidor.');
    }

    const texto = await resposta.text();
    let corpo = null;

    try {
      corpo = texto ? JSON.parse(texto) : null;
    } catch {
      throw new Error(`O servidor devolveu uma resposta inválida (código ${resposta.status}).`);
    }

    if (!resposta.ok) {
      throw new Error(corpo?.erro || `Erro ${resposta.status} no servidor.`);
    }

    return corpo;
  }
};