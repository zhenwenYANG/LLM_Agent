package com.llm.nlp.config;

import org.neo4j.driver.AuthTokens;
import org.neo4j.driver.Config;
import org.neo4j.driver.Driver;
import org.neo4j.driver.GraphDatabase;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.TimeUnit;

/**
 * Neo4j配置类
 * 
 * @Author：gujie
 * @Date：2025/10/13
 * @Description：Neo4j数据库连接配置
 */
@Configuration
public class Neo4jConfig {

    @Value("${neo4j.uri}")
    private String uri;

    @Value("${neo4j.username}")
    private String username;

    @Value("${neo4j.password}")
    private String password;

    @Value("${neo4j.pool.max-connection-pool-size:50}")
    private int maxConnectionPoolSize;

    @Value("${neo4j.pool.connection-acquisition-timeout:60}")
    private long connectionAcquisitionTimeoutSeconds;

    @Value("${neo4j.pool.connection-timeout:30}")
    private long connectionTimeoutSeconds;

    @Value("${neo4j.pool.max-transaction-retry-time:30}")
    private long maxTransactionRetryTimeSeconds;

    @Bean
    public Driver neo4jDriver() {
        Config config = Config.builder()
                .withMaxConnectionPoolSize(maxConnectionPoolSize)
                .withConnectionAcquisitionTimeout(connectionAcquisitionTimeoutSeconds, TimeUnit.SECONDS)
                .withConnectionTimeout(connectionTimeoutSeconds, TimeUnit.SECONDS)
                .withMaxTransactionRetryTime(maxTransactionRetryTimeSeconds, TimeUnit.SECONDS)
                .build();

        return GraphDatabase.driver(uri, AuthTokens.basic(username, password), config);
    }
}
