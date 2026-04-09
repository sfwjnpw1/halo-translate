package run.halo.starter;

import org.springframework.stereotype.Component;
import run.halo.app.extension.SchemeManager;
import run.halo.app.plugin.BasePlugin;
import run.halo.app.plugin.PluginContext;

@Component
public class StarterPlugin extends BasePlugin {
    private final SchemeManager schemeManager;

    public StarterPlugin(PluginContext pluginContext, SchemeManager schemeManager) {
        super(pluginContext);
        this.schemeManager = schemeManager;
    }

    @Override
    public void start() {
        schemeManager.register(PostFavorite.class);
        System.out.println("文章收藏插件启动成功！");
    }

    @Override
    public void stop() {
        schemeManager.fetch(PostFavorite.GVK).ifPresent(schemeManager::unregister);
        System.out.println("文章收藏插件停止！");
    }
}
