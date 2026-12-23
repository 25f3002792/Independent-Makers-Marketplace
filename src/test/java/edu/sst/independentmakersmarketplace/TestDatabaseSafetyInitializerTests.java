package edu.sst.independentmakersmarketplace;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TestDatabaseSafetyInitializerTests {

	@Test
	void allowsDedicatedTestDatabaseAndUser() {
		MockEnvironment env = new MockEnvironment()
				.withProperty("spring.datasource.url", "jdbc:postgresql://localhost:5432/imm_test_db")
				.withProperty("spring.datasource.username", "imm_test");

		assertDoesNotThrow(() -> TestDatabaseSafetyInitializer.validate(env));
	}

	@Test
	void allowsDedicatedTestDatabaseWithQueryParameters() {
		MockEnvironment env = new MockEnvironment()
				.withProperty("spring.datasource.url", "jdbc:postgresql://localhost:5432/imm_test_db?sslmode=disable")
				.withProperty("spring.datasource.username", "imm_test");

		assertDoesNotThrow(() -> TestDatabaseSafetyInitializer.validate(env));
	}

	@Test
	void rejectsDevelopmentDatabase() {
		MockEnvironment env = new MockEnvironment()
				.withProperty("spring.datasource.url", "jdbc:postgresql://localhost:5432/imm_db")
				.withProperty("spring.datasource.username", "imm_test");

		IllegalStateException ex = assertThrows(IllegalStateException.class,
				() -> TestDatabaseSafetyInitializer.validate(env));
		assertTrue(ex.getMessage().contains("imm_db"));
	}

	@Test
	void rejectsUnexpectedDatabaseName() {
		MockEnvironment env = new MockEnvironment()
				.withProperty("spring.datasource.url", "jdbc:postgresql://localhost:5432/other_db")
				.withProperty("spring.datasource.username", "imm_test");

		IllegalStateException ex = assertThrows(IllegalStateException.class,
				() -> TestDatabaseSafetyInitializer.validate(env));
		assertTrue(ex.getMessage().contains("other_db"));
	}

	@Test
	void rejectsNonPostgreSqlUrl() {
		MockEnvironment env = new MockEnvironment()
				.withProperty("spring.datasource.url", "jdbc:h2:mem:imm_test_db")
				.withProperty("spring.datasource.username", "imm_test");

		assertThrows(IllegalStateException.class, () -> TestDatabaseSafetyInitializer.validate(env));
	}

	@Test
	void rejectsWrongDatabaseUser() {
		MockEnvironment env = new MockEnvironment()
				.withProperty("spring.datasource.url", "jdbc:postgresql://localhost:5432/imm_test_db")
				.withProperty("spring.datasource.username", "imm_app");

		IllegalStateException ex = assertThrows(IllegalStateException.class,
				() -> TestDatabaseSafetyInitializer.validate(env));
		assertTrue(ex.getMessage().contains("imm_app"));
	}
}
