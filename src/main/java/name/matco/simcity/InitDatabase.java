package name.matco.simcity;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.neo4j.graphdb.GraphDatabaseService;
import org.neo4j.graphdb.QueryExecutionException;
import org.neo4j.graphdb.ResourceIterator;
import org.neo4j.graphdb.Transaction;

public class InitDatabase {

	private static final Logger LOGGER = LogManager.getLogger(InitDatabase.class.getName());

	private static void importStream(final GraphDatabaseService database, final String resourceName, final boolean stopOnError) throws QueryExecutionException, IOException {
		try(BufferedReader reader = new BufferedReader(new InputStreamReader(InitDatabase.class.getResourceAsStream(resourceName), StandardCharsets.UTF_8))) {
			final StringBuilder query = new StringBuilder();
			String line = null;
			while((line = reader.readLine()) != null) {
				//empty lines
				if(line.trim().isEmpty()) {
					continue;
				}
				//inline comment
				if(line.startsWith("//")) {
					continue;
				}
				query.append(line);
				if(line.endsWith(";")) {
					try(final Transaction tx = database.beginTx()) {
						tx.execute(query.toString());
						tx.commit();
					}
					catch(final Exception e) {
						LOGGER.error("Error with query [{}]: {}", query, e.getMessage());
						if(stopOnError) {
							throw e;
						}
					}
					query.delete(0, query.length());
				}
			}
		}
	}

	//resets the database and loads sample data
	public static void initialize(final GraphDatabaseService database) {
		LOGGER.info("Starting initialization of database");
		try {
			importStream(database, "/neo4j/reset.txt", false);
			importStream(database, "/neo4j/data.txt", true);
		}
		catch(final IOException e) {
			throw new UncheckedIOException(e);
		}
		LOGGER.info("Database initialized successfully");
	}

	public static void initializeIfEmpty(final GraphDatabaseService database) {
		try(Transaction tx = database.beginTx(); ResourceIterator<?> nodes = tx.getAllNodes().iterator()) {
			if(nodes.hasNext()) {
				return;
			}
		}
		initialize(database);
	}

	public static void main(String[] args) {
		final DatabaseService databaseService = DatabaseService.getInstance();
		databaseService.start();
		try {
			initialize(databaseService.getDatabase());
		}
		finally {
			databaseService.stop();
		}
	}
}
