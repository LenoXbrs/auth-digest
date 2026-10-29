# Auth API (raiz do repositório). Etapa 1: compila o jar
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q dependency:go-offline
COPY src ./src
# Os testes precisam de banco; no build da imagem eles são pulados
RUN mvn -q -DskipTests package

# Etapa 2: imagem final só com o JRE
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/auth-donation-*.jar app.jar
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
