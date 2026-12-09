# Versão de demonstração do Repertório Inteligente, para hospedar na internet (ex.: Render).
# Usa o banco embutido na memória, carregado dos scripts de banco/: não precisa de MySQL.

# 1) Compila, roda os testes e gera o .jar único
FROM maven:3.9-eclipse-temurin-21 AS compilacao
WORKDIR /projeto
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY banco banco
COPY src src
RUN mvn -q -B package

# 2) Imagem final, só com o Java para rodar
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=compilacao /projeto/target/repertorio-inteligente.jar app.jar
RUN useradd --system --no-create-home repertorio
USER repertorio
ENV REPERTORIO_MODO=demo
# O serviço de hospedagem troca a porta pela variável PORT.
ENV PORT=8090
EXPOSE 8090
CMD ["java", "-jar", "app.jar"]
