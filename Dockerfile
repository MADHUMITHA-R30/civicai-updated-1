# CivicAI unified web deployment: Angular SPA + Spring Boot API on one public URL.
FROM node:22.20-alpine AS frontend-build
WORKDIR /frontend
COPY civicai-frontend/package*.json ./
RUN npm install --legacy-peer-deps
COPY civicai-frontend/ ./
RUN npm run build -- --configuration production

FROM maven:3.9.9-eclipse-temurin-17 AS backend-build
WORKDIR /workspace
COPY civicai-backend/pom.xml ./pom.xml
RUN mvn -B dependency:go-offline
COPY civicai-backend/src ./src
COPY --from=frontend-build /frontend/dist/civicai-frontend/browser/ ./src/main/resources/static/
RUN mvn -B clean package -DskipTests

FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
RUN mkdir -p /app/uploads
COPY --from=backend-build /workspace/target/civicai-backend-*.jar /app/app.jar
ENV PORT=8080
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "java -Dserver.port=${PORT:-8080} -jar /app/app.jar"]
