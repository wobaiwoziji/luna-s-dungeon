# 阿尔法大招「次元斩」动作与攻击特效设计（2026-12-28，2026-12-29 修订）

## 目标与范围

- 给第一角色阿尔法（`HeroClass.WARRIOR`）做「集满能量才可释放」的大招；本轮先做**动作设计 + 攻击动画/特效 + 音效**。
- 参考用户视频：`C:\Users\Administrator\Videos\屏幕录制\屏幕录制 2026-12-28 234428.mp4`（6.97s，8 连击：突进 → 特写挥刀 → 场内七连次元斩 → 横贯收束 → 粉白终斩光环）。
- 非目标（后续接入）：能量槽的积攒/消耗、满能量释放条件、伤害结算、回合消耗/锁输入、正式技能按钮 UI。
- 用户确认两套方案都做：方案 A 纯场内像素次元斩；方案 B 开场优先亮 CG、CG 消失后才放其他特效。
- 用户反馈修订（2026-12-29）：
  1. 特效被未知区域遮挡 → 新增 `GameScene.ultimateLayer`（在 fog 之上）。
  2. 方案 A 台词不全 → A/B 共用参考视频 0-6.60s 连续 6 段音频，A 不再截短音频。
  3. 方案 B 小窗口没有 CG → CG 放最上层 `ultimateUiLayer`，并用 contain 适配（竖屏/小窗显示整张 CG 全宽横带）。
  4. 方案 B 其他特效盖在 CG 上 / 抢跑 → B 释放大招**第一时间只亮 CG 2.05s**（时间轴暂停、不生成任何其他特效、CG 上无斩线/闪屏），CG 消失后才播其他特效。
  5. 大招图标使用用户提供的白色斩击线稿（`alpha_ult_icon.png`，供后续能量槽/按钮 UI）。

## 方案 A：纯场内像素次元斩（`STYLE_A`，6.70s，音频完整）

| 真实时间 | 动作 / 特效 | 音效（参考视频连续段） |
|---|---|---|
| 0.00–0.80s | 屏幕暗角；自机周围收缩粉光环 + 12 道向心汇聚光刃；自机挥剑帧 + 自机→目标 3 个残影 + 贯穿长斜斩 + 目标交叉小斩 + 星爆 + 闪屏 + 震屏（0.80s 一闪） | `snd_alpha_ult_charge.mp3`（0.00-0.80） |
| 1.00s 起 | 黑洞球出现在目标右上方并呼吸/旋转；0.80–2.05s 保留完整台词/特写音频段，A 不插 CG、不提前打连斩 | `snd_alpha_ult_dash_cutin.mp3`（0.80-2.05） |
| 2.05–4.30s | 七连次元斩：斩击 2.15/2.45/2.75/3.05/3.35/3.65/3.95s；每次白芯粉边亮斩 + 暗红裂痕（更长）+ 星爆 + 火花 + 隔次残影；左侧「连斩 ×N」 | `snd_alpha_ult_combo.mp3`（2.05-4.30） |
| 4.30s | 横扫收束：横贯镜头的白/粉长斩线 + 暗红裂痕 + 细红斩线 + 收刀残影 + 火花 + 闪屏 + 震屏 | `snd_alpha_ult_sweep.mp3`（4.30-5.40） |
| 5.40s | 粉白终斩：三层压扁椭圆光环（白/粉/红）+ 交叉终斩 + 34 颗火花 + 白粉闪屏 + 强震屏 | `snd_alpha_ult_finish.mp3`（5.40-6.60） |
| 6.70s | 暗角淡出，演出结束 | — |

## 方案 B：开场优先亮 CG 的完整版（`STYLE_B`，真实 6.70s = CG 2.05s + 其他特效 4.65s）

| 真实时间 | 动作 / 特效 | 音效 |
|---|---|---|
| 0.00–2.05s | **释放大招第一时间只亮 CG**：全屏不透明明暗底幕（纯黑 alpha 1.0）+ `alpha_ult_cutin.png`；CG 用 contain 适配：横屏用 `alpha_ult_cutin.png`（16:9 铺满）；竖屏/小窗口（宽高比 < 0.95）改用 `alpha_ult_cutin_portrait.png` 竖版脸部特写（完整显示、不裁脸），滑入/轻缩放/淡出；**期间时间轴暂停、不生成任何其他特效、CG 上不叠任何斩线/闪屏** | `snd_alpha_ult_cg.mp3`（参考视频 0.00-2.05 完整开场/台词段） |
| 2.05s（CG 消失） | 接完整连斩音效，时间轴恢复 | `snd_alpha_ult_combo.mp3`（2.05-4.30） |
| 2.09s | 一闪（残影 + 长斜斩 + 闪屏） | 同上 |
| 2.20s 起 | 黑洞球 + 左侧「连斩 ×N」 | 同上 |
| 2.30–4.10s | 七连次元斩（2.30/2.60/2.90/3.20/3.50/3.80/4.10s） | 同上 |
| 4.30s | 横扫收束 | `snd_alpha_ult_sweep.mp3`（4.30-5.40） |
| 5.40s | 粉白终斩光环 + 闪屏 + 震屏 | `snd_alpha_ult_finish.mp3`（5.40-6.60） |
| 6.70s | 暗角淡出，演出结束 | — |

