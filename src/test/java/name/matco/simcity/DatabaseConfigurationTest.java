package name.matco.simcity;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;

class DatabaseConfigurationTest {
	@Test
	void environmentPathOverridesFileConfiguration() {
		assertEquals(Path.of("deployment", "database"), DatabaseService.databasePath("deployment/database"));
	}

	@Test
	void blankEnvironmentPathFallsBackToTemporaryDirectory() {
		final Path expected = Path.of(System.getProperty("java.io.tmpdir"), "simcity", "neo4j");
		assertEquals(expected, DatabaseService.databasePath(null));
		assertEquals(expected, DatabaseService.databasePath(""));
		assertEquals(expected, DatabaseService.databasePath("  "));
	}

	@Test
	void environmentPathPreservesSpaces() {
		assertEquals(Path.of("deployment data", "database"), DatabaseService.databasePath("deployment data/database"));
	}
}
