# Этап 1: Сборка приложения
FROM gradle:8.5.0-jdk21 AS builder

# Устанавливаем локаль (решает проблемы с кодировкой)
ENV LANG C.UTF-8

WORKDIR /app

# Копируем только файлы сборки, чтобы Gradle мог кэшировать зависимости
COPY build.gradle.kts settings.gradle.kts ./
COPY gradle/ ./gradle/

# Загружаем зависимости Gradle
RUN gradle --no-daemon dependencies --configuration runtimeClasspath

# Копируем исходный код
COPY src ./src

# Собираем приложение (создаём "fat jar")
RUN gradle --no-daemon bootJar

# Этап 2: Запуск приложения
FROM amazoncorretto:21-alpine3.21-jdk

WORKDIR /app

# Копируем готовый JAR из этапа сборки
COPY --from=builder /app/build/libs/*.jar app.jar

# Задаём переменные окружения (по необходимости)
ENV LANG C.UTF-8 \
    JAVA_OPTS=""

# Запускаем приложение
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
