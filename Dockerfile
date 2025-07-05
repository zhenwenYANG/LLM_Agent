FROM eclipse-temurin:21-jre

WORKDIR /app

# 复制 jar 包和配置文件
COPY target/*.jar llm_nlp.jar
COPY src/main/resources/application.yml /app/config/application.yml

# 使用JVM优化参数
CMD ["java", "-Xms512m", "-Xmx1024m", "-jar", "llm_nlp.jar"] 