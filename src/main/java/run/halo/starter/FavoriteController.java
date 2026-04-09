package run.halo.starter;

import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.RouterFunctions;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;
import run.halo.app.core.extension.endpoint.CustomEndpoint;
import run.halo.app.extension.GroupVersion;

@Component
@RequiredArgsConstructor
public class FavoriteController implements CustomEndpoint {
    private final FavoriteService favoriteService;

    @Override
    public RouterFunction<ServerResponse> endpoint() {
        return RouterFunctions.route()
            .GET("/favorites/{postName}/status", request -> usernameOf(request)
                .flatMap(username -> favoriteService.status(username, request.pathVariable("postName")))
                .flatMap(this::ok))
            .POST("/favorites/{postName}/toggle", request -> usernameOf(request)
                .flatMap(username -> favoriteService.toggle(username, request.pathVariable("postName")))
                .flatMap(this::ok))
            .GET("/favorites", request -> usernameOf(request)
                .flatMapMany(favoriteService::list)
                .collectList()
                .flatMap(this::ok))
            .build();
    }

    @Override
    public GroupVersion groupVersion() {
        return GroupVersion.parseAPIVersion("api.halo.run/v1alpha1");
    }

    private Mono<String> usernameOf(ServerRequest request) {
        return request.principal()
            .map(principal -> principal.getName())
            .filter(username -> username != null
                && !username.isBlank()
                && !"anonymousUser".equals(username))
            .switchIfEmpty(Mono.error(new AccessDeniedException("Unauthorized")));
    }

    private Mono<ServerResponse> ok(Object body) {
        return ServerResponse.ok()
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(body);
    }
}
