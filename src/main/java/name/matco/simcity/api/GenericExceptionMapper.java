package name.matco.simcity.api;

import java.util.Collections;

import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Provider
public class GenericExceptionMapper implements ExceptionMapper<Throwable> {
	private static final Logger LOGGER = LogManager.getLogger(GenericExceptionMapper.class);

	@Override
	public Response toResponse(final Throwable exception) {
		if(exception instanceof WebApplicationException webException) {
			final Response response = webException.getResponse();
			if(response.hasEntity()) {
				return response;
			}
			return Response.fromResponse(response)
				.type(MediaType.APPLICATION_JSON)
				.entity(Collections.singletonMap("message", response.getStatusInfo().getReasonPhrase()))
				.build();
		}
		LOGGER.error("Unexpected request failure", exception);
		return Response.serverError()
			.type(MediaType.APPLICATION_JSON)
			.entity(Collections.singletonMap("message", "Internal server error"))
			.build();
	}
}
