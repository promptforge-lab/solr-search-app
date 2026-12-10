# ---- build stage: UBI9 + OpenJDK 21 + Maven ----
FROM registry.access.redhat.com/ubi9/openjdk-21 AS build

WORKDIR /build

# 依存関係を先に解決してレイヤーキャッシュを効かせる
COPY --chown=185:0 pom.xml .
RUN mvn -B -q dependency:go-offline

COPY --chown=185:0 src ./src
RUN mvn -B -q clean package -DskipTests

# ---- runtime stage: UBI9 + OpenJDK 21 (JRE) ----
FROM registry.access.redhat.com/ubi9/openjdk-21-runtime

WORKDIR /app

COPY --from=build --chown=185:0 /build/target/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
