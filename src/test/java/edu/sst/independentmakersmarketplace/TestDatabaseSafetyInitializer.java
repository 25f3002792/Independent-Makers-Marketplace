package edu.sst.independentmakersmarketplace;

import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.Environment;

import java.util.Locale;

/**
 * Prevents integration tests from running against any database other than the dedicated
 * native PostgreSQL test database ({@code imm_test_db}) and account ({@code imm_test}).
 * Registered via {@code META-INF/spring.factories} so it runs before DataSource and Flyway initialize.
 */
public class TestDatabaseSafetyInitializer implements ApplicationContextInitializer<ConfigurableApplicationContext> {

	static final String ALLOWED_TEST_DB_NAME = "imm_test_db";
	static final String ALLOWED_TEST_DB_USERNAME = "imm_test";

	@Override
	public void initialize(ConfigurableApplicationContext applicationContext) {
		validate(applicationContext.getEnvironment());
	}

	static void validate(Environment environment) {
		String url = environment.getProperty("spring.datasource.url", "");
		String username = environment.getProperty("spring.datasource.username", "");

		if (url.isBlank() || !url.toLowerCase(Locale.ROOT).startsWith("jdbc:postgresql://")) {
			throw new IllegalStateException(
					"Integration tests must use native PostgreSQL (jdbc:postgresql://...). Actual URL: " + url);
		}

		String dbName = extractDatabaseName(url);
		if (!ALLOWED_TEST_DB_NAME.equals(dbName)) {
			throw new IllegalStateException(
					"Refusing to run integration tests against database '" + dbName + "'. "
							+ "Tests must explicitly target '" + ALLOWED_TEST_DB_NAME + "'.");
		}

		if (!ALLOWED_TEST_DB_USERNAME.equals(username)) {
			throw new IllegalStateException(
					"Refusing to run integration tests with database user '" + username + "'. "
							+ "Tests must use the dedicated '" + ALLOWED_TEST_DB_USERNAME + "' account.");
		}
	}

	static String extractDatabaseName(String jdbcUrl) {
		String withoutPrefix = jdbcUrl.substring("jdbc:postgresql://".length());
		int slashIndex = withoutPrefix.indexOf('/');
		if (slashIndex < 0) {
			return "";
		}
		String path = withoutPrefix.substring(slashIndex + 1);
		int queryIndex = path.indexOf('?');
		if (queryIndex >= 0) {
			path = path.substring(0, queryIndex);
		}
		return path.trim();
	}
}