## 图层（用户反馈修复）

- `GameScene.ultimateLayer`：在 `fog`（未知区域）、`spells`、`statuses`、血条之上、HUD 之下的世界坐标层；大招全部世界特效都加到这一层，**不会被未探索区域遮住**。
- `GameScene.ultimateUiLayer`：在全部 HUD 之上、`uiCamera` 屏幕坐标层；暗角、闪屏、方案 B 底幕与 CG、连斩文字都加到这里。CG 在底幕之后加入，**永远在 CG 之上不叠加其他特效**。
- 旧 `weaponLayer` 在 `fog` 之下，不要放大招世界特效；也不要直接 `Game.scene().addToFront`。

## 素材与脚本

- 特效贴图生成：`D:\temp\luna-art\make_alpha_ultimate_fx.py`
  - `android/src/main/assets/alpha_ult_slash.png`（256×28 亮白粉边斩裂）
  - `alpha_ult_rift.png`（256×32 暗红裂痕）
  - `alpha_ult_ring.png`（256×256 终斩光环）
  - `alpha_ult_orb.png`（128×128 黑洞球）
  - `alpha_ult_vignette.png`（256×144 全屏暗角）
  - `alpha_ult_flash.png`（8×8 纯白闪屏底图）
  - `alpha_ult_cutin.png`（1280×720 方案 B 横版特写 CG，取自参考视频 1.8s 帧裁掉 HUD；源 `D:\temp\luna-art\ult_ref\full\f_1.8.png`）、`alpha_ult_cutin_portrait.png`（720×1280 竖版脸部特写，横版图以脸部 x≈775 为轴裁 9:16 再放大；脚本 `D:\temp\luna-art\make_alpha_ult_cutin_portrait.py`）
  - 预览：`D:\temp\luna-art\alpha_ult_fx_preview.png`
- 大招图标：用户 2026-12-28 提供白色斩击线稿（原 70×66 RGBA，落盘 `D:\temp\luna-art\alpha_ult_icon_ref\icon_ref_1.png`），居中到 72×72 透明底存为 `android/src/main/assets/alpha_ult_icon.png`，常量 `Assets.ALPHA_ULT_ICON`；后续做能量槽/大招按钮时使用。
- 音效：`D:\temp\luna-art\make_alpha_ult_sfx.py` 从参考视频连续截 6 段：
  `snd_alpha_ult_charge.mp3`（0.00-0.80）、`snd_alpha_ult_dash_cutin.mp3`（0.80-2.05）、`snd_alpha_ult_cg.mp3`（0.00-2.05，B 开场 CG 整段）、
  `snd_alpha_ult_combo.mp3`（2.05-4.30）、`snd_alpha_ult_sweep.mp3`（4.30-5.40）、`snd_alpha_ult_finish.mp3`（5.40-6.60）；全部注册到 `Assets.SND_ALPHA_ULT_*` 与 `SatoriPixelDungeon` 的 `Sample.load`。

## 代码入口

- `effects/AlphaUltimateFx.java`：`playA()` / `play(STYLE_A)`、`playB()` / `play(STYLE_B)`、`isPlaying()`；仅 `Dungeon.hero.heroClass == HeroClass.WARRIOR` 且存活可用，播放中忽略重复调用；不改变 `hero.pos`、不结算伤害/能量。
- `windows/WndDebugCheats.java`：调试修改器新增「大招A·场内」「大招B·特写」预览按钮。
- `scenes/GameScene.java`：`ultimateLayer`、`ultimateUiLayer`。

## 后续（下一轮）

能量系统（命中/消球积攒、满能量才可释放）、伤害结算、正式大招按钮（使用 `alpha_ult_icon.png` + 能量环/进度）、消耗回合与输入锁定、数值平衡与文档补全。

## 大招能量系统（2026-12-29 新增）

- 数据：`Hero.energy`（0..`Hero.MAX_ENERGY`=60；`Hero.ULT_ENERGY`=45 为激活/释放门槛），随英雄存档（`energy` 字段，旧存档缺省 0）。
- 积攒：阿尔法（`HeroClass.WARRIOR`）**普通近战攻击命中** +1（`Hero.onAttackComplete` 的 `hit && enemy != null` 内，闪避不加）；**每消除 1 个信号球** +1（`SignalOrbBar.OrbButton.onClick` 按 `consumed` 加，即一次消 1/2/3 个球加 1/2/3 点）。上限 60。
- 显示：
  - 顶部状态栏 `StatusPane` 在生命条（hp y=3..6）和蓝条（mp 可见 y=7）下面新增 2px 能量条（y=9，x=30）：底槽 `energy_bar_bg.png`（深色 + x=37 处 45/60 金色刻度），填充 `energy_bar.png` 按 `energy/60` 横向缩放；达到 45 后填充呼吸闪烁。
  - 角色属性 `WndHero` 的 StatsTab 新增「能量」一行：`energy/60`（文案 `windows.wndhero$statstab.energy`，中文「能量」/ 默认 GBK「能量」）。
  - 大招按钮 `ui/AlphaUltimateButton.java`：**只有阿尔法 energy ≥45 时才在 GameScene 显示**（右下角、信号球条上方，30×30；底为 `alpha_ult_orb.png` + 脉冲 `alpha_ult_ring.png` + 用户提供的 `alpha_ult_icon.png`）；`GameScene.update` 统一维护 `visible` 和 `active`（`hero.ready && !AlphaUltimateFx.isPlaying()`）。
