# post-favorites

Halo 2.x 文章收藏插件，提供“登录用户收藏文章”的最小闭环。

当前已经完成：

- 后端自定义扩展模型 `PostFavorite`
- 收藏 / 取消收藏接口
- 查询单篇文章收藏状态接口
- 当前登录用户收藏列表接口
- Halo 控制台页面，可直接查看和操作收藏记录

## 功能说明

插件面向“已登录用户”工作。

支持以下能力：

- 收藏指定文章
- 取消收藏指定文章
- 查询某篇文章是否已收藏
- 查看当前用户自己的收藏列表

收藏记录会以自定义扩展资源的形式保存在 Halo 中，按用户和文章唯一约束生成资源名，避免重复收藏。

## API

插件注册了 `CustomEndpoint`，接口相对路径为：

- `GET /favorites`
- `GET /favorites/{postName}/status`
- `POST /favorites/{postName}/toggle`

实际挂载在 `api.halo.run/v1alpha1` 组下，因此前端调用路径为：

- `/apis/api.halo.run/v1alpha1/favorites`
- `/apis/api.halo.run/v1alpha1/favorites/{postName}/status`
- `/apis/api.halo.run/v1alpha1/favorites/{postName}/toggle`

## 控制台页面

UI 已接入 Halo Console，新页面路径：

- `内容 -> 我的收藏`

页面支持：

- 刷新当前用户收藏列表
- 输入 `postName` 查询收藏状态
- 一键切换收藏 / 取消收藏
- 从列表中回填文章到操作区

## 本地开发

需要：

1. JDK 21
2. Node 20+
3. pnpm 9
4. Docker（可选，用于本地 Halo 开发）

安装依赖并构建：

```bash
./gradlew pnpmInstall
./gradlew build
```

如果你要直接跑 Halo DevTools：

```bash
./gradlew haloServer
```

## 后续建议

当前版本已经能作为 MVP 使用。如果下一步要接到前台主题，建议按这个顺序扩展：

1. 文章详情页增加收藏按钮
2. 页面加载时查询收藏状态
3. 点击按钮调用 `toggle`
4. 用返回结果实时更新按钮文案和样式
5. 再考虑收藏数统计、公开收藏页、收藏夹分组等能力
