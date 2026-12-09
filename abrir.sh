#!/bin/bash
# Abre o Repertório Inteligente: liga o Docker e o banco, e sobe o site em http://localhost:8090.
# Uso: ./abrir.sh            (site)
#      ./abrir.sh terminal   (menu de terminal)
#      ./abrir.sh exportar   (grava o acervo, com as cifras coladas, em banco/repertorio-show-sertanejo.sql)
set -euo pipefail
cd "$(dirname "$0")"

CONTEINER="repertorio-mysql"
ARQUIVO_DA_SENHA=".env"
ESPERA_MAXIMA=60

# A senha do banco local fica só neste computador, no arquivo .env (que não vai para o GitHub).
if [ ! -f "$ARQUIVO_DA_SENHA" ]; then
    echo "REPERTORIO_DB_SENHA=$(openssl rand -hex 12)" > "$ARQUIVO_DA_SENHA"
    chmod 600 "$ARQUIVO_DA_SENHA"
fi
set -a
source "./$ARQUIVO_DA_SENHA"
set +a

if ! docker info >/dev/null 2>&1; then
    echo "Ligando o Docker..."
    open -a Docker
    for _ in $(seq 1 "$ESPERA_MAXIMA"); do
        docker info >/dev/null 2>&1 && break
        sleep 2
    done
fi
docker info >/dev/null 2>&1 || { echo "O Docker não ligou. Abra o Docker Desktop e tente de novo."; exit 1; }

if docker container inspect "$CONTEINER" >/dev/null 2>&1; then
    docker start "$CONTEINER" >/dev/null
else
    echo "Criando o banco pela primeira vez, com as músicas de exemplo..."
    docker run -d --name "$CONTEINER" -p 3307:3306 \
        -e MYSQL_RANDOM_ROOT_PASSWORD=yes -e MYSQL_DATABASE=repertorio \
        -e MYSQL_USER=repertorio -e MYSQL_PASSWORD="$REPERTORIO_DB_SENHA" \
        -v "$PWD/banco/schema.sql:/docker-entrypoint-initdb.d/1-schema.sql:ro" \
        -v "$PWD/banco/exemplos.sql:/docker-entrypoint-initdb.d/2-exemplos.sql:ro" \
        mysql:8.4 >/dev/null
fi

echo "Esperando o banco responder..."
banco_respondeu() {
    docker exec -e MYSQL_PWD="$REPERTORIO_DB_SENHA" "$CONTEINER" \
        mysql -urepertorio -h127.0.0.1 -e "SELECT 1" repertorio >/dev/null 2>&1
}
for _ in $(seq 1 "$ESPERA_MAXIMA"); do
    banco_respondeu && break
    sleep 2
done
banco_respondeu || { echo "O banco não respondeu. Se a senha do arquivo .env mudou, veja o README."; exit 1; }

case "${1:-}" in
    terminal|exportar) exec mvn -q -B compile exec:java -Dexec.args="$1" ;;
esac
exec mvn -q -B compile exec:java
