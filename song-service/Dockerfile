#build
FROM maven:4.0.0-rc-5-eclipse-temurin-17-alpine AS build

WORKDIR /app

COPY pom.xml ./pom.xml
COPY song-service/pom.xml ./song-service/pom.xml
WORKDIR /app/song-service
RUN mvn dependency:go-offline

COPY song-service/src ./src

RUN mvn clean package -Dmaven.test.skip=true

#deploy
FROM eclipse-temurin:17-jre-alpine-3.24

WORKDIR /app
COPY --from=build /app/song-service/target/*.jar app.jar

EXPOSE 8082

CMD ["java", "-jar", "app.jar"]