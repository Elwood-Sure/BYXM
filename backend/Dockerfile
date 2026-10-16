# ==================== 第一阶段：Maven 构建 ====================
FROM maven:3.9-eclipse-temurin-17 AS builder

WORKDIR /app

# 复制 Maven 配置（阿里云镜像加速）
COPY maven-settings.xml /root/.m2/settings.xml

# 先复制 pom.xml 并下载依赖，利用 Docker 缓存层加速
COPY pom.xml .
RUN mvn dependency:go-offline -B

# 复制源码并构建
COPY src ./src
RUN mvn clean package -DskipTests -B

# ==================== 第二阶段：JRE 运行 ====================
FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

# 复制构建产物
COPY --from=builder /app/target/*.jar app.jar

# 非 root 运行
RUN addgroup -S app && adduser -S app -G app && chown -R app:app /app
USER app

# JVM 参数（可通过环境变量覆盖）
ENV JAVA_OPTS="-Xms256m -Xmx512m -XX:+UseG1GC"

# 暴露端口
EXPOSE 8080

# 启动应用
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
