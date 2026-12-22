package ma.ensmarrakech.benchmark;

import java.util.NoSuchElementException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import org.glassfish.jersey.server.ResourceConfig;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

@Component
class JerseyConfiguration extends ResourceConfig {
    JerseyConfiguration() {
        register(CatalogueResource.class);
        register(CatalogueErrors.class);
    }

    public static class CatalogueErrors implements ExceptionMapper<RuntimeException> {
        @Override
        public Response toResponse(RuntimeException error) {
            int code = switch (error) {
                case WebApplicationException request -> request.getResponse().getStatus();
                case NoSuchElementException ignored -> 404;
                case DataIntegrityViolationException ignored -> 409;
                case IllegalArgumentException ignored -> 400;
                default -> 500;
            };
            return Response.status(code).build();
        }
    }
}
