# ---------- Etapa 1: compilar el JAR con Maven ----------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

# Primero solo el pom: así Docker reutiliza las dependencias descargadas si no cambian
COPY pom.xml .
RUN mvn -q -B dependency:go-offline

COPY src ./src
RUN mvn -q -B package -DskipTests

# ---------- Etapa 2: imagen liviana solo con Java (sin Maven ni código fuente) ----------
FROM eclipse-temurin:17-jre
WORKDIR /app

# Ejecutar sin privilegios de root
RUN useradd --system --create-home biblioteca
USER biblioteca

COPY --from=build /app/target/biblioteca-*.jar app.jar

# Render y Docker pasan la configuración por variables de entorno:
# DB_URL, DB_USER, DB_PASSWORD, JWT_SECRET, ADMIN_EMAIL, ADMIN_PASSWORD (y PORT en Render)
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75"
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
