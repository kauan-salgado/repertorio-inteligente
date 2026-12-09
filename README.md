# Repertório Inteligente

Projeto final do curso de Desenvolvimento Java (Senai) — Kauan Derick Narcizo Salgado.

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

## Conteúdos do curso usados

- Programação orientada a objetos: `Musica`, `Acorde`, `Tom`, `SugestorDeRepertorio`, interface `MusicaRepository`.
- Coleções: `List`, `Map` e `Set` na leitura da cifra e na montagem do repertório.
- Banco de dados: CRUD no MySQL com JDBC e `PreparedStatement`.
- Terminal: menu com `Scanner`, `while` e `switch`.
- Site: servidor HTTP do próprio Java (`ServidorWeb`), API em JSON (`ApiDoRepertorio`) e página em HTML, CSS e JavaScript (`src/main/resources/web`), sem framework.
- Testes automatizados com JUnit (38 testes).

## Como rodar

Precisa de Java 21 ou mais novo, Maven e Docker.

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

`banco/repertorio-show-sertanejo.sql` traz 99 músicas de um show de sertanejo, com o tom de
cada uma, tiradas da lista do show. A lista só informa o tom; a sequência de acordes
entra quando a cifra da música é colada no programa. Para carregar no banco já criado:

```bash
docker exec -i -e MYSQL_PWD="$REPERTORIO_DB_SENHA" repertorio-mysql mysql -urepertorio --default-character-set=utf8mb4 repertorio < banco/repertorio-show-sertanejo.sql
```

## Limites conhecidos

- A leitura da página colada foi testada com textos montados à mão no formato esperado;
  se o site mudar a página, o título e o artista podem precisar de correção manual.
- Música sem sequência de acordes cadastrada só é comparada pelo tom.

- O tom detectado é um palpite pelos acordes; o programa sempre pede confirmação.
- A comparação usa o trecho de quatro acordes que mais se repete, não a música inteira.
- O repertório é montado música a música (sempre a melhor emenda seguinte), sem
  controlar a duração total do show nem dividir em blocos.
