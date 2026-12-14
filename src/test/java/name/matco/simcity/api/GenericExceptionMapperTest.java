package name.matco.simcity.api;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;

import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;

import org.junit.jupiter.api.Test;

class GenericExceptionMapperTest {
	private final GenericExceptionMapper mapper = new GenericExceptionMapper();

	@Test
	void preservesNotFoundStatus() {
		try(var response = mapper.toResponse(new NotFoundException())) {
			assertEquals(404, response.getStatus());
			assertEquals(Map.of("message", "Not Found"), response.getEntity());
		}
	}

	@Test
	void preservesProtocolHeaders() {
		try(var response = mapper.toResponse(new WebApplicationException(Response.status(429).header("Retry-After", "60").build()))) {
			assertEquals(429, response.getStatus());
			assertEquals("60", response.getHeaderString("Retry-After"));
		}
	}

	@Test
	void preservesExplicitResponseBody() {
		final Response original = Response.status(400).entity(Map.of("message", "Invalid input")).build();
		assertSame(original, mapper.toResponse(new WebApplicationException(original)));
		original.close();
	}

	@Test
	void hidesUnexpectedFailureDetails() {
		try(var response = mapper.toResponse(new IllegalStateException("Secret database path"))) {
			assertEquals(500, response.getStatus());
			assertEquals(Map.of("message", "Internal server error"), response.getEntity());
		}
	}
}
