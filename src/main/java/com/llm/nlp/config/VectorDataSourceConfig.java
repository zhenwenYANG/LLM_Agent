package com.llm.nlp.config;

import com.pgvector.PGvector;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import javax.sql.DataSource;

@Configuration
public class VectorDataSourceConfig {

	@Value("${vector.datasource.url:}")
	private String urlProp;

	@Value("${vector.datasource.username:}")
	private String usernameProp;

	@Value("${vector.datasource.password:}")
	private String passwordProp;

	@Value("${vector.init.enabled:true}")
	private boolean initEnabled;

	@org.springframework.context.annotation.Bean(name = "vectorJdbcTemplate")
	public JdbcTemplate vectorJdbcTemplate() {
		return new JdbcTemplate(buildVectorDataSource());
	}

	@PostConstruct
	@ConditionalOnProperty(prefix = "vector.init", name = "enabled", havingValue = "true", matchIfMissing = true)
	public void registerPgVectorType() {
		try {
			DataSource ds = buildVectorDataSource();
			try (java.sql.Connection conn = ds.getConnection()) {
				PGvector.addVectorType(conn);
			}
		} catch (Exception ignored) {
		}
	}

	private DataSource buildVectorDataSource() {
		String url = firstNonEmpty(System.getenv("PG_VECTOR_URL"), urlProp);
		String username = firstNonEmpty(System.getenv("PG_VECTOR_USERNAME"), usernameProp);
		String password = firstNonEmpty(System.getenv("PG_VECTOR_PASSWORD"), passwordProp);
		DriverManagerDataSource ds = new DriverManagerDataSource();
		ds.setDriverClassName("org.postgresql.Driver");
		ds.setUrl(url);
		ds.setUsername(username);
		ds.setPassword(password);
		return ds;
	}

	private static String firstNonEmpty(String a, String b) {
		if (a != null && !a.isBlank()) {
			return a;
		}
		return b;
	}
}