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

## 魔力接收器 / 魔力发射器

- 共 6 个方块：魔力接收器 I/II/III、魔力发射器 I/II/III。必须放在 `IManaStorage` 实例的上下左右前后六个相邻位置；放置时会自动检测相邻容器，并用 `facing` 状态让模型朝向容器，六个方向都有对应的模型旋转。
- `绑定水晶`：第一次右键连接器记录位置（保存在物品 NBT），第二次右键另一个同级、异类连接器建立双向连接并清除记录。每个连接器可建立多条连接；潜行右键清除记录。
- 等级数据：

| 等级 | 最大连接数 | 每连接传输速度 | 无损范围 | 最大连接距离 |
|---|---|---|---|---|
| I | 1 | 40 魔力/秒 | 8 格 | 16 格 |
| II | 2 | 160 魔力/秒 | 24 格 | 48 格 |
| III | 4 | 640 魔力/秒 | 64 格 | 128 格 |

- 传输：发射器每 tick 从相邻存储提取魔力（检查 `IManaStorage#canWork`、`IManaStorage#canExtract`），接收器将其写入相邻存储（检查 `IManaStorage#canWork`）。超过无损范围后效率线性下降，达到最大连接距离时损耗 100%，因此最大距离处不能建立连接。
- 渲染：发射器与接收器之间用 TESR 绘制淡半透明连线；流动光点使用 `SimpleParticle`，进入现有 `MAGIC_FBO` 离屏魔法层并自动获得泛光。
- 模型复用 `mana_core`、`mono_top`、`mono_left`、`pure_glass` 材质，结构参照 `BlockManaStorage`。
- 等级模型：I/II/III 主体宽度约 8.8/10.4/12.0 格、高度约 6.2/8.1/9.2 格；不再使用整块底座板，短柱体直接贴在魔力容器一侧，发射头朝外，等级越高装饰环和散热鳍越多；传输线与粒子统一使用洋红/紫色系。

## 魔力分析仪

- 方块内部魔力容量 200；每次分析在启动时消耗 50 魔力，处理时间 200 tick（10 秒）。
- 交互：右击放入一个物品；空手右击取出一个产物（没有产物时取回输入物品）。输出槽也会被漏斗提取，输入槽可被漏斗插入。
- 输入/产物物品会悬浮显示在机器上方。机器内只要还有任意物品（输入或产物），就不会接受新的输入，必须先取空。
- 产物物品：`ice_concept`、`fire_concept`、`speed_concept`、`magic_concept`、`spacetime_concept`、`quantity_concept`、`opposite_concept`，对应冰/火/速度/魔法/时空/数量/相反的概念。
- 配方格式：`<输入>|<产物>*数量,<产物>*数量`。
  - 输入可以是 `<minecraft:物品>`、`<kanake:物品>` 或其他模组物品。
  - 输入也可以是 `<ore:矿辞名>`，用于分析其他模组或矿辞统一的物品。
  - 数量的整数部分必定产出，小数部分表示额外产出一个的概率，例如 `*2.5` 表示 2 个必定产出 + 50% 概率额外 1 个。
- 配方位于 `config/kanake.cfg` 的 `[mana_analyzer]` 分类下的 `S:recipes` 列表。
- 该列表是完整的配方表：添加一行添加配方，修改一行修改配方，删除一行删除配方。修改后重启游戏/服务器生效。

示例：

```text
[mana_analyzer]
S:recipes <
    <ore:shardIce>|<kanake:ice_concept>*0.5
    <minecraft:ice>|<kanake:ice_concept>*1.0
    <minecraft:ender_pearl>|<kanake:magic_concept>*1.0,<kanake:spacetime_concept>*0.5
>
```

## 台座配方配置

`MonoRecipes` 的基础配方也已迁移到 `config/kanake.cfg` 的 `[mono_recipes]` 分类：

```text
[mono_recipes]
S:recipes <
    <ore:gemHarmoniumCrystal>|<ore:shardFire>,<ore:shardFire>,<ore:shardFire>,<ore:shardFire>|<kanake:harmonium_crystal_fire>
    <kanake:ws_ingot>|<ore:dustMagic>|<kanake:ws_magic_ingot>
>
```

- 格式：`<核心物品>|<输入1>,<输入2>,...|<产物>`
- 该列表是完整配方表：添加一行增加配方，修改一行修改配方，删除一行删除配方。
- 修改后重启游戏/服务器生效。

## 魔力换能器

- 方块：`mana_converter`（魔力换能器）。
- 接受 Forge Energy（FE）、RedstoneFlux（RF）和 IC2 EU，转换比例：`1 魔力 = 120 FE = 120 RF = 30 EU`。
- 内部 FE 等价缓存 240000（= 2000 魔力 × 120 FE）；最大输入速率 240000 FE/tick / 240000 RF/tick / 60000 EU/tick；内部魔力缓存 2000。
- RF 通过 RedstoneFlux API 接入，EU 通过 IC2 `IEnergySink` 接入；未安装对应模组时不会加载相关兼容层。
- 每 tick 自动把内部魔力推入相邻的 `IManaStorage`；未被接收的魔力会留在内部缓存。
- 内部魔力也可以被相邻的魔力发射器或魔力容器提取；外部不能向它输入魔力。
- 只接收 FE / RF / EU，不向外输出 FE / RF / EU。

## 魔力分析仪工作特效

- 分析仪运行时，TESR 会在悬浮物品周围绘制两层反向旋转的魔力环、淡紫色光柱和环绕光点。
- 特效只在 `TileManaAnalyzer#isRunning()` 为真时显示，不产生额外服务端粒子或网络同步。

## 植物催生器

- 方块：`plant_accelerator`（植物催生器）。
- 内部魔力容量：**200**；工作时每 tick 消耗 **5 魔力**。
- 顶部是平面结构：外圈机器边框，中间为湿润耕地材质，可以直接种植作物。
- 每 10 秒调用一次作物的 `Block#updateTick`，保留原版作物的光照/随机成长判定。
- 作物成熟后自动收获，并将作物重置为初始生长阶段。
- 收获物优先插入相邻的 `IItemHandler` 或 `IInventory` 容器；容器已满或不存在时，生成掉落物。
- 默认开启；相邻红石信号存在时暂停工作。

## 文档

- [渲染管线文档](docs/RENDER_PIPELINE.md)：魔法离屏渲染、泛光、手部/世界遮挡、GL 状态管理与排查

