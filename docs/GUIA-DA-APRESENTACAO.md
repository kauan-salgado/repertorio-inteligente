# Guia da apresentação — Repertório Inteligente

Este guia explica o projeto do jeito que ele vai ser apresentado: primeiro a ideia, depois as pastas,
depois o caminho que um clique faz dentro do programa e, por fim, cada classe e cada função.
No fim há as perguntas que o professor provavelmente vai fazer, com a resposta.

---

## 1. A ideia em uma frase

O músico cadastra as músicas do show (colando a cifra) e o programa monta a ordem do repertório,
escolhendo depois de cada música a próxima que **emenda melhor** nela: mesmo tom, mesma sequência
de acordes, mesmo ritmo, andamento parecido. E explica o motivo de cada escolha.

**Por que isso é útil:** em show de sertanejo as músicas vão "coladas" uma na outra (pot-pourri).
Se a próxima está no mesmo tom e na mesma roda de acordes, a banda passa de uma para a outra sem parar.

---

## 2. Roteiro sugerido (5 a 7 minutos)

1. **Abrir o site** (https://repertorio-inteligente.onrender.com) e mostrar o acervo com as músicas reais do show.
2. **Colar uma cifra** do Cifra Club no campo de cadastro, clicar em "Analisar": o programa acha o título,
   o artista, o tom e a sequência principal (ex.: `G D Em C` = graus `I V vi IV`). Salvar.
3. **Montar um repertório**: escolher a música de abertura e a quantidade. Mostrar os motivos
   ("mesmo tom (G)", "mesma sequência de acordes"...) e a pontuação.
4. **Baixar a folha do show** (.txt para imprimir ou .json com os dados).
5. **Abrir o VS Code** e mostrar as pastas (seção 3) e duas ou três classes: `Musica`, `AvaliadorDeCompatibilidade`
   e `MusicaRepositoryMySql` (o SQL de verdade).
6. **Mostrar os testes** rodando (`mvn test`: 49 testes passando).

---

## 3. As pastas

```
projeto-final-repertorio/
├── pom.xml                      ← "receita" do Maven: versão do Java e bibliotecas (JUnit, MySQL, Bootstrap)
├── abrir.sh                     ← liga o MySQL no Docker e abre o programa no Mac
├── Dockerfile / render.yaml     ← como o site é montado e publicado no Render
├── README.md                    ← documentação para quem baixar o projeto
├── banco/
│   ├── schema.sql               ← CREATE TABLE da tabela musicas
│   ├── exemplos.sql             ← 10 músicas de exemplo (inventadas, para testar)
│   └── repertorio-show-sertanejo.sql ← as músicas reais do show (INSERT INTO ...)
├── docs/                        ← imagem da tela e este guia
└── src/
    ├── main/
    │   ├── java/br/com/repertorio/   ← TODO o código Java (20 classes)
    │   └── resources/web/            ← a página: index.html, estilo.css, app.js
    └── test/java/br/com/repertorio/  ← os testes automáticos (JUnit)
```

**Regra do Maven:** código em `src/main/java`, testes em `src/test/java`, arquivos que não são Java
(HTML, CSS, JS) em `src/main/resources`. Quem segue essa regra não precisa configurar nada: o Maven já sabe onde procurar.

`br/com/repertorio` é o **pacote** (`package br.com.repertorio;`). A convenção é usar um domínio ao contrário
para o nome nunca bater com o de outro projeto.

---

## 4. As camadas (como o programa está dividido)

Pense num restaurante:

| Camada | No restaurante | Classes |
|---|---|---|
| **Tela** (front-end) | o salão e o cardápio | `index.html`, `estilo.css`, `app.js` |
| **Servidor** | o garçom: leva o pedido e traz o prato | `ServidorWeb` |
| **API** | o chefe que recebe a comanda e distribui | `ApiDoRepertorio` |
| **Regras do negócio** | os cozinheiros | `Harmonia`, `AvaliadorDeCompatibilidade`, `SugestorDeRepertorio`, `LeitorDeCifra`, `LeitorDePaginaDeCifra` |
| **Modelo** (os dados) | os ingredientes | `Musica`, `Tom`, `Acorde`, `Compatibilidade` |
| **Acesso ao banco** | a despensa | `MusicaRepository` (interface), `MusicaRepositoryMySql`, `MusicaRepositoryEmMemoria` |
| **Arquivos** | as anotações | `FolhaDoShow` (.txt), `CargaDeMusicas` (lê .sql), `ExportadorDeAcervo` (grava .sql) |
| **Início** | abrir o restaurante | `App` (o `main`) |

**Por que separar assim:** cada classe tem uma só responsabilidade. Se amanhã o banco mudar de MySQL
para outro, só a "despensa" muda; as regras de harmonia nem ficam sabendo.

---

## 5. O caminho de um clique

### "Montar repertório"

1. Em `app.js`, o formulário dispara `sugerirRepertorio(idDaAbertura)`, que faz
   `fetch('/api/repertorio?abertura=5&quantidade=10')`.
2. Em `ServidorWeb.rotear`, o `switch` vê o caminho `/api/repertorio` e chama `api.repertorio(5, 10)`.
3. `ApiDoRepertorio.repertorio` confere a quantidade (1 a 100), busca a música 5 no repositório e chama
   `SugestorDeRepertorio.sugerir(abertura, todasAsMusicas, 10)`.
4. O sugestor, para cada posição, pergunta ao `AvaliadorDeCompatibilidade` a nota de **cada** música que sobrou
   e fica com a maior.
5. A API transforma a lista em JSON (`Json.objeto`, `Json.lista`) e o servidor devolve com status 200.
6. `app.js` recebe o JSON e desenha a lista na tela com `mostrarNaFolha`.

### "Salvar música" (colar a cifra)

1. `app.js` → `salvarMusica()` → `POST /api/musicas` com os campos do formulário.
2. `ServidorWeb` confere que o envio veio do próprio site (`exigirMesmaOrigem`) e chama `api.cadastrar(campos)`.
3. `LeitorDePaginaDeCifra.ler` acha título, artista e tom na página colada; `LeitorDeCifra.extrairAcordes` tira os acordes.
4. `Harmonia.trechoPrincipal` acha os 4 acordes que mais se repetem (o "refrão harmônico").
5. Se já existe música com o mesmo título → **atualiza** (UPDATE). Senão → **salva** (INSERT).
6. Volta o JSON da música; `app.js` mostra o aviso (Toast do Bootstrap) e recarrega o acervo.

---

## 6. Cada classe e o que cada função faz

### Modelo (os dados)

**`Acorde`** — `record Acorde(int fundamental, boolean menor)`
- Guarda só o que importa para comparar: a nota (0 = Dó, 1 = Dó#, ... 11 = Si) e se é menor.
  `G7`, `G/B` e `G` viram o mesmo acorde.
- `ler("Am7")` → usa **expressão regular** para separar a letra (`A`), o acidente (`#`/`b`) e o resto (`m7`).
  Devolve `Optional.empty()` se a palavra não for acorde (é assim que a letra da música é descartada).
- `nome()` → o caminho de volta: 9 + menor vira `"Am"`.
- O construtor compacto recusa nota fora de 0..11 (validação).

**`Tom`** — `record Tom(int tonica, boolean menor)`
- `ler("Em")` reaproveita `Acorde.ler`.
- `tonicaDoMaiorRelativo()` → Em e G usam as mesmas notas; Em devolve Sol (4 + 3 semitons = 7).
- `distanciaNoCirculoDeQuintas(outro)` → 0 = mesmas notas, 1 = tom vizinho (ex.: G e D). Multiplica a tônica por 7
  (uma quinta) e usa o resto da divisão por 12 (`Math.floorMod`).

**`Musica`** — `record` com id, título, artista, tom, ritmo, bpm e a progressão (lista de acordes).
- O construtor valida: título e tom obrigatórios, bpm não negativo. Também tira espaços sobrando.
- `grausCanonicos()` → a sequência em graus, girada para uma forma padrão (ver `Harmonia`).
- `textoDaProgressao()` → `"G D Em C"`.
- `comId(n)` → devolve uma **cópia** com o id novo (record é imutável: não se altera, cria-se outro).

**`Compatibilidade`** — `record` com os pontos e a lista de motivos em texto.

### Regras do negócio

**`LeitorDeCifra`**
- `extrairAcordes(texto)` → percorre linha a linha; uma linha só conta se **todas** as palavras forem acordes.
  Assim a letra fica de fora e nunca é guardada.
- `normalizarEspacos` → texto copiado de site traz espaços "invisíveis" diferentes; troca todos por espaço comum.
- Ignora marcadores como `[Intro]` e as barras `|`.

**`LeitorDePaginaDeCifra`**
- `ler(textoColado)` → acha a linha `Tom: G`, pega o título e o artista do cabeçalho e os acordes depois dela.
- Se a página diz "forma dos acordes no tom de D" (capotraste), transpõe os acordes para o tom real.
- Devolve um `record Pagina(titulo, artista, tom, acordes)`.

**`Harmonia`** (só funções `static`: é uma "caixa de ferramentas")
- `transpor(acordes, semitons)` → sobe todos os acordes a mesma distância (G D Em C + 2 = A E F#m D).
- `graus(acordes, tom)` → converte acordes em graus do tom: em Sol, `G D Em C` vira `I V vi IV`.
  **É isso que permite comparar músicas em tons diferentes.**
- `formaCanonica(graus)` → `vi IV I V` e `I V vi IV` são a mesma roda começando em ponto diferente;
  testa todas as rotações e fica com a menor em ordem alfabética, para as duas ficarem iguais.
- `trechoPrincipal(acordes)` → conta (com um `Map`) cada trecho de 4 acordes seguidos e devolve o que mais se repete.
- `detectarTom(acordes)` → testa as 12 tônicas possíveis e dá 1 ponto para cada acorde que cabe no tom,
  mais um bônus se a música começa/termina nele. Fica com a maior pontuação. É um palpite; o músico pode corrigir.

**`AvaliadorDeCompatibilidade`** — a "nota" da emenda entre duas músicas
- Constantes com os pesos: mesma sequência **50**, mesmo tom **35**, tom relativo **30**, mesmo ritmo **30**,
  tom vizinho **15**, andamento parecido (até 10 bpm) **10**.
- `avaliar(atual, candidata)` → soma as quatro partes e junta os motivos em texto.
- Cada parte é uma função pequena: `pontosDaSequencia`, `pontosDoTom`, `pontosDoRitmo`, `pontosDoAndamento`.
- Os pesos são `static final` com nome: mudar a regra é mudar um número num lugar só.

**`SugestorDeRepertorio`**
- `sugerir(abertura, acervo, quantidade)` → começa pela abertura; enquanto faltar música, escolhe a melhor emenda
  para a última da lista, adiciona e tira das disponíveis. É um **algoritmo guloso**: sempre a melhor escolha do momento.
- `melhorEmenda(atual, candidatas)` → um `for` que guarda a de maior pontuação.
- `record Passo(musica, compatibilidade)` → cada posição da lista com o motivo.

### Acesso ao banco (o CRUD)

**`MusicaRepository`** — **interface**: diz *o que* dá para fazer, sem dizer *como*.
`salvar` (Create), `listar` e `buscarPorId` (Read), `atualizar` (Update), `excluir` (Delete).

**`MusicaRepositoryMySql`** — a implementação com banco de verdade (JDBC)
- Os comandos SQL ficam em constantes: `INSERT INTO musicas ...`, `SELECT ... ORDER BY titulo`,
  `UPDATE musicas SET ... WHERE id = ?`, `DELETE FROM musicas WHERE id = ?`.
- Usa `PreparedStatement` com `?`: o valor nunca é colado no texto do SQL, o que impede **SQL injection**.
- `try (Connection conexao = conectar(); ...)` → **try-with-resources**: fecha a conexão sozinho, mesmo se der erro.
- `lerMusica(ResultSet)` → converte uma linha da tabela em objeto `Musica`.
- Erro de banco vira `BancoIndisponivelException` (exceção criada no projeto), com mensagem amigável.

**`MusicaRepositoryEmMemoria`** — a mesma interface guardando num `LinkedHashMap` (usada no site online e nos testes).
- `synchronized` porque o site pode receber dois pedidos ao mesmo tempo.
- Ordena pelo título com `Collator` em português (assim "Ébrio" fica junto do "E").

**Por que duas implementações:** o resto do programa só conhece a interface (**polimorfismo**).
O `App` escolhe qual entregar: MySQL no computador, memória no Render (que não tem MySQL grátis).

### Arquivos

- **`CargaDeMusicas`** → lê os arquivos `.sql` da pasta `banco` (`INSERT INTO musicas (...) VALUES (...)`)
  e monta os objetos `Musica`. É como o site online começa já com as músicas do show.
- **`ExportadorDeAcervo`** → o contrário: pega as músicas do MySQL e escreve o `.sql`
  (aspas simples dentro do texto viram `''`, como o SQL exige). Comando: `./abrir.sh exportar`.
- **`FolhaDoShow`** → escreve o repertório em texto ("01. Título - Artista (tom G)" + motivos) e grava em `.txt`.
- **`Json`** → monta o texto JSON à mão (sem biblioteca), protegendo aspas e quebras de linha.

### Servidor e início

**`ServidorWeb`** — usa o `HttpServer` que já vem no Java (sem framework).
- `iniciar()` → abre a porta (8090). No computador só aceita acessos da própria máquina; no Render aceita de fora.
- `atender(troca)` → chama `rotear` e transforma erros em respostas: 400 (dado inválido), 503 (banco fora), 500 (inesperado).
- `rotear` → `switch` pelo caminho: `GET /api/musicas`, `/api/repertorio`, `/api/emendas`, `/api/folha`;
  qualquer outro caminho devolve um arquivo da página.
- `rotearEnvio` → `POST /api/musicas` (cadastrar), `/api/analisar`, `/api/excluir`.
- `exigirMesmaOrigem` → recusa POST vindo de outro site (proteção contra CSRF).
- `enviar` → manda a resposta com cabeçalhos de segurança (CSP, nosniff).

**`ApiDoRepertorio`** — a ponte entre o servidor e as regras: recebe texto, valida, chama as regras e devolve JSON.
- `listar`, `analisar` (lê a cifra sem salvar), `cadastrar`, `excluir`, `repertorio`, `repertorioEmTexto`, `emendas`.
- `cadastrar` → se já existe música com o mesmo título (sem contar acento nem maiúscula: `Normalizer`),
  chama `atualizarCom`, que leva os acordes para o tom do show com `Harmonia.transpor`.
- Validações: `lerBpm` (0 a 400, tem que ser número), `limitado` (tamanho máximo dos campos).

**`App`** — onde tudo começa (`public static void main`).
- Lê a variável `REPERTORIO_MODO`: `demo` = memória, senão MySQL (a senha vem de variável de ambiente, nunca do código).
- `./abrir.sh terminal` → abre o **menu no terminal** com `Scanner` (`while` + `switch` com as opções 0 a 6),
  igual aos exercícios do curso.
- `./abrir.sh exportar` → grava o acervo no `.sql`.
- Sem argumento → abre o site.

### A página (`src/main/resources/web`)

- **`index.html`** → a estrutura, com **Bootstrap**: grid (`row`, `col-lg-5`, `col-lg-7`), formulários
  (`form-control`, `form-select`), **Toast** (aviso), **Modal** (confirmar exclusão), **Dropdown** (baixar folha).
- **`estilo.css`** → o visual "papel kraft" por cima do Bootstrap, e `@media` para celular.
- **`app.js`** → `pedir`/`enviar` usam `fetch` com `async`/`await`; `carregarAcervo` desenha a lista;
  `analisarCifra`, `salvarMusica`, `sugerirRepertorio`, `mostrarEmendas`, `excluir` respondem aos botões;
  `criar(tag, classe, texto)` monta os elementos com `textContent` (nunca `innerHTML`, para não executar código colado).

### Testes (`src/test/java`)

49 testes JUnit 5, um arquivo por assunto: `HarmoniaTest` (graus, tom detectado, rotação), `LeitorDePaginaDeCifraTest`
(página colada, capotraste), `SugestorDeRepertorioTest` (ordem e pontos), `ApiDoRepertorioTest` (cadastro, atualização,
erros) e `DemonstracaoTest` (leitura e exportação do `.sql`, folha do show). Rodar: `mvn test`.

---

## 7. Onde está cada conteúdo do curso

| Conteúdo | Onde mostrar |
|---|---|
| Classe, objeto, atributo, método | qualquer classe; `Musica`, `ServidorWeb` |
| Encapsulamento | atributos `private final`; construtores que validam |
| Interface e polimorfismo | `MusicaRepository` com duas implementações |
| Record (classe de dados) | `Musica`, `Tom`, `Acorde`, `Compatibilidade` |
| Exceções (`try/catch`, exceção própria) | `BancoIndisponivelException`; `App.executar`; `ServidorWeb.atender` |
| Coleções (`List`, `Map`, `Set`) | `SugestorDeRepertorio`, `Harmonia.trechoPrincipal`, repositório em memória |
| Streams e lambda | `Harmonia.graus`, `Musica.textoDaProgressao` |
| `Optional` | `Acorde.ler`, `buscarPorId` |
| Laços e condicionais, `switch` | `SugestorDeRepertorio.sugerir`, menu do `App`, `ServidorWeb.rotear` |
| `Scanner` (entrada pelo teclado) | menu de terminal do `App` |
| Arquivos `.txt` e `.json` | `FolhaDoShow`, botão "Baixar folha" |
| SQL: CREATE, INSERT, SELECT, UPDATE, DELETE | `banco/schema.sql`, `MusicaRepositoryMySql` |
| JDBC e `PreparedStatement` | `MusicaRepositoryMySql` |
| HTML, CSS, Bootstrap | `index.html`, `estilo.css` |
| JavaScript (eventos, `fetch`, DOM) | `app.js` |
| Testes automatizados | `src/test/java` (JUnit) |

---

## 8. Perguntas prováveis e respostas

**Por que não usou Spring?**
Para mostrar o que o curso ensinou sem "mágica": o servidor, as rotas, o JSON e o SQL estão escritos à mão
e dá para seguir cada passo.

**Como a música "sabe" que emenda na outra se estão em tons diferentes?**
Os acordes viram graus do tom (`I V vi IV`). Duas músicas com os mesmos graus têm a mesma roda de acordes,
em qualquer tom. Aí o programa avisa: "transpondo de D para G os acordes ficam iguais".

**O que é o algoritmo guloso?**
A cada passo pega a melhor emenda para a música atual, sem voltar atrás. É rápido e o resultado é bom;
não garante a melhor ordem possível do show inteiro, mas o músico pode reorganizar.

**Por que o ritmo vale 30?**
Em baile, trocar de xote para vaneira quebra a pista mais do que ir para um tom vizinho. Os pesos
estão em constantes no `AvaliadorDeCompatibilidade` e são fáceis de ajustar.

**Como evitou SQL injection?**
`PreparedStatement` com `?`: o valor digitado vai separado do comando SQL.

**Onde fica a senha do banco?**
Em variável de ambiente (`REPERTORIO_DB_SENHA`), num arquivo `.env` que não vai para o GitHub.

**Por que o site online não tem MySQL?**
A hospedagem gratuita do Render não inclui MySQL. O programa usa a mesma interface `MusicaRepository`
guardando na memória e carrega as músicas dos arquivos `.sql`. No computador, roda com MySQL de verdade.

**E a letra da música?**
Nunca é guardada. Só as linhas que têm apenas acordes são lidas.

**O que acontece se eu colar a mesma música de novo?**
Ela é atualizada (UPDATE), não duplicada, e os acordes vão para o tom em que ela é tocada no show.
