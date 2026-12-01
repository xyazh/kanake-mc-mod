# kanake
一个mc forge的魔法类模组

## 超位魔法卷轴图标

8 个超位卷轴（天罚、天击、神之怒、静寂之雨、核击、黑洞、恒星、广域雷击）的物品栏图标不再绘制卷轴本体，而是绘制 **3D 立体小场景：水平法阵 + 低多边形 3D 法术实体，法阵位置与实际法术一致**。

- 法阵位置：
  - **天罚、神之怒、静寂之雨、广域雷击**：法阵在**上方**（对应云层/天花板法阵），法术效果向下，例如天罚光柱、神之怒审判之剑、静寂之雨雨滴、广域雷击闪电。
  - **天击、核击、黑洞、恒星**：法阵在**地面**，法术实体在上方。黑洞即“下方法阵 + 上方黑色球体 + 吸积环”。
- 法阵：深色圆盘 + 2 个简单圆环 + 8 根辐条/符文，水平放置；物品模型通过 `"gui"` 展示变换倾斜 30°/25°，在物品栏里呈现为椭圆
- 法术实体（低多边形 3D）：
  - 天罚：垂直光柱
  - 天击：细长光枪
  - 神之怒：宽刃审判之剑
  - 静寂之雨：下落的 3D 雨滴 + 法阵涟漪
  - 核击：蘑菇云火球 + 冲击波
  - 黑洞：黑色球体 + 吸积环
  - 恒星：发光球体 + 放射尖刺
  - 广域雷击：3D 闪电 + 落点实体
- 不再使用眼睛、月亮等图形符号
- 动画：法阵辐条/符文旋转、法阵脉冲、光柱/枪/剑浮动、雨滴下落、冲击波扩散、黑洞吸积环旋转、恒星明暗变化、闪电摆动
- 渲染器：`com.xyazh.kanake.render.ScrollItemStackRenderer`（Forge `TileEntityItemStackRenderer`）
- 概念定义：`com.xyazh.kanake.render.SuperTierScrollConcept`
- 注册：`ClientProxy#registerItemStackRenderers`，在客户端 `init` 阶段调用
- 对应物品模型 JSON 必须使用 `"parent": "builtin/entity"`，这样 `RenderItem` 才会调用物品自己的 TEISR
- 性能：每个图标约 0.5k–0.8k 顶点（实测 504–736），8 个合计约 4.9k 顶点/帧，无额外贴图/FBO
- 配置（`config/kanake.cfg` 的 `render` 分类）：
  - `scrollIconAnimated`：是否播放图标动画，默认 `true`
  - `scrollIconAnimationSpeed`：动画速度倍率，默认 `1.0`，范围 0.0–3.0（设为 0 等同于静止）
- 新增超位卷轴：在 `SuperTierScrollConcept` 添加概念、在 `ScrollItemStackRenderer#registerAll` 绑定物品、绘制对应法阵核心，并把模型 JSON 改为 `builtin/entity`

## 文档

- [渲染管线文档](docs/RENDER_PIPELINE.md)：魔法离屏渲染、泛光、手部/世界遮挡、GL 状态管理与排查

