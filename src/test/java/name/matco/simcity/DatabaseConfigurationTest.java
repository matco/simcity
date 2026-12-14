package name.matco.simcity;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.util.Properties;

import org.junit.jupiter.api.Test;

class DatabaseConfigurationTest {
	@Test
	void environmentPathOverridesFileConfiguration() {
		assertEquals(Path.of("deployment", "database"), DatabaseService.databasePath("deployment/database"));
	}

	@Test
	void unsetOrBlankEnvironmentPathUsesFileConfiguration() throws Exception {
		final Properties properties = new Properties();
		try(var stream = DatabaseConfigurationTest.class.getResourceAsStream("/config.properties")) {
			properties.load(stream);
		}
		final Path expected = Path.of(properties.getProperty("db.path"));
		assertEquals(expected, DatabaseService.databasePath(null));
		assertEquals(expected, DatabaseService.databasePath(""));
		assertEquals(expected, DatabaseService.databasePath("  "));
	}

	@Test
	void environmentPathPreservesSpaces() {
		assertEquals(Path.of("deployment data", "database"), DatabaseService.databasePath("deployment data/database"));
	}
}
