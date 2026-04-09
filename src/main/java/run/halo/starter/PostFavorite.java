package run.halo.starter;

import java.time.Instant;
import lombok.Data;
import run.halo.app.extension.AbstractExtension;
import run.halo.app.extension.GVK;
import run.halo.app.extension.GroupVersionKind;

@Data
@GVK(
    group = PostFavorite.GROUP,
    version = PostFavorite.VERSION,
    kind = PostFavorite.KIND,
    plural = "postfavorites",
    singular = "postfavorite"
)
public class PostFavorite extends AbstractExtension {
    public static final String GROUP = "favorites.halo.run";
    public static final String VERSION = "v1alpha1";
    public static final String KIND = "PostFavorite";
    public static final GroupVersionKind GVK = GroupVersionKind.fromExtension(PostFavorite.class);
    public static final String USERNAME_LABEL = "favorites.halo.run/username";
    public static final String POST_NAME_LABEL = "favorites.halo.run/post-name";

    private PostFavoriteSpec spec;

    public PostFavorite() {
        setApiVersion(GROUP + "/" + VERSION);
        setKind(KIND);
    }

    @Data
    public static class PostFavoriteSpec {
        private String username;
        private String postName;
        private Instant favoritedAt;
        private String postTitle;
        private String postPermalink;
        private String postCover;
        private String postExcerpt;
    }
}
