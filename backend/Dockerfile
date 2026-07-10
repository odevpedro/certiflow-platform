FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

COPY pom.xml .
COPY certiflow-shared/pom.xml certiflow-shared/
COPY certiflow-domain/pom.xml certiflow-domain/
COPY certiflow-application/pom.xml certiflow-application/
COPY certiflow-infrastructure/pom.xml certiflow-infrastructure/
COPY certiflow-api/pom.xml certiflow-api/

RUN mvn dependency:go-offline -B

COPY . .
RUN mvn package -DskipTests -DskipITs -B

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

COPY --from=build /app/certiflow-api/target/*-runner.jar app.jar
COPY --from=build /app/certiflow-api/target/lib/ lib/

EXPOSE 8080

CMD ["java", "-jar", "app.jar"]
