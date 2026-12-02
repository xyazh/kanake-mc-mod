# Kanake 渲染管线文档

本文档描述当前版本（0.5.10.beta）魔法特效的渲染管线：模式选择、离屏层、泛光、HUD 合成、手部/世界遮挡、GL 状态管理，以及已知限制和排查方法。

> 文档中的默认值以 `com.xyazh.kanake.common.ConfigLoader` 为准。修改配置后需要重启游戏。

---

## 1. 快速配置

配置文件：`config/kanake.cfg`，分类 `render`。

```ini
render {
    S:magicRenderMode=auto
    B:bloomEnabled=true
    D:bloomIntensity=1.0
    D:bloomRadius=1.0
    I:bloomIterations=10
    D:magicBrightness=2.3
    B:brightenWhenNoBloom=true
    D:noBloomBrightness=2.0
    B:magicAdditive=false
}
```

| 配置 | 默认 | 范围 | 说明 |
|---|---|---|---|
| `magicRenderMode` | `auto` | `legacy` / `offscreen` / `auto` | 魔法渲染模式，见第 2 节 |
| `bloomEnabled` | `true` | 布尔 | 是否启用离屏泛光（legacy 始终没有泛光） |
| `bloomIntensity` | `1.0` | 0.0 – 3.0 | 泛光加法叠加的强度 |
| `bloomRadius` | `1.0` | 0.5 – 3.0 | 模糊采样半径倍率 |
| `bloomIterations` | `10` | 1 – 16 | ping-pong 模糊迭代次数 |
| `magicBrightness` | `2.3` | 0.5 – 3.0 | 魔法颜色亮度倍率 |
| `brightenWhenNoBloom` | `true` | 布尔 | 没有泛光时是否自动提亮魔法 |
| `noBloomBrightness` | `2.0` | 1.0 – 3.0 | 没有泛光时的额外亮度倍率 |
| `magicAdditive` | `false` | 布尔 | 魔法层是否加法叠加到世界；`false` 为正常 alpha 覆盖（不叠加世界颜色） |
| `scrollIconAnimated` | `true` | 布尔 | 超位卷轴物品栏图标是否播放法阵/法术核心动画 |
| `scrollIconAnimationSpeed` | `1.0` | 0.0 – 3.0 | 超位卷轴图标动画速度倍率；0 等同于静止 |

超位卷轴物品栏图标使用独立的轻量 3D 程序化渲染器，不进入本页的离屏魔法/泛光管线，也不写入 `MAGIC_FBO`。每个图标由“水平法阵 + 低多边形 3D 法术实体”组成，法阵位置与实际法术一致：天罚/神之怒/静寂之雨/广域雷击的法阵在云层或天花板上，效果向下；天击/核击/黑洞/恒星的法阵在地面，效果向上。每个图标约 0.5k–0.8k 顶点（实测 504–736），8 个合计约 4.9k 顶点/帧。动画只是按时间重建这些顶点，额外开销很低；如需完全静止，可设置 `scrollIconAnimated=false` 或 `scrollIconAnimationSpeed=0`。

启动时日志会输出实际生效值：

```
Finished loading config. magicRenderMode=auto, bloomEnabled=true, ...
Magic render mode: auto, OptiFine shaders=true, offscreen=true
```

---

## 2. 渲染模式

### 2.1 `legacy`

保持最原始的行为：粒子直接绘制到当前世界帧缓冲。

- 通过 `RenderWorldLastEvent` 进入世界渲染管线；
- 没有离屏层，没有泛光；
- 会经过 OptiFine 的 gbuffers/composite（有光影时颜色/alpha 可能被光影改变）；
- 亮度补偿：
  - `magicBrightness * (brightenWhenNoBloom ? noBloomBrightness : 1.0)`；
  - 第一遍正常 alpha 绘制粒子；
  - 若亮度 > 1，再绘制一遍粒子，使用 `GL_CONSTANT_ALPHA, GL_ONE` + `glBlendColor(0,0,0,strength)` 加法提亮；
  - `strength = min(1, brightness - 1)`。

### 2.2 `offscreen`

把魔法粒子绘制到独立的 `MAGIC_FBO`，在 HUD 阶段合成到最终画面。

