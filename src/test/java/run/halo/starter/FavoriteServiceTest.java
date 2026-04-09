package run.halo.starter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import run.halo.app.core.extension.content.Post;
import run.halo.app.extension.Metadata;
import run.halo.app.extension.ReactiveExtensionClient;

@ExtendWith(MockitoExtension.class)
class FavoriteServiceTest {

    @Mock
    ReactiveExtensionClient client;

    @InjectMocks
    FavoriteService favoriteService;

    @Test
    void shouldCreateFavoriteWhenToggleAndFavoriteDoesNotExist() {
        Post post = post("文章标题", "hello-world");

        when(client.fetch(Post.class, "hello-world")).thenReturn(Mono.just(post));
        when(client.fetch(eq(PostFavorite.class), any())).thenReturn(Mono.empty());
        when(client.create(any(PostFavorite.class))).thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

        StepVerifier.create(favoriteService.toggle("kim", "hello-world"))
            .assertNext(response -> {
                assertEquals("hello-world", response.postName());
                assertEquals("文章标题", response.title());
                assertTrue(response.favorited());
            })
            .verifyComplete();

        ArgumentCaptor<PostFavorite> captor = ArgumentCaptor.forClass(PostFavorite.class);
        verify(client).create(captor.capture());
        PostFavorite created = captor.getValue();
        assertEquals("kim", created.getSpec().getUsername());
        assertEquals("hello-world", created.getSpec().getPostName());
        assertTrue(created.getMetadata().getName().startsWith("kim-hello-world-"));
        assertEquals("kim", created.getMetadata().getLabels().get(PostFavorite.USERNAME_LABEL));
        assertEquals("hello-world", created.getMetadata().getLabels().get(PostFavorite.POST_NAME_LABEL));
    }

    @Test
    void shouldReturnUnfavoritedStatusWhenFavoriteDoesNotExist() {
        Post post = post("测试文章", "post-1");

        when(client.fetch(Post.class, "post-1")).thenReturn(Mono.just(post));
        when(client.fetch(eq(PostFavorite.class), any())).thenReturn(Mono.empty());

        StepVerifier.create(favoriteService.status("kim", "post-1"))
            .assertNext(response -> {
                assertEquals("post-1", response.postName());
                assertEquals("测试文章", response.title());
                assertEquals(false, response.favorited());
            })
            .verifyComplete();
    }

    @Test
    void shouldListCurrentUsersFavorites() {
        PostFavorite favorite = favorite("kim", "post-2", "第二篇");

        when(client.list(eq(PostFavorite.class), any(), any())).thenReturn(Flux.just(favorite));

        StepVerifier.create(favoriteService.list("kim"))
            .assertNext(response -> {
                assertEquals("post-2", response.postName());
                assertEquals("第二篇", response.title());
                assertTrue(response.favorited());
            })
            .verifyComplete();
    }

    private Post post(String title, String name) {
        Post post = new Post();
        Metadata metadata = new Metadata();
        metadata.setName(name);
        post.setMetadata(metadata);

        Post.PostSpec spec = new Post.PostSpec();
        spec.setTitle(title);
        Post.Excerpt excerpt = new Post.Excerpt();
        excerpt.setRaw(title + " 摘要");
        spec.setExcerpt(excerpt);
        post.setSpec(spec);

        Post.PostStatus status = new Post.PostStatus();
        status.setPermalink("/posts/" + name);
        post.setStatus(status);
        return post;
    }

    private PostFavorite favorite(String username, String postName, String title) {
        PostFavorite favorite = new PostFavorite();
        Metadata metadata = new Metadata();
        metadata.setName(username + "-" + postName);
        favorite.setMetadata(metadata);

        PostFavorite.PostFavoriteSpec spec = new PostFavorite.PostFavoriteSpec();
        spec.setUsername(username);
        spec.setPostName(postName);
        spec.setPostTitle(title);
        favorite.setSpec(spec);
        return favorite;
    }
}
