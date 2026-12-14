package name.matco.simcity;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;
import org.neo4j.dbms.api.DatabaseManagementService;
import org.neo4j.graphdb.GraphDatabaseService;

class DatabaseServiceTest {
	private static final GraphDatabaseService DATABASE = (GraphDatabaseService) Proxy.newProxyInstance(
		GraphDatabaseService.class.getClassLoader(), new Class<?>[] {GraphDatabaseService.class}, (proxy, method, args) -> null);

	private DatabaseManagementService manager(final AtomicInteger stops, final boolean fail) {
		return (DatabaseManagementService) Proxy.newProxyInstance(DatabaseManagementService.class.getClassLoader(),
			new Class<?>[] {DatabaseManagementService.class}, (proxy, method, args) -> {
				if(method.getName().equals("shutdown")) {
					stops.incrementAndGet();
				}
				if(method.getName().equals("database")) {
					if(fail) {
						throw new IllegalStateException("Unavailable database");
					}
					return DATABASE;
				}
				return null;
			});
	}

	@Test
	void concurrentStartupCreatesOneManager() throws Exception {
		final AtomicInteger starts = new AtomicInteger();
		final AtomicInteger stops = new AtomicInteger();
		final DatabaseService service = new DatabaseService(() -> {
			starts.incrementAndGet();
			return manager(stops, false);
		});
		try(var executor = Executors.newFixedThreadPool(8)) {
			final var tasks = new ArrayList<Callable<GraphDatabaseService>>();
			for(int i = 0; i < 32; i++) {
				tasks.add(() -> { service.start(); return service.getDatabase(); });
			}
			for(var result : executor.invokeAll(tasks)) {
				assertSame(DATABASE, result.get());
			}
		}
		assertEquals(1, starts.get());
		service.stop();
		service.stop();
		assertEquals(1, stops.get());
		assertThrows(IllegalStateException.class, service::getDatabase);
		service.start();
		assertEquals(2, starts.get());
		service.stop();
	}

	@Test
	void shutdownBeforeStartupIsSafe() {
		final DatabaseService service = new DatabaseService(() -> { throw new AssertionError(); });
		assertDoesNotThrow(service::stop);
		assertThrows(IllegalStateException.class, service::getDatabase);
	}

	@Test
	void failedStartupClosesManagerAndCanRetry() {
		final AtomicInteger stops = new AtomicInteger();
		final AtomicInteger starts = new AtomicInteger();
		final DatabaseService service = new DatabaseService(() -> manager(stops, starts.getAndIncrement() == 0));
		assertThrows(IllegalStateException.class, service::start);
		assertEquals(1, stops.get());
		assertThrows(IllegalStateException.class, service::getDatabase);
		service.start();
		assertSame(DATABASE, service.getDatabase());
		service.stop();
		assertEquals(2, stops.get());
	}

	@Test
	void factoryFailureLeavesServiceStoppedAndCanRetry() {
		final AtomicInteger starts = new AtomicInteger();
		final AtomicInteger stops = new AtomicInteger();
		final DatabaseService service = new DatabaseService(() -> {
			if(starts.getAndIncrement() == 0) {
				throw new IllegalStateException("Invalid configuration");
			}
			return manager(stops, false);
		});
		assertThrows(IllegalStateException.class, service::start);
		assertThrows(IllegalStateException.class, service::getDatabase);
		assertDoesNotThrow(service::stop);
		service.start();
		assertSame(DATABASE, service.getDatabase());
		service.stop();
		assertEquals(1, stops.get());
	}

	@Test
	void sharedServiceDoesNotStartDatabaseImplicitly() {
		assertSame(DatabaseService.getInstance(), DatabaseService.getInstance());
		assertThrows(IllegalStateException.class, DatabaseService.getInstance()::getDatabase);
	}
}
