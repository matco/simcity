package name.matco.simcity;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.Properties;
import java.util.function.Supplier;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.neo4j.configuration.GraphDatabaseSettings;
import org.neo4j.dbms.api.DatabaseManagementService;
import org.neo4j.dbms.api.DatabaseManagementServiceBuilder;
import org.neo4j.graphdb.GraphDatabaseService;

//owns the embedded database independently of Jersey and the servlet container
public final class DatabaseService {
	private static final Logger LOGGER = LogManager.getLogger(DatabaseService.class);
	private static final DatabaseService INSTANCE = new DatabaseService(DatabaseService::createManager);

	private final Supplier<DatabaseManagementService> factory;
	private DatabaseManagementService manager;
	private GraphDatabaseService database;

	DatabaseService(final Supplier<DatabaseManagementService> factory) {
		this.factory = factory;
	}

	//returns the shared service without opening the database
	public static DatabaseService getInstance() {
		return INSTANCE;
	}

	private static DatabaseManagementService createManager() {
		final Path path = databasePath(System.getenv("DB_PATH"));
		LOGGER.info("Open database with path {}", path);
		return new DatabaseManagementServiceBuilder(path).build();
	}

	static Path databasePath(final String environmentPath) {
		if(environmentPath != null && !environmentPath.isBlank()) {
			return Path.of(environmentPath);
		}
		final Properties properties = new Properties();
		try(InputStream stream = DatabaseService.class.getResourceAsStream("/config.properties")) {
			if(stream == null) {
				throw new IllegalStateException("Missing configuration file");
			}
			properties.load(stream);
		}
		catch(final IOException e) {
			throw new IllegalStateException("Unable to load configuration file", e);
		}
		final String path = properties.getProperty("db.path");
		if(path == null || path.isBlank()) {
			throw new IllegalStateException("Missing db.path configuration");
		}
		return Path.of(path.replace("${java.io.tmpdir}", System.getProperty("java.io.tmpdir")));
	}

	public synchronized void start() {
		if(manager != null) {
			return;
		}
		final DatabaseManagementService candidate = factory.get();
		try {
			database = candidate.database(GraphDatabaseSettings.DEFAULT_DATABASE_NAME);
			manager = candidate;
		}
		catch(final RuntimeException | Error exception) {
			try {
				candidate.shutdown();
			}
			catch(final RuntimeException | Error shutdownFailure) {
				exception.addSuppressed(shutdownFailure);
			}
			throw exception;
		}
	}

	public synchronized GraphDatabaseService getDatabase() {
		if(database == null) {
			throw new IllegalStateException("Database has not been started");
		}
		return database;
	}

	public synchronized void stop() {
		if(manager != null) {
			final DatabaseManagementService current = manager;
			manager = null;
			database = null;
			current.shutdown();
		}
	}
}
