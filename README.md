# RTGP-RoadWorks · RTGP-路工

简称 **RTGP-RW**。为 [RTGP-SkyRailway](https://github.com/bugedeyanzi/RTGP-SkyRailway)（RTGP-SR）的世界生成道路网络。

> **状态：0.1.1（MVP，已适配 RTGP-ChinaTerrain）。**
> **Status: 0.1.1 (MVP; RTGP-ChinaTerrain ready).**
>
> **许可证：RTGP-RoadWorks License 1.1（RTGPRW-1.1）** — source-available，不是 OSI 开源。见 [LICENSE.txt](LICENSE.txt)。

---

## 这是什么

RTGP-SR 把 RTG Plus 的地形推到 1.12.2 原版 256 格建筑高度之上（硬上限 447），但它**不再负责道路**——主线 0.5.3 起已移除全部道路代码。

RTGP-RoadWorks 接手这件事：在世界生成阶段，沿地形自动铺出一张道路网络。

也覆盖 [RTGP-ChinaTerrain](https://github.com/bugedeyanzi/RTGP-ChinaTerrain)（RTGP-中国地形）的扩展群系：它挂的是同一套 RTG 世界类型（`ChunkGeneratorRTG`），见下面「与 RTGP-ChinaTerrain 的兼容」。

**每张存档的路都不一样**：路网种子 = `世界种子 ^ 存档盐`。

- 盐（8 字节）在该存档第一次生成道路时随机生成，存进 `data/rtgproads_roads.dat`（WorldSavedData）
- 同一张存档：盐固定 → 路网稳定、可复现
- **不同存档：哪怕世界种子相同，路也不同**
- 不保存整张路网，只保存 8 字节的盐，路网每次按需重新算

## 支持范围

| 项 | 内容 |
|---|---|
| Minecraft | 1.12.2 |
| 加载器 | Outlands 2026-11-11 及以后 / Cleanroom 0.3.0 – 0.6.13（取决于 RTGP-SR） |
| Java | 8（产物必须是 Java 8 字节码） |
| 构建 | RetroFuturaGradle 2.0.6，mapping stable/39 |
| 硬依赖 | `required-after:rtg@[0.6.6,)`、`required-after:cavebiomesapi` |
| modid | `rtgproads` |

## 与 RTGP-ChinaTerrain 的兼容

RTGP-ChinaTerrain（RTGP-CT）不是新的世界类型：它是 RTGP-SR 的**扩展群系**
（`RTGAPI.addRTGBiomes(...)` 注册 `RealisticBiomeBase`，T01 横断山脉、T02 川中丘陵……），
`ChunkGeneratorRTG#getLandscape` 的 `landscape.noise` 本来就来自 `RTGAPI.getRTGBiome(i).rNoise(...)`
——所以 **ChinaTerrain 的地形高度天然就在 RoadWorks 的高度采样里**，不用为它另写高度源。
同一个 `RtgpTerrain`（`TerrainSource` 的唯一实现）把 RTGP-SR 和 RTGP-CT 一起覆盖。

ChinaTerrain 地形极端（T01 脊线 ~400 格、谷底 ~83 格，落差 300+），所以额外做了三件事：

1. **整段熔断**：整段剖面算完后，某处「必须挖掉的深度」`> maxTunnel`（或配置了 `maxRelief` 时，整段走廊落差 `> maxRelief`）→ **整条路段不铺**，不再出现被挖成一节一节的断头路；`maxTunnel` 可在配置里调大（例如 CT 世界 40）。
2. **材质看群系表层**：自定义 `Biome` 的 `topBlock` 是草/土 → 土路（`grass_path`）；沙 → 砂岩 / 红沙 → 红砂岩；海拔 > 250 仍用安山岩。
3. **村庄参数**走 `TerrainSource`（`villageSpurs()` / `villageDistance()`），ChinaTerrain 世界照旧。

不需要改 API：CT 的群系 id > 255（要装 REID）也不影响 RoadWorks —— 它不用 biome id。
CT 要求 RTGP-SkyRailway ≥ 0.6.6，所以 RoadWorks 的依赖也改成 `required-after:rtg@[0.6.6,)`。

## 与 Genesis 的兼容

- Genesis 的**预生成**走 `World.getChunkFromChunkCoords` → 完整区块生成 + populate 链，会经过 RTGP-SR 的 `ChunkGeneratorRTG.generateChunk` 和 `LatePopulatingChunk.populate`，本 mod 的 `IWorldGenerator` 会被触发 → 预生成时道路一起铺出来。
- Genesis 的**预览地图**在 RTG 世界类型下不可用（Genesis 1.12.2 只支持原版 WorldType）。这是 Genesis 侧的限制。

## 设计原则

1. **高度只问 `SkyRailwaySupport`**：`isActive(world)` 为真才允许写到 `buildHeight()`。
2. **地形只用纯数学高度**：`TerrainSource#heightAt` → `RtgpTerrain` → `ChunkGeneratorRTG#getLandscape(BiomeProvider, ChunkPos)`。不读 `world.getHeight()`。
3. **只写本区块 16×16**。
4. **路网是 `(roadSeed, 坐标)` 的纯函数**，无状态、不依赖区块加载顺序；`roadSeed = 世界种子 ^ 存档盐`。
5. **不覆盖结构和建筑**：遇到人造方块 → 跳过这一列；树 / 叶子 / 草可以清理。
6. **走廊剖面**：宽度内取最低地形高度 → 平滑 → 双向夹取（maxCut / maxFill）→ 整段限坡。
7. 生成阶段只读缓存（`HeightField` 1KB/区块、`ElevationProfile` 512 条）。

## 代码结构

| 类 | 职责 |
|---|---|
| `rtgproads.RTGPRoadWorks` | `@Mod` 主类 |
| `rtgproads.RoadConfig` | `config/rtgproads.cfg` 配置 |
| `world.RoadWorldGenerator` | `IWorldGenerator`（weight 100） |
| `world.ChunkRoads` | 每区块调度 |
| `world.RoadGraph` | 抖动网格最近邻路网（纯函数） |
| `world.RoadEdge` | 二次贝塞尔路段 |
| `world.RoadSalt` | 每存档随机盐（`WorldSavedData`） |
| `terrain.TerrainSource` | 地形源接口（heightAt / maxY / villageSpurs / villageDistance） |
| `terrain.TerrainSources` | 按世界挑地形源（RTGP-SR / RTGP-CT → `RtgpTerrain`） |
| `terrain.RtgpTerrain` | RTGP-SR 地形源实现（`getLandscape` + `SkyRailwaySupport`） |
| `terrain.HeightField` | `getLandscape` 数学高度 + 缓存 |
| `terrain.ElevationProfile` | 走廊剖面 + 双向夹取 + 限坡 |
| `build.RoadPaving` | 逐列铺设 / 清障 / 桥 / 桥墩 / 栏杆 |
| `build.RoadPalette` | 按群系/海拔选材质 |

## 配置

`config/rtgproads.cfg`，`[roads]` 分类：`enabled`、`spacing`、`jitter`、`meander`、`prune`、`width`、`maxSlope`、`maxCut`、`maxFill`、`maxTunnel`、`maxRelief`、`villageSpurs`、`spurMaxLength`、`bridgePillarSpacing`。

- `maxTunnel`（默认 20）：单点必须挖掉的深度超过它就**整段熔断**（不铺）。CT 的横断山脉这类高落差地形可以调到 40 试。
- `maxRelief`（默认 0 = 关）：整段走廊最高−最低超过它就整段不铺。

## 路线图

- [x] 0.1.0 — MVP：路网规划 + 走廊纵断面 + 铺设 + 基础桥
- [x] 0.1.1 — RTGP-ChinaTerrain 兼容：TerrainSource 抽象、整段熔断（maxTunnel / maxRelief）、群系表层材质
- [ ] 0.1.2 — 桥段：桥墩、护栏、桥头引道、跨谷
- [ ] 0.1.3 — 装饰：路灯、路肩、材质按群系
- [ ] 0.1.4 — 老存档补路命令 + 完整配置项

## 许可证

**RTGP-RoadWorks License 1.1（RTGPRW-1.1）** — 见 [LICENSE.txt](LICENSE.txt)。

- 以 **GNU GPL-3.0** 的条款为骨架：0 Definitions / 1 Source Code / 2 Basic Permissions / 4–6 Conveying / 7 Additional Terms / 8 Termination / 9 Acceptance Not Required / 10 Automatic Licensing / 11 Patents / 12 No Surrender / 14 Revised Versions / 15–17 Disclaimer
- **唯一新增：Section 2a EXCLUDED PARTIES** —— Anthropic, PBC 及其关联方（>50% 控制）、其雇员/代理代表其行事时、其爬虫/模型/产品（Claude、Claude Code、ClaudeBot 等）不获得任何权利；含 EU 2019/790 Art.4(3) 的文本与数据挖掘 opt-out；不得转交给排除方
- GPL-3.0 的 copyleft 全部保留：衍生作品必须同许可开源、提供完整源码、下游自动授权、专利条款
- 自写许可，**不是 GNU GPL**，也不是 OSI 开源（带排除条款）—— source-available

---

**本 mod 由 AI 辅助开发。**
