#build
FROM maven:4.0.0-rc-5-eclipse-temurin-17-alpine AS build

WORKDIR /app

COPY pom.xml ./pom.xml
COPY api-gateway/pom.xml ./api-gateway/pom.xml
WORKDIR /app/api-gateway
RUN mvn dependency:go-offline

COPY api-gateway/src ./src

RUN mvn clean package -Dmaven.test.skip=true

#deploy
FROM eclipse-temurin:17-jre-alpine-3.24

WORKDIR /app
COPY --from=build /app/api-gateway/target/*.jar app.jar

EXPOSE 8080

CMD ["java", "-jar", "app.jar"]
