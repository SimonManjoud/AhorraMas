# Simuladores de sistemas externos (bancos, suiche, BCV, cripto, KYC, LLM, notificaciones)
FROM maven:3.10.0-eclipse-temurin-27 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src src
RUN mvn -q -B package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
# Usuario sin privilegios, igual que el núcleo (R5 ronda 2, E-11; Semgrep missing-user-entrypoint / Trivy DS-0002).
# Los simuladores no escriben en disco (su estado vive en memoria): basta con el usuario de sistema.
RUN useradd --system simuladores
COPY --from=build /app/target/simuladores-*.jar /app/simuladores.jar
USER simuladores
EXPOSE 8090
ENTRYPOINT ["java", "-Duser.timezone=America/Caracas", "-jar", "/app/simuladores.jar"]