- 不进入 OptiFine 的 gbuffers/composite，颜色/alpha 完全由本模组控制；
- 保留世界深度遮挡（见第 6 节）；
- 可选泛光（见第 5 节）；
- 启动时如果 `MAGIC_FBO`/`MAGIC_SHADER` 不可用，自动回退 legacy。

### 2.3 `auto`

**优先 offscreen**：

- 只要离屏资源可用且没有发生运行时错误，就使用 offscreen（无论是否安装 OptiFine）；
- 初始化失败（FBO/shader 不可用）或离屏渲染抛异常时，设置 `offscreenMagicFailed = true`，后续帧回退 legacy；
- 回退后本次游戏会话不再尝试 offscreen（重启后重新尝试）。

---

## 3. 渲染顺序

```
ClientTickEvent(END)
  └─ SimpleParticle.onUpdate()

RenderWorldLastEvent
  ├─ spawnEntityParticles(partialTicks)
  ├─ [offscreen / auto]
  │    ├─ MAGIC_FBO.renderToFramebufferStart()
  │    ├─ MAGIC_FBO.copyDepthFrom(previousFramebuffer)
  │    ├─ beginOptiFineBypass()
  │    ├─ foreachPostRenderTask(true)
  │    ├─ renderParticles(partialTicks)
  │    ├─ endOptiFineBypass()
  │    ├─ MAGIC_FBO.renderToFramebufferEnd()
  │    ├─ pendingMagicLayer = MAGIC_FBO
  │    └─ pendingBloom = bloomEnabled ? renderBloomFrame(MAGIC_FBO) : null
  ├─ [legacy]
  │    ├─ foreachPostRenderTask(true)
  │    └─ renderParticles(partialTicks, max(0, legacyBrightness - 1))
  └─ finally: 恢复 GL/纹理/固定管线状态

RenderHandEvent（手部渲染之前）
  └─ [非 OptiFine] HAND_MASK_FBO.copyColorFrom(当前帧缓冲颜色)

RenderGameOverlayEvent.Pre(ALL)（HUD 元素之前）
  ├─ 取出 pendingMagicLayer / pendingBloom（TTL 500ms）
  ├─ 使用当前绑定帧缓冲；若为 0 则绑定 MC.getFramebuffer()
  ├─ sceneTexture = MC.getFramebuffer().framebufferTexture
  ├─ drawMagicLayerToScreen(magic, offscreenBrightness, sceneTexture, ...)
  ├─ drawBloomToScreen(bloom, magic, sceneTexture, bloomIntensity, ...)
  └─ finally: 恢复 GL/纹理/固定管线状态
```

关键点：

- `RenderWorldLastEvent` 在 Forge 的 `renderWorldPass` 中位于 "hand" 渲染之前；
- `RenderGameOverlayEvent.Pre(ALL)` 在 HUD 元素绘制之前，因此魔法/泛光位于物品栏、血条等 HUD 之下；
- 离屏层在 HUD 阶段合成，避免被 OptiFine 的 composite 覆盖。

---

## 4. 离屏魔法层（offscreen / auto）

### 4.1 FBO

| FBO | 构造 | 用途 |
|---|---|---|
| `MAGIC_FBO` | `new FramebufferExample(true, true)` | 魔法颜色（RGBA8）+ 可采样深度纹理（`GL_DEPTH_COMPONENT24`） |
| `HAND_MASK_FBO` | `new FramebufferExample(false, 1.0f, GL_LINEAR)` | 手部渲染前的世界颜色副本（无 OptiFine 的手部遮罩） |
| `LIGHT_FBO` | `new FramebufferExample(false, 0.5f, GL_LINEAR)` | 泛光提取/降采样目标 |
| `PONG_FBO` | `new FramebufferExample(false, 0.25f, GL_LINEAR)` | ping-pong 模糊目标 |

所有 FBO 的尺寸随 `MC.displayWidth/Height` 变化自动重建；纹理 wrap 为 `GL_CLAMP_TO_EDGE`（见第 8 节）。

### 4.2 世界深度

`renderOffscreenMagic(partialTicks, previousFramebuffer)`：

