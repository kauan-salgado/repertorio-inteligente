# Repertório Inteligente

Projeto final do curso de Desenvolvimento Java (Senai) — Kauan Derick Narcizo Salgado.

**Abrir o site:** <https://repertorio-inteligente.onrender.com>
(no plano gratuito o servidor dorme sem uso; o primeiro acesso pode levar cerca de um minuto).

![Tela do Repertório Inteligente: acervo à esquerda e folha do show sugerida à direita](docs/tela.jpg)

## O problema

Montar repertório dá trabalho porque o cantor precisa lembrar, de cabeça, qual música
emenda bem na outra: mesmo tom, mesma sequência de acordes, mesmo ritmo.

## O que o programa faz

1. **Cadastra a música a partir da cifra colada.** Ele lê só as linhas de acordes
   (a letra é descartada e nunca é guardada), descobre o tom e acha a sequência
   principal de acordes.
2. **Compara as músicas pela harmonia.** A sequência vira graus (I – V – vi – IV),
   então duas músicas com a mesma roda de acordes são reconhecidas mesmo em tons diferentes.
3. **Sugere o repertório.** A partir da música de abertura, escolhe sempre a que melhor
   emenda na anterior e explica o motivo de cada passagem.

Pontuação de cada emenda:

| Motivo | Pontos |
|---|---|
| Mesma sequência de acordes | 50 |
| Mesmo tom | 35 |
| Tom relativo (Sol maior e Mi menor) | 30 |
| Mesmo ritmo | 30 |
| Tom vizinho no círculo de quintas | 15 |
| Andamento parecido (até 10 bpm) | 10 |

4. **Baixa a folha do show** em `.txt` (para imprimir) ou `.json` (dados), pelo site ou pelo menu de terminal.

## Conteúdos do curso usados

| Conteúdo | Onde aparece |
|---|---|
| Lógica: variáveis, `if`, laços, `switch` | Leitura da cifra (`LeitorDeCifra`), pontuação (`AvaliadorDeCompatibilidade`), menu do terminal (`App`) |
| Entrada e saída com `Scanner` | Menu de terminal: `Scanner`, `while (continuar)` e `switch` de opções, como na calculadora da apostila |
| Orientação a objetos | Classes e records `Musica`, `Acorde`, `Tom`, `Compatibilidade`; interface `MusicaRepository` com duas implementações |
| Coleções | `List`, `Map` e `Set` na cifra, no repertório e no repositório em memória |
| Arquivos `.txt` e `.json` | `FolhaDoShow` grava `folha-do-show.txt` (opção 6 do terminal); o site baixa a folha em `.txt` ou `.json` |
| Banco de dados (SQL) | `banco/schema.sql` cria a tabela; `banco/*.sql` inserem as músicas; CRUD no MySQL com JDBC e `PreparedStatement` |
| HTML e CSS | `src/main/resources/web/index.html` e `estilo.css` |
| Bootstrap | Grid de colunas, formulários, Toast (avisos), Modal (confirmar exclusão) e Dropdown (baixar folha) |
| JavaScript | `app.js`: busca os dados na API com `fetch`, monta a lista e controla os componentes do Bootstrap |
| Testes | 49 testes automatizados com JUnit |

## Versão na internet (demonstração)