- 释放：点击大招按钮 → 检查 WARRIOR / ready / energy≥45 / 未在演出中 → `hero.spendUltEnergy()` 扣 45 → `hero.busy()` 锁输入 → `AlphaUltimateFx.playB(onFinished)` 播放方案 B（开场优先只亮 CG 2.05s，CG 消失后其他特效）→ 演出结束回调 `hero.spendAndNext(1f)` 结算 1 回合。能量不足/未就绪/播放中点击无效。
- 调试修改器：新增「能量 +15」「能量 = 60」按钮，便于测试 45 门限/按钮显示/释放；「大招A·场内」「大招B·特写」仍为不扣能量/回合的预览。
- 素材脚本：`D:\temp\luna-art\make_energy_bar.py` 生成 `energy_bar.png` / `energy_bar_bg.png`（64×2，有效宽 50px 与 hp_bar 一致；x=37 刻度对应 45/60）。

## 大招名称与伤害（2026-12-29 新增）

- 名称：**渊裂之术**（`AlphaUltimateFx.ULT_NAME`）；释放时在屏幕上方居中显示名字约 1.3s（方案 B 在 CG 消失后才显示，不遮挡 CG）；角色属性 `WndHero` 增加「大招：渊裂之术」行（仅阿尔法，其余角色显示 —）。
- 目标（前方）：`AlphaUltimateFx.pickFrontTarget(hero, 8)` —— 自机面向（`facingLeft`）半区内、可见、存活的最近 ENEMY（8 格内）；无前方目标则朝面向方向空放不伤敌。释放瞬间锁定「主目标 + 主目标周围 2 格（切比雪夫）内可见存活敌人」为受击列表；死亡后跳过后续段数。
- 伤害：共 **750%**（`TOTAL_DAMAGE_PCT=7.50f`），按动画分段结算，每段对列表内仍存活敌人调用 `m.damage(dmg, hero)`：
  - 七连次元斩：每次 50%（7×50%=350%），在 `comboHit(n)` 各结算一次；
  - 横扫收束：200%（`sweepStrike()`）；
  - 粉白终斩：200%（`finisher()`）。
  - 每段伤害 `Math.max(1, Math.round(baseDamage * pct + carry))`（`baseDamage = hero.damageRoll()` 释放瞬间抓取，carry 保留四舍五入余数；base=0 时为 0），合计约等于 750%×攻击骰。
- 调试修改器的「大招A·场内 / 大招B·特写」预览同样会触发上述伤害（不扣能量/回合）；正式释放仍需能量 ≥45 点击大招按钮并扣 45 能量、结算 1 回合。

## 第五套意识「库莉珂」（2026-12-29）

- 界面/资源：`Memory.SET_KURIKO="kuriko"`，6 张 1..6 号位卡；参考图 `D:\temp\luna-art\kuriko_ref\kuriko_ref_1..3.png`（从左往右 1/4、2/5、3/6），卡片写入 `items.png` 544..549（`ItemSpriteSheet.KURIKO_MEMORY_1..6 = xy(1,35)`，items.png 扩高到 256×560），高清大图 `kuriko_art_1..3.png`；脚本 `D:\temp\luna-art\gen_kuriko_cards_from_refs.py`（从 `items_before_kuriko_fifth.png` 256×544 恢复，断言前 544 行未变）。商店/调试全套/随机（五套各 1/5）均已加入。
- 2 件套：消球时额外获得 20% 能量（`Hero.energy` 改 float；`Hero.addOrbEnergy(consumed)` 每球 1×1.2=1.2；`SignalOrbBar` 调用），必杀技（大招）所需能量减少 20%（`Hero.ultEnergyCost()`：基础 45，库莉珂 ≥2 件时 36；`ultReady/spendUltEnergy` 均使用动态门槛；能量条金线刻度随门槛移动；显示 `Hero.energyText()` 保留 1 位小数）。
- 4 件套：释放大招时（`ui/AlphaUltimateButton` 成功 `playB` 后调 `KurikoSet.onUltReleased`）——自身额外伤害加成 +15% 持续 10 回合（`KurikoPower`，`Hero.damageRoll` 乘算），并获得霸体（`KurikoStance`：免疫麻痹/眩晕/击退，`Hero.add`、`WandOfBlastWave.throwChar` 检查）与受到伤害减免 20% 持续 5 回合（`KurikoGuard`，`Hero.damage` 乘算）；重复触发用 `Buff.prolong` 刷新持续时间。
- 注意：库莉珂霸体只免疫控制/击退，**不免疫伤害**（与剑意 SwordArmor 的“免疫攻击”区分），20% 减伤同时生效。
