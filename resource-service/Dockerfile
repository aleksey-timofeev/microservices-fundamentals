#build
FROM maven:4.0.0-rc-5-eclipse-temurin-17-alpine AS build

WORKDIR /app

COPY pom.xml ./pom.xml
COPY resource-service/pom.xml ./resource-service/pom.xml
WORKDIR /app/resource-service
RUN mvn dependency:go-offline

COPY resource-service/src ./src

RUN mvn clean package -Dmaven.test.skip=true

#deploy
FROM eclipse-temurin:17-jre-alpine-3.24

WORKDIR /app
COPY --from=build /app/resource-service/target/*.jar app.jar

EXPOSE 8081

CMD ["java", "-jar", "app.jar"]