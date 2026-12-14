package name.matco.simcity;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

@WebListener
public class DatabaseContextListener implements ServletContextListener {
	@Override
	public void contextInitialized(final ServletContextEvent event) {
		DatabaseService.getInstance().start();
	}

	@Override
	public void contextDestroyed(final ServletContextEvent event) {
		DatabaseService.getInstance().stop();
	}
}
