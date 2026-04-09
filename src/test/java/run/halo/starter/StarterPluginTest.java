package run.halo.starter;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import run.halo.app.extension.Scheme;
import run.halo.app.extension.SchemeManager;
import run.halo.app.plugin.PluginContext;

import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class StarterPluginTest {

    @Mock
    PluginContext context;

    @Mock
    SchemeManager schemeManager;

    @Mock
    Scheme scheme;

    @InjectMocks
    StarterPlugin plugin;

    @Test
    void contextLoads() {
        when(schemeManager.fetch(PostFavorite.GVK)).thenReturn(Optional.of(scheme));

        plugin.start();
        plugin.stop();

        verify(schemeManager).register(PostFavorite.class);
        verify(schemeManager).fetch(PostFavorite.GVK);
        verify(schemeManager).unregister(scheme);
    }
}