1. 清空 `MAGIC_FBO`（透明黑 + 深度 1）；
2. `copyDepthFrom(previousFramebuffer)`：
   - `previousFramebuffer` 是 `RenderWorldLastEvent` 入口的当前绑定 FBO（世界渲染目标）；
   - `glBlitFramebuffer(..., GL_DEPTH_BUFFER_BIT, GL_NEAREST)` 把世界深度复制到 `MAGIC_FBO` 的深度纹理；
   - 源为 MSAA 时深度 blit 失败，返回 false，记录一次警告，退化为无世界遮挡；
3. 渲染粒子/后置任务到 `MAGIC_FBO`，深度测试使用复制来的世界深度；
4. 结束并恢复 FBO 绑定。

### 4.3 OptiFine 绕过

离屏渲染期间通过反射临时：

```java
Shaders.isRenderingWorld = false;
Shaders.useProgram(Shaders.ProgramNone);
```

结束后恢复 `activeProgram` 和 `isRenderingWorld`。这样 Tessellator 绘制不会被 OptiFine 的 gbuffers program 处理（避免 gamma/光照/纹理采样把颜色压暗或染色）。

OptiFine 未被安装或未启用光影时，反射失败会静默跳过，不影响离屏渲染。

### 4.4 粒子格式

- 粒子通过 `DefaultVertexFormats.PARTICLE_POSITION_TEX_COLOR_LMAP` 绘制；
- `SimpleParticle` 的视觉粒子一般为 alpha=1、fullbright lightmap；
- `WideLightningWorldRenderer` 在同一个粒子 pass 中绘制。

---

## 5. 泛光管线

### 5.1 生成

`pendingBloom = renderBloomFrame(MAGIC_FBO)`（仅 `bloomEnabled=true` 且泛光 shader 可用）：

1. 绑定 `MAGIC_FBO` 颜色纹理到 `GL_TEXTURE0`；
2. `EFFECT_SHADER`（`effect.frag`）把 `MAGIC_FBO` 采样到 `LIGHT_FBO`（0.5x）；
3. `fboPingPong(LIGHT_FBO)`：
   - 在 `LIGHT_FBO`（0.5x）与 `PONG_FBO`（0.25x）之间来回模糊；
   - 迭代次数 = `bloomIterations`（1–16）；
   - `pong.frag` 使用 `bloomRadius` 控制偏移，并把采样 UV 钳制到半像素范围；
4. 返回模糊后的泛光 FBO（`LIGHT_FBO` 或 `PONG_FBO`）。

### 5.2 合成

`drawBloomToScreen(bloom, magic, sceneTexture, bloomIntensity, ...)`：

- 绑定泛光纹理到 unit0，`MAGIC_FBO` 深度纹理到 unit1，`HAND_MASK_FBO`/`sceneTexture` 到 unit2/3（按需）；
- `window.frag`：
  - 输出 `vec4(bloom.rgb * intensity * visible, 0.0)`；
  - alpha 固定 0：即使混合状态退化也不会遮挡屏幕；
  - `gl_FragDepth = magicDepth`，配合主帧缓冲深度测试；
- 混合：`GL_ONE, GL_ONE`（纯加法）；
- 手部遮罩/深度可见性同时作用于泛光。

### 5.3 边缘

- `Framebuffer` 的纹理 wrap 从 `GL_CLAMP`（10496）修正为 `GL_CLAMP_TO_EDGE`（33071），并在每次 `bindFramebufferTexture()` 时用原生 GL 强制设置；
- `pong.frag` 对采样坐标做半像素 clamp，避免屏幕边缘采样越界/取 0；
- 这样屏幕边缘的泛光会保留边缘像素能量，而不是发暗/消失。

---

## 6. 世界深度与手部遮挡

### 6.1 世界几何遮挡

- `MAGIC_FBO` 带可采样深度纹理；
- `copyDepthFrom` 在 `RenderWorldLastEvent` 时复制世界深度；
- 粒子渲染到 `MAGIC_FBO` 时用该深度做测试，被地形/建筑挡住的粒子不会写入颜色；
- HUD 合成时 `magic.frag` / `window.frag` 写入 `gl_FragDepth = magicDepth`，并在主帧缓冲上启用 `GL_DEPTH_TEST`（`GL_LEQUAL`、`depthMask(false)`）。

因此在正常（非 MSAA 源）情况下，世界几何能正确遮挡魔法和泛光。

