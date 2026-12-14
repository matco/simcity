package name.matco.simcity;

import jakarta.ws.rs.ApplicationPath;

import org.glassfish.jersey.jackson.JacksonFeature;
import org.glassfish.jersey.server.ResourceConfig;

@ApplicationPath("api")
public class App extends ResourceConfig {

	public App() {
		packages("name.matco.simcity.api");
		register(JacksonFeature.class);
	}
}
