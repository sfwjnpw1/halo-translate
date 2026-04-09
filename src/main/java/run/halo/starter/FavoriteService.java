package run.halo.starter;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import run.halo.app.core.extension.content.Post;
import run.halo.app.extension.Metadata;
import run.halo.app.extension.ReactiveExtensionClient;

@Service
@RequiredArgsConstructor
public class FavoriteService {
    private final ReactiveExtensionClient client;

    public Mono<FavoriteResponse> toggle(String username, String postName) {
        requireUsername(username);
        String normalizedPostName = normalizePostName(postName);
        return client.fetch(Post.class, normalizedPostName)
            .switchIfEmpty(Mono.error(new IllegalArgumentException("Post not found: " + normalizedPostName)))
            .flatMap(post -> findFavorite(username, normalizedPostName)
                .flatMap(existing -> client.delete(existing)
                    .thenReturn(toResponse(existing, false)))
                .switchIfEmpty(createFavorite(username, post).map(favorite -> toResponse(favorite, true))));
    }

    public Mono<FavoriteResponse> status(String username, String postName) {
        requireUsername(username);
        String normalizedPostName = normalizePostName(postName);
        return client.fetch(Post.class, normalizedPostName)
            .switchIfEmpty(Mono.error(new IllegalArgumentException("Post not found: " + normalizedPostName)))
            .flatMap(post -> findFavorite(username, normalizedPostName)
                .map(favorite -> toResponse(favorite, true))
                .switchIfEmpty(Mono.just(toResponseFromPost(post, false))));
    }

    public Flux<FavoriteResponse> list(String username) {
        requireUsername(username);
        return client.list(PostFavorite.class,
                favorite -> username.equals(specOf(favorite).getUsername()),
                Comparator.comparing((PostFavorite favorite) -> specOf(favorite).getFavoritedAt()).reversed())
            .map(favorite -> toResponse(favorite, true));
    }

    private Mono<PostFavorite> createFavorite(String username, Post post) {
        PostFavorite favorite = new PostFavorite();
        favorite.setMetadata(buildMetadata(username, post.getMetadata().getName()));
        favorite.setSpec(buildSpec(username, post));
        return client.create(favorite);
    }

    private Mono<PostFavorite> findFavorite(String username, String postName) {
        String favoriteName = buildFavoriteName(username, postName);
        return client.fetch(PostFavorite.class, favoriteName);
    }

    private Metadata buildMetadata(String username, String postName) {
        Metadata metadata = new Metadata();
        metadata.setName(buildFavoriteName(username, postName));
        Map<String, String> labels = new HashMap<>();
        labels.put(PostFavorite.USERNAME_LABEL, username);
        labels.put(PostFavorite.POST_NAME_LABEL, postName);
        metadata.setLabels(labels);
        return metadata;
    }

    private PostFavorite.PostFavoriteSpec buildSpec(String username, Post post) {
        PostFavorite.PostFavoriteSpec spec = new PostFavorite.PostFavoriteSpec();
        spec.setUsername(username);
        spec.setPostName(post.getMetadata().getName());
        spec.setFavoritedAt(Instant.now());
        spec.setPostTitle(post.getSpec().getTitle());
        spec.setPostPermalink(post.getStatusOrDefault().getPermalink());
        spec.setPostCover(post.getSpec().getCover());
        spec.setPostExcerpt(resolveExcerpt(post));
        return spec;
    }

    private FavoriteResponse toResponse(PostFavorite favorite, boolean favorited) {
        PostFavorite.PostFavoriteSpec spec = specOf(favorite);
        return new FavoriteResponse(
            spec.getPostName(),
            spec.getPostTitle(),
            spec.getPostPermalink(),
            spec.getPostCover(),
            spec.getPostExcerpt(),
            spec.getFavoritedAt(),
            favorited
        );
    }

    private FavoriteResponse toResponseFromPost(Post post, boolean favorited) {
        return new FavoriteResponse(
            post.getMetadata().getName(),
            post.getSpec().getTitle(),
            post.getStatusOrDefault().getPermalink(),
            post.getSpec().getCover(),
            resolveExcerpt(post),
            null,
            favorited
        );
    }

    private String resolveExcerpt(Post post) {
        if (post.getStatusOrDefault().getExcerpt() != null && !post.getStatusOrDefault().getExcerpt().isBlank()) {
            return post.getStatusOrDefault().getExcerpt();
        }
        if (post.getSpec().getExcerpt() != null && post.getSpec().getExcerpt().getRaw() != null) {
            return post.getSpec().getExcerpt().getRaw();
        }
        return "";
    }

    private PostFavorite.PostFavoriteSpec specOf(PostFavorite favorite) {
        if (favorite.getSpec() == null) {
            favorite.setSpec(new PostFavorite.PostFavoriteSpec());
        }
        return favorite.getSpec();
    }

    private String buildFavoriteName(String username, String postName) {
        String userPart = sanitize(username);
        String postPart = sanitize(postName);
        String readablePart = (userPart + "-" + postPart).replaceAll("-+", "-");
        if (readablePart.isBlank()) {
            readablePart = "favorite";
        }
        if (readablePart.length() > 40) {
            readablePart = readablePart.substring(0, 40).replaceAll("-+$", "");
        }
        return readablePart + "-" + shortHash(username + "\n" + postName);
    }

    private String sanitize(String value) {
        return value == null ? "" : value.toLowerCase().replaceAll("[^a-z0-9-]+", "-").replaceAll("^-+|-+$", "");
    }

    private String normalizePostName(String postName) {
        if (postName == null || postName.isBlank()) {
            throw new IllegalArgumentException("Post name must not be blank");
        }
        return postName.trim();
    }

    private String shortHash(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder();
            for (int index = 0; index < 6; index++) {
                builder.append(String.format("%02x", digest[index]));
            }
            return builder.toString();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 not available", exception);
        }
    }

    private void requireUsername(String username) {
        if (username == null || username.isBlank() || "anonymousUser".equals(username)) {
            throw new AccessDeniedException("Unauthorized");
        }
    }
}