### 6.2 手部/手持物品遮挡

手部渲染发生在 `RenderWorldLastEvent` 之后（"hand" 阶段），主帧缓冲的深度在 HUD 阶段可能已经被清空，因此分两条路径处理。

#### 有 OptiFine（光影）

- 通过反射读取 `net.optifine.shaders.Shaders.dfbDepthTextures[2]`（即 `depthtex2`，手部深度纹理）；
- 绑定到纹理单元 2，`magic.frag` / `window.frag` 采样：
  ```glsl
  float handDepth = texture2D(handDepthTex, texCoords).r;
  visible = step(magicDepth, handDepth + 0.00001);
  ```
- 如果 `depthtex2` 不可用（`dfbDepthTextures[2] <= 0`），退化为依赖主帧缓冲深度测试（OptiFine 下通常有效）。

#### 无 OptiFine

诊断确认：HUD 阶段当前/vanilla 主帧缓冲深度均为 `1.0`（手部渲染后深度被清空），因此深度测试无法遮挡手部。改用颜色差异遮罩：

1. `RenderHandEvent`（手部渲染之前）：
   - 把当前帧缓冲颜色复制到 `HAND_MASK_FBO`（`copyColorFrom`，`glBlitFramebuffer(GL_COLOR_BUFFER_BIT)`）；
   - 此时主画面是"没有手部的世界"；
2. vanilla 正常渲染手部到主画面（本模组不重复调用 `renderHand`，所以不会影响手部位置）；
3. HUD 合成时：
   - `HAND_MASK_FBO` = 手部前世界颜色；
   - `sceneTexture` = 主帧缓冲颜色（世界 + 手部）；
   - 逐像素比较 RGB，差异 > `0.002` 的像素即为手部/手持物品区域；
   - `visible = 1 - step(0.002, diff)`，魔法和泛光在该区域输出 0。

注意事项：

- 手部与背景颜色完全相同的极少数像素可能漏遮；
- 手部渲染之后、HUD 之前的其它渲染（天气等）如果改变了画面，也可能被计入遮罩，遮罩范围可能略大；
- 差异遮罩只在无 OptiFine 时启用；有 OptiFine 时使用 `depthtex2`/主深度。

### 6.3 物品栏

合成发生在 `RenderGameOverlayEvent.Pre(ALL)`，早于 HUD 元素绘制，因此物品栏/血条等 HUD 始终位于魔法层之上，不会被遮挡。

---

## 7. 亮度模型

### 7.1 offscreen / auto

- 魔法层亮度：
  ```text
  brightness = magicBrightness
             * (!bloomEnabled && brightenWhenNoBloom ? noBloomBrightness : 1.0)
  ```
  `magic.frag` 输出 `c.rgb * brightness`（alpha 保留）。
- 泛光亮度：
  ```text
  bloom 输出 = bloom.rgb * bloomIntensity * visible
  ```
- 合成：
  - `magicAdditive=false`（默认）：魔法层正常 alpha 覆盖世界，**不叠加世界颜色**；  
    最终 ≈ 魔法颜色（已提亮） + 泛光
  - `magicAdditive=true`：魔法层加法叠加世界；  
    最终 ≈ 世界颜色 + 魔法颜色（已提亮） + 泛光

### 7.2 legacy

- 没有泛光；
- 魔法亮度：
  ```text
  brightness = magicBrightness * (brightenWhenNoBloom ? noBloomBrightness : 1.0)
  ```
- 第一遍正常 alpha 绘制粒子；
- 若 `brightness > 1`，再绘制一遍粒子做加法提亮：
  ```text
  glBlendColor(0, 0, 0, min(1, brightness - 1))
  blendFunc(GL_CONSTANT_ALPHA, GL_ONE)
  ```

### 7.3 调参建议

| 目标 | 建议 |
|---|---|
| 魔法本体更亮 | 提高 `magicBrightness`（0.5 – 3.0） |
| 泛光更强/范围更大 | 提高 `bloomIntensity` / `bloomRadius` / `bloomIterations` |
| 关闭泛光但不希望太暗 | 保持 `brightenWhenNoBloom=true`，提高 `noBloomBrightness` |
| 不想叠加世界颜色 | `magicAdditive=false`（默认） |
| 想要自发光叠加世界 | `magicAdditive=true` |