O site pode ser publicado no [Render](https://render.com) direto deste repositório, sem instalar nada
em outro computador. Nessa versão não há MySQL: o programa carrega na memória as músicas reais
do script `banco/repertorio-show-sertanejo.sql`. As músicas inventadas de `banco/exemplos.sql` ficam de fora:
por terem acordes, ritmo e andamento cadastrados, elas sempre pontuariam mais que as reais, que só têm o tom.
Cadastros e exclusões feitos lá valem até o servidor reiniciar; depois o acervo volta ao original.

- `Dockerfile`: compila, roda os testes e gera um `.jar` único; liga o modo demonstração (`REPERTORIO_MODO=demo`).
- `render.yaml`: diz ao Render para usar o `Dockerfile`, no plano gratuito.

Para rodar a mesma versão no computador, com Docker:

```bash
docker build -t repertorio-demo . && docker run --rm -p 8090:8090 repertorio-demo
```

## Como rodar

Precisa de Java 21 ou mais novo, Maven e Docker. Sem MySQL, dá para abrir no modo demonstração:
`REPERTORIO_MODO=demo mvn -q compile exec:java`.

**Jeito rápido (macOS):** um comando liga o Docker e o banco e sobe o site em <http://localhost:8090>.
Na primeira vez ele cria o banco com as músicas de exemplo e guarda a senha local no arquivo `.env`,
que não vai para o GitHub.

```bash
./abrir.sh
```

**Passo a passo manual:**

1. Escolha uma senha para o banco local e guarde numa variável (ela não fica em nenhum arquivo):

   ```bash
   export REPERTORIO_DB_SENHA="escolha-uma-senha"
   ```

2. Suba o MySQL já com a tabela e dez músicas inventadas de exemplo:

   ```bash
   docker run -d --name repertorio-mysql -p 3307:3306 \
     -e MYSQL_RANDOM_ROOT_PASSWORD=yes -e MYSQL_DATABASE=repertorio \
     -e MYSQL_USER=repertorio -e MYSQL_PASSWORD="$REPERTORIO_DB_SENHA" \
     -v "$PWD/banco/schema.sql:/docker-entrypoint-initdb.d/1-schema.sql:ro" \
     -v "$PWD/banco/exemplos.sql:/docker-entrypoint-initdb.d/2-exemplos.sql:ro" \
     mysql:8.4
   ```

3. Rode os testes:

   ```bash
   mvn test
   ```

4. Abra o programa e acesse <http://localhost:8090> no navegador:

   ```bash
   mvn -q compile exec:java
   ```

   O site só atende o próprio computador. Para encerrar, aperte Ctrl+C no terminal.
   Para usar outra porta, defina `REPERTORIO_PORTA`.

5. Se preferir o menu de terminal em vez do site:

   ```bash
   mvn -q compile exec:java -Dexec.args=terminal
   ```

Para usar outro banco, defina também `REPERTORIO_DB_URL` e `REPERTORIO_DB_USUARIO`.

## Cadastro colando a página da cifra

No cadastro, dá para colar a página inteira de uma música copiada do navegador
(selecionar tudo e copiar). O programa separa título, artista, a linha "Tom:" e os
acordes, e ajusta os acordes quando a página indica capotraste. O site de cifras
bloqueia leitura automática por link, então a cópia é feita pela própria pessoa.

## Repertório real de base

`banco/repertorio-show-sertanejo.sql` traz as músicas de um show de sertanejo, com o tom de
cada uma, tiradas da lista do show. A lista só informa o tom; a sequência de acordes
entra quando a cifra da música é colada no programa. Para carregar no banco já criado:

```bash
docker exec -i -e MYSQL_PWD="$REPERTORIO_DB_SENHA" repertorio-mysql mysql -urepertorio --default-character-set=utf8mb4 repertorio < banco/repertorio-show-sertanejo.sql
```

### Como completar as cifras

1. Abra o site no computador (`./abrir.sh`) e cole a página da cifra de uma música que já está no acervo.
   O programa reconhece o título (sem contar acento nem maiúscula), **atualiza** a música em vez de duplicar
   e leva os acordes para o tom em que ela é tocada no show. Ritmo e andamento vazios não apagam os que já existem.
2. Depois de colar as cifras, exporte o acervo para o script:

   ```bash
   ./abrir.sh exportar
   ```

3. Envie o script para o GitHub e republique no Render ("Manual Deploy"): a versão online passa a emendar
   também pela sequência de acordes.

## Limites conhecidos

- A leitura da página colada foi testada com textos montados à mão no formato esperado;
  se o site mudar a página, o título e o artista podem precisar de correção manual.
- Música sem sequência de acordes cadastrada só é comparada pelo tom.

- O tom detectado é um palpite pelos acordes; o programa sempre pede confirmação.
- A comparação usa o trecho de quatro acordes que mais se repete, não a música inteira.
- O repertório é montado música a música (sempre a melhor emenda seguinte), sem
  controlar a duração total do show nem dividir em blocos.
