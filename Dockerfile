FROM eclipse-temurin:21-jre
ARG MODULE
COPY ${MODULE}/target/*.jar /app.jar
ENTRYPOINT ["java","-jar","/app.jar"]