注意：FBO 颜色是 RGBA8，亮度过高时颜色会饱和到白色。

---

## 8. GL 状态管理

本管线会大量切换 FBO、纹理、shader、混合、深度和固定管线状态。为了不与 vanilla/OptiFine/其它模组冲突，遵循以下规则。

### 8.1 `RenderWorldLastEvent` 收尾

`onWorldRendered` 的 `finally` 中：

1. 先用 `GlStateManager` 把 blend、blendFunc、depth、depthMask、cull、lighting、texture2D、alpha、alphaFunc、colorMask、viewport 恢复到进入时状态（更新缓存）；
2. 再用原生 GL 调用确保真实状态也是目标值；
3. `resetActiveTextures()`：
   - 用原生 `glActiveTexture` + `glEnable(GL_TEXTURE_2D)` + `glBindTexture(0)` 强制设置纹理单元 0/1；
   - 同时调用 `GlStateManager.enableTexture2D()` / `bindTexture(0)` 同步缓存；
4. 清理 `GL_COLOR_MATERIAL`、`GL_TEXTURE_GEN_S/T`、`GL_NORMALIZE`、`GL_RESCALE_NORMAL`、`GL_COLOR_LOGIC_OP`、`GL_STENCIL_TEST`、`GL_SAMPLE_ALPHA_TO_COVERAGE`；
5. `glBlendColor(0,0,0,0)`、`glColor(1,1,1,1)`（并同步 `GlStateManager.color`）。

> 关键：只用原生 GL 恢复而不更新 `GlStateManager` 缓存，会导致下一帧云层/天空调用 `enableTexture2D()`/`enableLighting()` 时被错误缓存跳过，表现为云层不随天色变暗、纹理不生效等问题。

### 8.2 `RenderGameOverlayEvent.Pre` 收尾

`onRenderOverlay` 的 `finally` 中：

- 用 `GlStateManager` 恢复 viewport/colorMask/depthMask/blend/depth/cull/lighting/texture2D/alpha/alphaFunc/scissor；
- 调用 `resetActiveTextures()` 并恢复 unit0 的原纹理绑定；
- 清理 `GL_COLOR_MATERIAL` 等固定管线状态（同上）。

### 8.3 全屏合成 pass

`drawMagicLayerToScreen` / `drawBloomToScreen`：

- 使用 `glPushAttrib(GL_ALL_ATTRIB_BITS)` / `glPopAttrib()` 成对保存/恢复固定管线状态；
- 绘制前用原生 GL 重置：alpha test、sample-alpha-to-coverage、color logic、stencil、scissor、depth、cull、lighting、fog、color material、texture gen、normalize、rescale normal；
- 深度测试：`GL_LEQUAL`、`depthMask(false)`，shader 写 `gl_FragDepth`；
- 混合：
  - 魔法层：`SRC_ALPHA, ONE_MINUS_SRC_ALPHA`（`magicAdditive=false`）或 `SRC_ALPHA, ONE`（`true`）；
  - 泛光：`ONE, ONE`；
- 使用**立即模式全屏四边形**而不是 Tessellator，避免 OptiFine 对 Tessellator/VBO 的接管；
- 纹理单元：
  - unit0：魔法层或泛光；
  - unit1：`MAGIC_FBO` 深度纹理；
  - unit2：手部深度（OptiFine `depthtex2`）或手部遮罩；
  - unit3：当前场景颜色（无 OptiFine 差异遮罩）；
  - 绘制后 unit1/2/3 绑定 0 并恢复 active unit。

### 8.4 纹理参数

- `Framebuffer` 的纹理 wrap 使用 `GL_CLAMP_TO_EDGE`；
- `Framebuffer.bindFramebufferTexture()` 每次绑定时用原生 `glTexParameteri` 强制设置 `WRAP_S/T = GL_CLAMP_TO_EDGE`，防止 `GlStateManager` 缓存不同步导致参数没写进真实纹理。

### 8.5 OptiFine 状态

