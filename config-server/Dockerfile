#build
FROM maven:4.0.0-rc-5-eclipse-temurin-17-alpine AS build

WORKDIR /app

COPY pom.xml ./pom.xml
COPY config-server/pom.xml ./config-server/pom.xml
WORKDIR /app/config-server
RUN mvn dependency:go-offline

COPY config-server/src ./src

RUN mvn clean package -Dmaven.test.skip=true

#deploy
FROM eclipse-temurin:17-jre-alpine-3.24

WORKDIR /app
COPY --from=build /app/config-server/target/*.jar app.jar

EXPOSE 8080

CMD ["java", "-jar", "app.jar"]
