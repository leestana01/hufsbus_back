FROM openjdk:17-jdk-slim

VOLUME /app

EXPOSE 8080

COPY build/libs/hufsbus-0.0.1-SNAPSHOT.jar app.jar

ENTRYPOINT ["java","-jar","/app.jar"]