- `isOptiFineShadersActive()` 通过反射调用 `Config.isShaders()`，不依赖 `Loader.isModLoaded("optifine")`（OptiFine 可能以 tweaker/独立版本加载）；
- 离屏渲染期间临时 `isRenderingWorld=false` + `useProgram(ProgramNone)`，结束后恢复 `activeProgram`/`isRenderingWorld`；
- `onWorldRendered` 的 `finally` 恢复 entry 时的 shader program。

---

## 9. 性能

### 9.1 每帧开销（offscreen/auto）

| 步骤 | 开销 |
|---|---|
| 粒子渲染到 `MAGIC_FBO` | 1 遍粒子几何 |
| 世界深度 blit | 1 次全屏深度 blit |
| 泛光提取 | 1 个全屏 quad（0.5x） |
| ping-pong 模糊 | `bloomIterations`（默认 10）个 0.25x/0.5x quad |
| 手部遮罩（无 OptiFine） | 1 次全屏颜色 blit |
| HUD 合成 | 魔法层 + 泛光 2 个全屏 quad |

### 9.2 legacy

- 粒子 1 遍；
- 若亮度 > 1：再绘制 1 遍粒子（加法提亮）。

### 9.3 调优

- 降低 `bloomIterations`（如 6）或 `bloomRadius` 可明显降低泛光开销；
- 窗口中粒子数量由各实体 `spawnParticleFrame` 控制；
- FBO 只在窗口尺寸变化时重建。

---

## 10. 注意事项与已知限制

1. **offscreen/auto 依赖 FBO 与 shader**
   - `MAGIC_FBO`/`MAGIC_SHADER` 初始化失败，或离屏渲染抛异常时，`auto` 会回退 `legacy`；
   - 回退后本次会话不再尝试 offscreen，重启游戏后重新尝试。

2. **MSAA**
   - 深度 blit 要求源/目标采样数一致；
   - 若世界帧缓冲是 MSAA（例如光影抗锯齿），`copyDepthFrom` 会失败，退化为"无世界遮挡"，日志记录一次：
     `Magic layer depth copy failed (...)`。

3. **手部遮挡**
   - 有 OptiFine：依赖 `depthtex2`（部分光影包可能不创建）或主帧缓冲深度；
   - 无 OptiFine：HUD 阶段主深度为 1.0，使用 `HAND_MASK_FBO` 颜色差异遮罩；
   - 差异遮罩的限制：手部与背景同色可能漏遮；手部之后其它渲染变化可能被计入；
   - 第三人称/观察者模式不触发 `RenderHandEvent`，没有手部遮罩（符合预期）。

4. **HUD 合成位置**
   - 合成在 `RenderGameOverlayEvent.Pre(ALL)`，魔法/泛光在物品栏、血条等 HUD 之下；
   - GUI 界面（背包、聊天）在 HUD 之后绘制，位于最上层。

5. **`magicAdditive`**
   - `false`（默认）：魔法层正常 alpha 覆盖世界，不叠加世界颜色；
   - `true`：魔法层加法叠加世界，整体更亮但世界颜色会参与相加。

6. **颜色空间**
   - 离屏层使用粒子原始顶点颜色，不经过光影的 gamma/tonemap/材质处理；
   - 与光影场景的色调可能不完全一致，可通过 `magicBrightness` 调整；
   - 颜色上限为 RGBA8，亮度过高会饱和到白色。

7. **云层/天空状态**
   - 管线会修改大量固定管线状态；
   - `onWorldRendered` / `onRenderOverlay` 的收尾必须同时同步 `GlStateManager` 缓存与真实 GL 状态，否则可能导致云层不随天色变暗、纹理不生效等问题；
   - 若新增状态修改，请按第 8 节的方式成对恢复。

8. **其它模组**
   - 与其它使用 FBO/自定义 shader/固定管线状态的模组可能冲突；
   - 本管线尽量在 HUD 元素之前恢复状态，并在 `finally` 中恢复 program/framebuffer/纹理单元。

9. **仅客户端**
   - 所有渲染代码位于 `@SideOnly(Side.CLIENT)` 类中，服务端不加载。

10. **窗口尺寸变化**
    - FBO 在尺寸变化时重建；
    - `pendingMagicLayer`/`pendingBloom` 有尺寸检查与 500ms TTL，尺寸不匹配/过期会跳过该帧。

---

## 11. 调试与排查

