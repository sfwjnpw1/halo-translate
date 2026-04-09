package run.halo.starter;

import java.time.Instant;

public record FavoriteResponse(
    String postName,
    String title,
    String permalink,
    String cover,
    String excerpt,
    Instant favoritedAt,
    boolean favorited
) {}
