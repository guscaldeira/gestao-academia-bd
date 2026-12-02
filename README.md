# Sistema de Gestão de Academia

Trabalho acadêmico da disciplina de Banco de Dados I (2ª atividade avaliativa da 2ª unidade).

Sistema básico de gestão de academia ou estúdio fitness, com banco de dados em PostgreSQL e aplicação desenvolvida exclusivamente em Java (JDBC, sem frameworks) e HTML, CSS e JavaScript no front-end.

O sistema controla planos, matrículas e renovações, check-ins de alunos, pagamentos de mensalidades, aulas e modalidades (com inscrição de alunos), fichas de treino com exercícios, séries e carga, além do acompanhamento completo de cada aluno.

---

## Sumário

1. [Equipe e funções](#1-equipe-e-funções)
2. [Tecnologias utilizadas](#2-tecnologias-utilizadas)
3. [Estrutura do repositório](#3-estrutura-do-repositório)
4. [Como executar o projeto (passo a passo)](#4-como-executar-o-projeto-passo-a-passo)
5. [Funcionalidades do sistema](#5-funcionalidades-do-sistema)
6. [Modelo de dados](#6-modelo-de-dados)
7. [Scripts SQL (DDL, DML e DQL)](#7-scripts-sql-ddl-dml-e-dql)
8. [Arquitetura do backend](#8-arquitetura-do-backend)
9. [Rotas da API](#9-rotas-da-api)
10. [Regras de negócio](#10-regras-de-negócio)
11. [Roteiro sugerido para a apresentação](#11-roteiro-sugerido-para-a-apresentação)
12. [Solução de problemas](#12-solução-de-problemas)
13. [Decisões de projeto e limitações](#13-decisões-de-projeto-e-limitações)

---

## 1. Equipe e funções

| Função | Integrante | Responsabilidade |
|---|---|---|
| 1 | Robert Lima | Histórias de usuário e documentação |
| 2 | Murilo Santana | Modelagem de dados (diagrama e normalização até a 3FN) |
| 3 | Guilherme Galvão | Banco de dados: scripts DDL, DML e DQL |
| 4 | Gustavo Caldeira | Backend em Java (JDBC, regras de negócio e API) |
| 5 | Breno Alves | Front-end (HTML, CSS e JavaScript) e integração |

---

## 2. Tecnologias utilizadas

| Camada | Tecnologia |
|---|---|
| Banco de dados | PostgreSQL |
| Backend | Java 17 ou superior, JDBC, servidor HTTP do próprio JDK (`com.sun.net.httpserver`) |
| Driver JDBC | PostgreSQL JDBC 42.7.2 (arquivo `lib/postgresql-42.7.2.jar`, já incluído no repositório) |
| Front-end | HTML, CSS e JavaScript puros (sem frameworks e sem bibliotecas externas) |

O projeto não usa Spring, Maven, Gradle nem nenhuma biblioteca de terceiros além do driver do PostgreSQL. A comunicação entre o front-end e o backend é feita por requisições HTTP com troca de dados em JSON.

---

## 3. Estrutura do repositório

```
gestao-academia-bd/
├── .vscode/
│   └── settings.json              configuração do VS Code para o projeto Java
├── docs/
│   ├── (PDF das histórias de usuário)
│   └── diagrama-modelo.png        diagrama do modelo de dados
├── lib/
│   └── postgresql-42.7.2.jar      driver JDBC do PostgreSQL
├── sql/
│   ├── ddl.sql                    criação das tabelas, restrições e índices
│   ├── dml.sql                    dados de teste
│   └── dql.sql                    consultas do sistema
├── src/
│   └── academia/
│       ├── Main.java              ponto de partida: liga o sistema
│       ├── api/                   rotas HTTP (ligam o front-end aos DAOs)
│       ├── dao/                   acesso ao banco via JDBC e regras de negócio
│       ├── infra/                 conexão, JSON, servidor HTTP e utilitários
│       └── model/                 records que representam os dados
├── web/
│   ├── index.html
│   ├── style.css
│   └── js/                        scripts do front-end (uma página por arquivo)
├── compilar.bat                   apenas compila (Windows)
├── compilar.sh                    apenas compila (Linux e Mac)
├── executar.bat                   compila e liga o sistema (Windows)
├── executar.sh                    compila e liga o sistema (Linux e Mac)
├── config.example.properties      modelo do arquivo de configuração
└── README.md
```

O arquivo `config.properties` (com a senha do banco de cada integrante) não é versionado: ele é criado localmente a partir do `config.example.properties` e está listado no `.gitignore`.

---

## 4. Como executar o projeto (passo a passo)

### 4.1 Requisitos

| Item | Versão | Observação |
|---|---|---|
| JDK (Java Development Kit) | 17 ou superior | É necessário o JDK completo, não apenas o JRE, pois o projeto é compilado na máquina |
| PostgreSQL | 14 ou superior | O projeto foi testado com a versão 16 |
| Navegador | Qualquer versão atual | Chrome, Edge ou Firefox |
| Git | Qualquer versão | Para clonar o repositório |

Para conferir se o Java está instalado e no PATH, abra um terminal e execute:

```
java -version
javac -version
```

Os dois comandos devem mostrar a versão 17 ou superior. Se `javac` não for reconhecido, instale o JDK (por exemplo, o Temurin, em adoptium.net) e marque a opção de adicionar ao PATH durante a instalação.

### 4.2 Passo 1: obter o projeto

```
git clone https://github.com/guscaldeira/gestao-academia-bd
cd gestao-academia-bd
```

Se o projeto foi recebido em um arquivo ZIP, basta extraí-lo e abrir um terminal dentro da pasta extraída.

### 4.3 Passo 2: criar o banco de dados

O sistema usa um banco chamado `academia`. Existem duas formas de criá-lo e de executar os scripts.

**Opção A: pelo pgAdmin (interface gráfica)**

1. Abra o pgAdmin e conecte-se ao servidor PostgreSQL local.
2. Clique com o botão direito em **Databases**, escolha **Create** e depois **Database**.
3. No campo **Database**, digite `academia` e salve.
4. Clique com o botão direito no banco `academia` e abra a **Query Tool**.
5. Abra o arquivo `sql/ddl.sql` (ícone de pasta da Query Tool), execute com **F5** e aguarde a mensagem de sucesso.
6. Repita o processo com o arquivo `sql/dml.sql`.

O arquivo `sql/dql.sql` não precisa ser executado agora: ele contém consultas para serem rodadas uma a uma (veja a seção 7).

**Opção B: pelo terminal (psql)**

```
psql -U postgres -c "CREATE DATABASE academia;"
psql -U postgres -d academia -f sql/ddl.sql
psql -U postgres -d academia -f sql/dml.sql
```

O `psql` pedirá a senha do usuário `postgres` a cada comando. Se o comando `psql` não for reconhecido no Windows, use o caminho completo (por exemplo, `C:\Program Files\PostgreSQL\16\bin\psql.exe`) ou abra o "SQL Shell (psql)" instalado junto com o PostgreSQL.

Observações importantes:

- A ordem é sempre **DDL primeiro, depois DML**.
- Os dois scripts podem ser executados várias vezes. O DDL apaga as tabelas antes de recriá-las, e o DML limpa as tabelas e insere os dados novamente.
- Os scripts devem ser executados inteiros, e não apenas um trecho, porque o DML usa uma tabela temporária no início.
- Os arquivos estão em UTF-8. Se aparecerem caracteres estranhos nos acentos, salve os arquivos como UTF-8.

### 4.4 Passo 3: configurar a conexão com o banco

Na pasta raiz do projeto, crie o arquivo `config.properties` a partir do modelo.

Windows (PowerShell ou Prompt de Comando):

```
copy config.example.properties config.properties
```

Linux ou Mac:

```
cp config.example.properties config.properties
```

Abra o `config.properties` e ajuste a senha do seu PostgreSQL:

```
banco.url=jdbc:postgresql://localhost:5432/academia
banco.usuario=postgres
banco.senha=SUA_SENHA_AQUI
servidor.porta=8080
```

| Chave | Significado | Valor padrão |
|---|---|---|
| `banco.url` | Endereço do banco | `jdbc:postgresql://localhost:5432/academia` |
| `banco.usuario` | Usuário do PostgreSQL | `postgres` |
| `banco.senha` | Senha do PostgreSQL | `postgres` |
| `servidor.porta` | Porta em que o sistema será aberto | `8080` |

O arquivo deve ficar **na pasta raiz** do projeto, ao lado de `src`, `web` e `sql`, e nunca deve ser enviado ao GitHub.

### 4.5 Passo 4: compilar e ligar o sistema

Na pasta raiz do projeto, execute:

Windows:

```
.\executar.bat
```

Linux ou Mac:

```
chmod +x executar.sh
./executar.sh
```

O script compila todos os arquivos Java (a saída vai para a pasta `out/`) e liga o sistema. Se tudo estiver correto, aparecerão estas duas mensagens:

```
Banco de dados conectado: jdbc:postgresql://localhost:5432/academia
Sistema no ar: http://localhost:8080
```

O terminal fica ocupado enquanto o sistema está rodando. Isso é normal e não deve ser fechado. Para abrir outro terminal no VS Code, use o ícone de **+** no painel do terminal.

Para apenas conferir se o código compila, sem ligar o sistema, use `compilar.bat` (ou `compilar.sh`). O resultado esperado é a mensagem "Compilou sem erros.".

### 4.6 Passo 5: abrir no navegador

Acesse **http://localhost:8080**.

O menu lateral dá acesso a todas as telas. Como o `dml.sql` já inseriu dados de teste, as listas aparecem preenchidas.

### 4.7 Passo 6: parar o sistema

No terminal onde o sistema está rodando, pressione `Ctrl+C`. No Windows, o terminal pergunta "Deseja finalizar o arquivo em lotes (S/N)?"; responda `S`.

### 4.8 Execução manual (sem os scripts)

Quem preferir compilar e executar manualmente, a partir da pasta raiz do projeto:

Windows (PowerShell):

```
mkdir out
javac -encoding UTF-8 -cp "lib/*" -d out (Get-ChildItem -Recurse src -Filter *.java).FullName
java -cp "out;lib/*;." academia.Main
```

Linux ou Mac:

```
mkdir -p out
javac -encoding UTF-8 -cp "lib/*" -d out $(find src -name "*.java")
java -cp "out:lib/*:." academia.Main
```

O `.` no final do classpath é necessário para que o sistema encontre o arquivo `config.properties` na pasta raiz. A opção `-encoding UTF-8` evita erros com acentos durante a compilação.

### 4.9 Uso pelo VS Code

O repositório inclui a pasta `.vscode/settings.json`, que informa ao VS Code onde está o código (`src`), onde fica a saída da compilação (`out`) e onde está o driver (`lib`). Isso evita o erro "The declared package does not match the expected package" no editor.

Para rodar o sistema, prefira os scripts `executar.bat` ou `executar.sh` pelo terminal do VS Code. Se o sistema for iniciado pelo botão Run do editor, o arquivo `config.properties` pode não ser encontrado e valerão os valores padrão (senha `postgres`), o que causa erro de conexão caso a senha seja outra.

---

## 5. Funcionalidades do sistema

O sistema atende os itens exigidos no enunciado e as histórias de usuário (30 histórias, documentadas no PDF da pasta `docs`).

| Tela | O que permite fazer |
|---|---|
| Alunos | Listar, buscar por nome ou CPF, cadastrar, editar, inativar e reativar alunos. Mostra a situação da matrícula (ativa, vencida, cancelada, futura ou sem matrícula). |
| Equipe | Cadastrar, editar, listar e inativar atendentes (recepção) e instrutores. |
| Planos | Cadastrar planos, ativar e desativar, e consultar os planos ativos com seus valores. |
| Matrículas | Listar as matrículas e renovações do mês, listar por aluno, matricular, renovar e cancelar. |
| Check-ins | Registrar a entrada de um aluno e consultar os check-ins por data ou por aluno. |
| Pagamentos | Registrar mensalidades, consultar o histórico e listar as mensalidades pendentes do mês. |
| Aulas e modalidades | Cadastrar modalidades e aulas, consultar a grade, inscrever e cancelar a inscrição de alunos, e ver os inscritos de cada aula. |
| Fichas e exercícios | Cadastrar exercícios, montar fichas de treino (exercícios, séries, repetições e carga) e atualizar a ficha vigente. |
| Acompanhamento | Reúne em uma única tela a ficha de treino vigente, o histórico de planos contratados, os pagamentos e as presenças de um aluno. |

Correspondência com o enunciado:

| Exigência do enunciado | Onde está |
|---|---|
| Planos ativos e check-ins registrados | Telas Planos e Check-ins |
| Alunos, atendentes/recepção e instrutores cadastrados | Telas Alunos e Equipe |
| Acompanhamento do aluno: ficha vigente com exercícios, séries e carga | Tela Acompanhamento e tela Fichas e exercícios |
| Acompanhamento do aluno: histórico de planos e pagamentos | Tela Acompanhamento |
| Matrículas ou renovações feitas no mês | Tela Matrículas, aba do mês |

---

## 6. Modelo de dados

O diagrama completo está em `docs/diagrama-modelo.png`. O modelo físico tem 13 tabelas, normalizadas até a terceira forma normal (3FN).

| Tabela | Descrição |
|---|---|
| `aluno` | Alunos cadastrados (CPF único, indicador de ativo) |
| `atendente` | Atendentes da recepção (CPF único, turno) |
| `instrutor` | Instrutores (CPF e CREF únicos, especialidade) |
| `plano` | Planos oferecidos (valor mensal, duração em meses, indicador de ativo) |
| `matricula` | Matrículas e renovações de um aluno em um plano (datas de registro, início, fim e cancelamento, e tipo NOVA ou RENOVACAO) |
| `pagamento` | Mensalidades pagas, ligadas a uma matrícula (valor, data, forma e mês de referência) |
| `checkin` | Entradas dos alunos, com data e hora e o atendente que registrou |
| `modalidade` | Modalidades de aula (nome único) |
| `aula` | Aulas da grade (modalidade, instrutor, dia da semana, horário e capacidade) |
| `inscricao_aula` | Inscrição de um aluno em uma aula (tabela de ligação entre aluno e aula) |
| `exercicio` | Exercícios disponíveis para as fichas (nome único, grupo muscular) |
| `ficha_treino` | Ficha de treino de um aluno, elaborada por um instrutor, com período de validade |
| `item_ficha` | Exercícios de uma ficha, com séries, repetições e carga |

Relacionamentos principais:

- Um aluno possui várias matrículas, check-ins, fichas de treino e inscrições em aulas.
- Um plano define várias matrículas, e uma matrícula gera vários pagamentos.
- Um atendente registra vários check-ins.
- Um instrutor elabora várias fichas e ministra várias aulas; uma modalidade categoriza várias aulas.
- Uma ficha contém vários itens, e um exercício compõe vários itens (relação muitos para muitos entre ficha e exercício, resolvida por `item_ficha`).
- Alunos e aulas se relacionam por `inscricao_aula` (muitos para muitos).

Informações calculadas que **não** são armazenadas (para evitar redundância e respeitar a 3FN):

- **Situação da matrícula** (ativa, vencida, cancelada ou futura): calculada a partir de `data_inicio`, `data_fim` e `data_cancelamento`.
- **Ficha vigente**: é a ficha cuja validade inclui a data de hoje (`data_inicio <= hoje <= data_validade`).
- **Vagas livres de uma aula**: capacidade menos a quantidade de inscrições.

---

## 7. Scripts SQL (DDL, DML e DQL)

### 7.1 DDL (`sql/ddl.sql`)

Cria todos os objetos do banco: 13 tabelas, chaves primárias (`GENERATED ALWAYS AS IDENTITY`), chaves estrangeiras, restrições `UNIQUE` e `CHECK`, e índices nas colunas mais consultadas.

- O script começa com `DROP TABLE IF EXISTS ... CASCADE`, então pode ser executado mais de uma vez.
- O banco `academia` deve ser criado antes (o script não executa o `CREATE DATABASE`).
- Valores aceitos nos campos de texto controlado (restrições `CHECK`):

| Campo | Valores aceitos |
|---|---|
| `matricula.tipo` | `NOVA`, `RENOVACAO` |
| `aula.dia_semana` | `SEGUNDA`, `TERCA`, `QUARTA`, `QUINTA`, `SEXTA`, `SABADO`, `DOMINGO` |
| `pagamento.forma_pagamento` | `PIX`, `CARTAO_CREDITO`, `CARTAO_DEBITO`, `DINHEIRO`, `BOLETO` |
| `pagamento.mes_referencia` | Formato `AAAA-MM` (exemplo: `2026-11`) |

Outras restrições relevantes: valor do plano e do pagamento maiores que zero, capacidade da aula maior que zero, validade da ficha não anterior ao início, instrutor sem duas aulas no mesmo dia e horário, aluno sem inscrição repetida na mesma aula e exercício sem repetição na mesma ficha.

### 7.2 DML (`sql/dml.sql`)

Limpa as tabelas (`TRUNCATE ... RESTART IDENTITY`) e insere os dados de teste. As datas de matrículas, fichas, check-ins e pagamentos são **relativas à data de hoje**, o que garante que a matrícula "ativa" e a ficha "vigente" continuem válidas no dia da apresentação, sem editar o script.

Cenários cobertos pelos dados de teste:

- Plano inativo (Promocional), que não aparece na lista de planos ativos.
- Aluno inativo (Diego), atendente inativo (Rafael Costa) e instrutor inativo (Bruno Lima).
- Matrículas em meses diferentes, com os tipos NOVA e RENOVACAO.
- Aluno com histórico de vários planos (João: uma matrícula nova e duas renovações).
- Matrícula vencida (Felipe e Diego) e matrícula cancelada (Carla).
- Ficha vigente e ficha antiga (vencida) do mesmo aluno (João).
- Mensalidade pendente no mês atual (Marcos).
- Aula lotada (Pilates, com 2 vagas e 2 inscritos).
- Alunos sem nenhum check-in (Carla e Diego).

Mapa dos identificadores gerados:

| Tabela | Identificadores |
|---|---|
| Alunos | 1 João, 2 Ana, 3 Marcos, 4 Beatriz, 5 Felipe, 6 Carla, 7 Diego |
| Atendentes | 1 Carlos, 2 Mariana, 3 Rafael (inativo) |
| Instrutores | 1 Pedro, 2 Lucas, 3 Camila, 4 Bruno (inativo) |
| Planos | 1 Básico, 2 Premium, 3 Trimestral, 4 Anual, 5 Promocional (inativo) |

Dica: antes da apresentação, execute o `dml.sql` novamente para que todos os cenários voltem ao estado planejado (por exemplo, a Carla com a matrícula cancelada).

### 7.3 DQL (`sql/dql.sql`)

Contém 16 consultas independentes. Para usá-las, abra o arquivo na Query Tool do pgAdmin, selecione uma consulta e execute (F5). Onde aparece o comentário `-- troque ...`, basta alterar o valor (id do aluno, id da aula, mês etc.).

| Consulta | Descrição |
|---|---|
| 1 | Planos ativos |
| 2.1, 2.2, 2.3 | Check-ins: todos, por aluno e por data |
| 3.1, 3.2, 3.3 | Alunos (com situação da matrícula), atendentes e instrutores |
| 4 | Ficha de treino vigente de um aluno, com exercícios, séries, repetições e carga |
| 5.1, 5.2, 5.3 | Histórico de planos contratados, pagamentos e total pago de um aluno |
| 6.1, 6.2 | Matrículas e renovações do mês, e o resumo (novas e renovações) |
| 7 | Mensalidades pendentes do mês |
| 8.1, 8.2 | Grade de aulas com vagas livres, e alunos inscritos em uma aula |

---

## 8. Arquitetura do backend

O backend é organizado em camadas, dentro de `src/academia/`:

| Pacote | Função |
|---|---|
| `Main` | Lê a configuração, testa a conexão com o banco, registra as rotas e liga o servidor. |
| `api` | Rotas HTTP. Cada classe liga um conjunto de endereços aos métodos dos DAOs. |
| `dao` | Acesso ao banco via JDBC (consultas e comandos SQL) e aplicação das regras de negócio. |
| `model` | `records` Java que representam os dados enviados ao front-end (um por resposta). |
| `infra` | Código de apoio: conexão (`Banco`), configuração (`Config`), JSON (`Json`), corpo e filtros da requisição (`Corpo` e `Requisicao`), servidor HTTP (`Servidor`), mensagens de erro (`ErroNegocio` e `TradutorErros`) e validações (`Validacao` e `Formato`). |

Fluxo de uma requisição:

1. O navegador chama um endereço `/api/...` (por exemplo, `POST /api/matriculas`).
2. O `Servidor` encontra a rota correspondente e entrega os dados à classe de `api`.
3. A rota chama o método do `dao`, que valida as regras e executa o SQL com `PreparedStatement`.
4. O resultado volta como JSON. Se uma regra for violada, o usuário recebe uma mensagem clara em português (por exemplo, "O aluno não possui matrícula ativa. Entrada bloqueada.").

Pontos técnicos:

- Todas as consultas usam `PreparedStatement`, evitando SQL injection.
- Operações que envolvem mais de um comando (matricular, renovar, inscrever em aula, montar ficha) rodam em uma transação, com bloqueio de linha para evitar condições de corrida (por exemplo, duas matrículas simultâneas do mesmo aluno).
- Erros do PostgreSQL (CPF duplicado, restrições `CHECK`, chaves estrangeiras) são traduzidos para mensagens amigáveis.
- As regras são verificadas com o método `ErroNegocio.exigir(condição, mensagem)`, que concentra o tratamento de erros em um só ponto.
- O servidor entrega os arquivos da pasta `web` e bloqueia o acesso a arquivos fora dela.

---

## 9. Rotas da API

Todas as rotas começam com `/api`. As respostas são em JSON; em caso de erro, o corpo é `{"erro": "mensagem"}` com o código HTTP correspondente (400 para dado inválido, 404 para registro não encontrado, 409 para conflito).

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/alunos?status=&busca=` | Lista alunos (status: ativos, inativos ou todos) |
| POST | `/api/alunos` | Cadastra aluno |
| PUT | `/api/alunos/{id}` | Edita aluno |
| PUT | `/api/alunos/{id}/situacao` | Inativa ou reativa aluno |
| GET, POST | `/api/atendentes` | Lista e cadastra atendentes |
| PUT | `/api/atendentes/{id}` e `/api/atendentes/{id}/situacao` | Edita e altera a situação |
| GET, POST | `/api/instrutores` | Lista e cadastra instrutores |
| PUT | `/api/instrutores/{id}` e `/api/instrutores/{id}/situacao` | Edita e altera a situação |
| GET, POST | `/api/planos` | Lista e cadastra planos |
| PUT | `/api/planos/{id}/situacao` | Ativa ou desativa plano |
| GET | `/api/matriculas?mes=&ano=` ou `?id_aluno=` | Lista matrículas do mês, de um aluno ou todas |
| POST | `/api/matriculas` | Nova matrícula |
| POST | `/api/matriculas/{id}/renovar` | Renova matrícula |
| POST | `/api/matriculas/{id}/cancelar` | Cancela matrícula |
| GET | `/api/checkins?data=&id_aluno=` | Lista check-ins |
| POST | `/api/checkins` | Registra check-in |
| GET | `/api/pagamentos?id_aluno=` | Lista pagamentos |
| GET | `/api/pagamentos/pendentes?mes=&ano=` | Mensalidades pendentes do mês |
| POST | `/api/pagamentos` | Registra pagamento |
| GET, POST | `/api/modalidades` | Lista e cadastra modalidades |
| GET, POST | `/api/aulas` | Lista a grade e cadastra aula |
| GET | `/api/aulas/{id}/inscritos` | Lista os inscritos de uma aula |
| POST | `/api/aulas/{id}/inscritos` | Inscreve um aluno na aula |
| DELETE | `/api/inscricoes/{id}` | Cancela uma inscrição |
| GET, POST | `/api/fichas?id_aluno=` | Lista (de todos ou de um aluno) e cria fichas de treino |
| PUT | `/api/fichas/{id}` | Atualiza os exercícios da ficha vigente |
| GET, POST | `/api/exercicios` | Lista e cadastra exercícios |

---

## 10. Regras de negócio

**Alunos, atendentes e instrutores**

- CPF único e no formato `000.000.000-00`; CREF único para instrutores.
- Inativar não apaga nada: o histórico continua consultável. Registros inativos não aparecem nas listas de ativos e não podem ser usados em novas operações.

**Planos**

- O valor mensal deve ser maior que zero e a duração, de pelo menos 1 mês. O plano nasce ativo.
- Plano desativado não aceita novas matrículas, mas mantém as matrículas antigas.

**Matrículas e renovações**

- Só aluno ativo e plano ativo podem ser matriculados.
- A data de fim é calculada pela duração do plano (início mais a duração em meses, menos um dia).
- O aluno não pode ter duas matrículas cobrindo o mesmo período.
- A renovação cria uma nova matrícula do tipo RENOVACAO, com início no dia seguinte ao fim da anterior (ou depois, se a anterior já venceu). Cada matrícula só pode ser renovada uma vez, e matrícula cancelada não pode ser renovada.
- Cancelar registra a data do cancelamento e mantém o histórico e os pagamentos já registrados.
- A lista "do mês" considera a data de registro da matrícula.

**Check-ins**

- A entrada só é liberada para aluno ativo, com matrícula ativa, e registrada por atendente ativo. Caso contrário, é bloqueada com mensagem clara.

**Pagamentos**

- Valor maior que zero, data não futura e forma de pagamento válida.
- A matrícula não pode estar cancelada.
- O mês de referência deve estar dentro da vigência da matrícula e só pode haver um pagamento por matrícula em cada mês.
- A lista de pendentes mostra as matrículas ativas que ainda não pagaram o mês escolhido.

**Aulas e inscrições**

- A aula exige instrutor ativo, capacidade maior que zero e instrutor sem outra aula no mesmo dia e horário.
- A inscrição exige aluno ativo com matrícula ativa, sem inscrição repetida e sem ultrapassar a capacidade da aula.

**Fichas de treino**

- Exigem aluno e instrutor ativos, validade não anterior ao início e pelo menos um exercício, sem repetir o mesmo exercício.
- O aluno não pode ter duas fichas com períodos sobrepostos (só uma ficha vigente por vez).
- Apenas a ficha vigente pode ser atualizada; as antigas ficam no histórico.
- A carga, quando informada, deve estar entre 0 e 9999,99 kg.

---

## 11. Roteiro sugerido para a apresentação

Antes de começar, execute o `dml.sql` novamente para restaurar todos os cenários, ligue o sistema e abra `http://localhost:8080`.

1. **Banco de dados:** mostrar o diagrama (`docs/diagrama-modelo.png`) e executar algumas consultas do `dql.sql` na Query Tool (planos ativos, check-ins, ficha vigente, matrículas do mês).
2. **Cadastros:** abrir a tela Alunos, buscar por nome, cadastrar um aluno novo e mostrar as telas Equipe e Planos.
3. **Matrícula:** matricular o aluno recém-cadastrado, mostrar a mensagem de sobreposição ao tentar matricular o João, renovar e cancelar.
4. **Check-in:** registrar a entrada do João (liberada) e da Carla (bloqueada, matrícula cancelada).
5. **Pagamentos:** mostrar a mensalidade pendente do Marcos, registrar o pagamento e tentar registrar de novo para mostrar a mensagem de duplicado.
6. **Aulas:** mostrar a grade, inscrever e cancelar uma inscrição, e a aula lotada (Pilates).
7. **Fichas:** criar uma ficha para o Felipe, mostrar a recusa de ficha sobreposta e atualizar os exercícios.
8. **Acompanhamento:** escolher o João e mostrar ficha vigente, histórico de planos, pagamentos e presenças em uma única tela.
9. **Matrículas do mês:** mostrar a aba "Matrículas e renovações do mês" na tela Matrículas.

---

## 12. Solução de problemas

| Problema | Causa provável | Solução |
|---|---|---|
| `'javac' não é reconhecido` | JDK não instalado ou fora do PATH | Instalar o JDK 17 ou superior e reabrir o terminal; conferir com `javac -version` |
| "Não foi possível conectar ao banco de dados" | PostgreSQL desligado, senha errada ou banco inexistente | Conferir se o PostgreSQL está ligado, se o banco `academia` existe com o DDL executado e a senha no `config.properties` |
| `password authentication failed` | Senha do `config.properties` diferente da senha do PostgreSQL | Ajustar `banco.senha` |
| "Address already in use" (porta 8080 ocupada) | Outro programa (ou o próprio sistema ligado duas vezes) usa a porta | Encerrar o outro programa ou mudar `servidor.porta` no `config.properties` |
| "Pasta das páginas não encontrada" | O sistema foi executado fora da pasta raiz | Abrir o terminal na pasta que contém `src`, `web` e `sql` |
| Telas sem dados ou com erro de banco | DDL ou DML não executados | Executar `sql/ddl.sql` e depois `sql/dml.sql` |
| Acentos com caracteres estranhos | Arquivo salvo em outra codificação | Salvar os arquivos como UTF-8 |
| VS Code: "declared package does not match the expected package" | O editor não reconhece `src` como raiz do código | Conferir se existe `.vscode/settings.json` e executar "Java: Clean Java Language Server Workspace" |
| O sistema não lê o `config.properties` | Arquivo fora da pasta raiz, ou sistema iniciado pelo botão Run do VS Code | Colocar o arquivo na pasta raiz e iniciar pelo `executar.bat` ou `executar.sh` |
| Alterei o código e a tela não mudou | O sistema continua rodando com a versão antiga | Parar com `Ctrl+C` e executar novamente; para mudanças só em `web`, basta recarregar a página com `Ctrl+F5` |
| Check-in da Carla bloqueado | A matrícula dela está cancelada nos dados de teste | É o comportamento esperado; execute o `dml.sql` para restaurar o cenário original |

---

## 13. Decisões de projeto e limitações

- **Sem frameworks:** o trabalho exige apenas Java com JDBC e HTML, CSS e JavaScript. Por isso o servidor HTTP usado é o do próprio JDK e o JSON é tratado por código próprio. Uma versão com frameworks (por exemplo, Spring Boot) pode ser feita em um projeto separado.
- **Autenticação:** o sistema não possui login de usuários; as telas destinadas ao aluno são consultas feitas dentro do próprio sistema.
- **CPF:** é validado apenas quanto ao formato, sem conferir os dígitos verificadores, pois os dados de teste usam CPFs fictícios.
- **Data de fim da matrícula:** é armazenada, embora possa ser calculada a partir do plano, porque faz parte do contrato do aluno: se um plano tiver a duração alterada no futuro, as matrículas já existentes não podem mudar.
- **Situação e vigência calculadas:** a situação da matrícula e a ficha vigente não são colunas, e sim resultados calculados, para evitar dados desatualizados.
- **Regras que o banco não garante sozinho** (sem sobreposição de matrículas e de fichas, capacidade da aula e check-in apenas com matrícula ativa) são aplicadas no backend, dentro de transações com bloqueio de linhas.
- **Equipe:** a tela de Equipe permite inativar atendentes e instrutores, mas não reativá-los. A rota da API aceita a reativação (`PUT /api/atendentes/{id}/situacao` com `{"ativo": true}`), então a limitação é apenas do front-end.
- **Datas do `dml.sql`:** são relativas ao dia da execução. Para que os cenários dos dados de teste fiquem como descritos neste documento, o script deve ser executado no dia em que o sistema for usado ou apresentado.

---

Trabalho desenvolvido por Robert Lima, Murilo Santana, Guilherme Galvão, Gustavo Caldeira e Breno Alves.