### 11.1 日志关键字

| 日志 | 含义 |
|---|---|
| `Finished loading config. magicRenderMode=...` | 配置读取结果 |
| `Magic render mode: ..., OptiFine shaders=..., offscreen=...` | 本帧实际选择的模式 |
| `Magic layer depth copy failed (...)` | 世界深度复制失败（MSAA/尺寸不兼容），无世界遮挡 |
| `OptiFine hand depth texture: <id>, depthtex2 support: ...` | OptiFine 手部深度纹理是否可用 |
| `Depth diagnostics: currentFbo=..., vanillaFbo=..., currentBottom=..., currentCenter=..., vanillaBottom=...` | HUD 阶段主帧缓冲深度诊断 |
| `Failed to copy the pre-hand scene for the hand mask.` | 无 OptiFine 手部遮罩复制失败 |
| `Offscreen magic rendering failed; falling back to legacy rendering.` | 离屏渲染异常，已回退 |
| `Offscreen magic layer unavailable (shader/framebuffer); ...` | 初始化失败，使用 legacy |

### 11.2 常见现象

| 现象 | 可能原因 | 处理 |
|---|---|---|
| 全白遮挡屏幕 | 旧版整屏重绘/混合状态退化/泛光 alpha 非 0 | 当前泛光 alpha=0 + 纯加法；检查 shader 编译与 FBO 内容 |
| 魔法颜色偏暗 | `magicBrightness`/`bloomIntensity` 过低；`magicAdditive=false` 不叠加世界 | 提高 `magicBrightness`/`bloomIntensity`；或临时 `magicAdditive=true` |
| 关闭泛光后偏暗 | 没有泛光叠加 | 保持 `brightenWhenNoBloom=true`，提高 `noBloomBrightness` |
| 手部不遮挡魔法 | OptiFine `depthtex2` 不可用/主深度无效；无 OptiFine 遮罩复制失败或阈值不匹配 | 查看日志；调低差异阈值/检查 `HAND_MASK_FBO` |
| 云层不随天色变暗 | `GL_COLOR_MATERIAL`/纹理 enable/`GlStateManager` 缓存残留 | 检查第 8 节收尾逻辑 |
| 屏幕边缘泛光发暗/消失 | 纹理 wrap 为 `GL_CLAMP`/采样越界 | 使用 `GL_CLAMP_TO_EDGE` + `pong.frag` 半像素 clamp |
| 泛光消失 | `bloomEnabled=false`、shader 编译失败、pending 过期 | 检查配置/日志 |
| 物品栏被遮挡 | 合成在 `Post(ALL)` 或更晚 | 合成必须在 `Pre(ALL)` |
| 卡顿 | 粒子过多、`bloomIterations` 过高 | 降低迭代/粒子数量 |
| 离屏模式失效回退 legacy | FBO/shader 初始化失败、运行时异常 | 查看日志中的 `Offscreen...` |

---

## 12. 代码结构

### 12.1 主要文件

| 文件 | 职责 |
|---|---|
| `events/RenderEvent.java` | 渲染事件注册、模式选择、离屏魔法层、泛光、HUD 合成、手部遮罩、GL 状态管理 |
| `render/Framebuffer.java` | FBO 封装：颜色纹理、深度纹理/renderbuffer、`GL_CLAMP_TO_EDGE` |
| `render/FramebufferExample.java` | FBO 包装：缩放、重建、深度/颜色 blit、纹理 id getter |
| `common/ConfigLoader.java` | `render` 分类配置读取与默认值 |
| `particle/simple/SimpleParticle.java` | 世界坐标粒子基类与 billboard 渲染 |
| `particle/simple/particles/*` | 各法术特效粒子（魔法阵、闪电、光束等） |
| `render/WideLightningWorldRenderer.java` | 宽区域闪电几何 |
| `entity/render/RenderInvisibleEntity.java` | 魔法实体不可见（视觉完全由粒子绘制） |
| `libs/weaponlib/shader/jim/*` | shader 加载/编译/`Shader` 封装 |

### 12.2 渲染事件

| 事件 | 方法 | 作用 |
|---|---|---|
| `TextureStitchEvent.Post` | `onRenderInit` | 创建 FBO/shader，校验离屏资源 |
| `ClientTickEvent(END)` | `onTickWorld` | 更新 `SimpleParticle` 生命周期 |
| `RenderWorldLastEvent` | `onWorldRendered` | 离屏魔法层 / legacy 世界内绘制 |
| `RenderHandEvent` | `onRenderHand` | 无 OptiFine 时复制手部前世界颜色 |
| `RenderGameOverlayEvent.Pre(ALL)` | `onRenderOverlay` | 合成魔法层 + 泛光到最终画面 |

### 12.3 Shader

| Shader | 作用 |
|---|---|
| `effect.frag/.vert` | 从 `MAGIC_FBO` 提取粒子颜色到 `LIGHT_FBO` |
| `pong.frag/.vert` | ping-pong 模糊；`radius` 控制采样偏移，半像素 clamp |
| `magic.frag/.vert` | 魔法层合成：亮度、手部深度/遮罩、`gl_FragDepth` |
| `window.frag/.vert` | 泛光合成：强度、手部深度/遮罩、`gl_FragDepth`、alpha=0 |

### 12.4 数据流

```
SimpleParticle / RenderHelper
        │
        ▼
MAGIC_FBO (颜色 + 世界深度)
        │
        ├── effect.frag → LIGHT_FBO → pong ping-pong → 泛光纹理
        │
        ▼
HUD(Pre) 合成：magic + bloom
        │
        ▼
主帧缓冲 → HUD 元素（物品栏等）→ 屏幕
```

---

## 13. 维护与调优建议

### 13.1 修改渲染状态时的检查清单

1. 进入管线前保存所有会被修改的状态（尤其是 `GlStateManager` 缓存对应的状态）；
2. 在 `finally` 中同时用 `GlStateManager`（更新缓存）和原生 GL（确保真实状态）恢复；
3. 恢复 active texture unit、纹理绑定（unit0/1/2/3）；
4. 恢复 shader program、FBO 绑定、viewport；
5. 清理 `GL_COLOR_MATERIAL`、`GL_TEXTURE_GEN`、`GL_NORMALIZE`、`GL_RESCALE_NORMAL`、`GL_COLOR_LOGIC_OP`、`GL_STENCIL_TEST`、`GL_SAMPLE_ALPHA_TO_COVERAGE`；
6. 重置 `glColor`/`glBlendColor`；
7. 有 OptiFine 时恢复 `Shaders.activeProgram`/`isRenderingWorld`；
8. 不要用不透明全屏重绘屏幕（会让画面全白/闪烁），泛光 alpha 固定 0 + 纯加法；
9. 合成必须在 `RenderGameOverlayEvent.Pre(ALL)`，确保 HUD 在最上层。

### 13.2 配置调优

| 场景 | 推荐 |
|---|---|
| 默认 | `magicBrightness=2.3`、`bloomIntensity=1.0`、`bloomRadius=1.0`、`bloomIterations=10` |
| 性能较低 | 降低 `bloomIterations`（6）与 `bloomRadius`（0.8） |
| 泛光过曝 | 降低 `bloomIntensity`（1.2–1.5） |
| 魔法太亮 | 降低 `magicBrightness`（1.5–2.0） |
| 关闭泛光 | `bloomEnabled=false`，保持 `brightenWhenNoBloom=true` |
| 想要发光叠加世界 | `magicAdditive=true`（会叠加世界颜色） |

### 13.3 调试

- 首次进入世界查看日志中的：
  - `Magic render mode: ...`
  - `Magic layer depth copy failed`（若有）
  - `OptiFine hand depth texture` / `Depth diagnostics`
- 调整配置后重启游戏；
- 修改 shader 后重新加载资源（F3+T）或重启游戏。

### 13.4 兼容性说明

- 目标环境：Minecraft 1.12.2 + Forge；
- 已针对 OptiFine HD U G5（以 tweaker/独立版本加载）做了兼容处理；
- 在 OptiFine 光影下使用 offscreen 时不会进入 gbuffers/composite；
- 不同光影包对 `depthtex2`/手部深度的支持可能不同，无光影时使用颜色差异遮罩兜底。

---

文档结束。默认值以 `ConfigLoader` 源码为准；若配置项/渲染流程发生变化，请同步更新本文档。





