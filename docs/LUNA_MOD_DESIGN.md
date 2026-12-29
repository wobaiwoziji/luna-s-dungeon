# 《露娜的地牢》（Luna's Pixel Dungeon）Mod 设计文档 / 开发交接

> **新会话 / 改代码前必读。** 本仓库不是从零开始：下面的机制都已经设计并实现，**不要重新设计一套**，
> 只按用户的新要求做定点修改。改之前先看对应文件里的中文注释和 `D:\temp\luna-art\make_*.py` 生成脚本。
> 改完按第 6 节：重编 APK → 重启桌面 → git commit → 后台重试 push → 回复给完整路径。

## 0. 快速信息

- 仓库：`D:\mywork\luna-s-dungeon`（origin `https://github.com/wobaiwoziji/luna-s-dungeon.git`，公开）
- 基底：Satori's Pixel Dungeon v1.7.4（Shattered Pixel Dungeon 分支）→ 战双帕弥什主题 mod
- 显示标题：`Luna's Pixel Dungeon`；版本 `0.1`（`android/build.gradle` appVersionName=0.1、appVersionCode=386；
  `DesktopLauncher` fallback `"0.1"` / 386）
- 5 角色（顺序固定）：阿尔法 `WARRIOR`（红长剑）→ 罗兰 `MAGE`（枪刃 + 枪）→ 拉弥亚 `ROGUE`（长矛）→
  露娜 `HUNTRESS`（红黑环刃）→ 灰鸦指挥官 `MAHOU_SHOUJO`（武器/特效暂未处理）
- 开发者模式：`Badges.DEV_MODE = true`（`Badges.java`），`SatoriPixelDungeon` 启动时 `Badges.unlockAll()` 全解锁
- 欢迎/更新页：`WelcomeScene.LATEST_UPDATE = 99999` 强制显示 `update_intro/update_msg`（v0.1 更新说明）
- 贴图目录：`android/src/main/assets/`；美术/生成脚本与预览：`D:\temp\luna-art\`（不在仓库里）
- 用户偏好：极简回复、先结论后路径；所有产物/下载放 D 盘；像素特效要小、细、锐利；**受击反馈只在命中时出现**；
  武器图标/攻击特效不要重新抠图或丢失握把。
- **注释维护约定（硬性）**：每次改动前先读相关文件顶部中文注释与本文件对应章节；改动后同步更新注释
  （规则/数值/入口/怎么改）以及本文件对应条目（行为或数值变化时），随代码一起提交，保证下一轮会话不重复设计。


- **阿尔法攻击动画与受击反馈（2026-12-28 用户要求）**：`HeroSprite.showWeapon` 中 WARRIOR：
  只有 `WornShortsword.isHeld(Dungeon.hero)`（装备红樱）才调 `HeroWeapon.showDirected(this, "weapon_warrior.png", ...)` 播挥剑动画；
  不持有红樱时不叠加任何武器贴图，只播英雄自身的攻击帧 = 统一**空手挥击动画**。
  `HeroSprite.onAttackHit` 中 WARRIOR 的敌人受击反馈改为 `HeroSlashFx.impactRedCrescent`：在敌人身上闪一个
  **红色细小月牙**（新贴图 `slash_hit_red_crescent.png` 40×14，亮红芯+红体+暗红 glow；0.24s 内 0.8→1.15 倍并淡出，
  角度 = screenDeg + 90°（月牙凸面朝攻击方向））；旧的 impactCross 叉斩+血滴不再用于阿尔法。
  素材脚本 `D:\temp\luna-art\make_hit_crescent.py`。


## 0.7 调试修改器（2026-12-28）

用户要求做一个快速检验调试用的修改器。入口（用户 2026-12-29 改为隐藏式）：**暂停菜单 → 「开发者模式」→ 数字键盘输入密码 `1145141919810` → 确定**（`windows/WndDevPassword.java`，`WndGame` 新增按钮）；密码正确后 `DebugCheats.enabled=true`，游戏界面**左上角状态栏下方才出现齿轮作弊按钮**（`GameScene.update` 每帧按 enabled 控制显示），点击打开 `windows/WndDebugCheats.java`。默认不显示任何作弊按钮；**每次新开一局游戏（`Dungeon.init` 调 `DebugCheats.resetForNewGame()`）都会清空 enabled 并关闭锁血/一击必杀，必须重新输入密码**。

- **楼层**：`楼层 -1 / +1`，`跳至 5/10/15/20/25/30 层`（`InterlevelScene.Mode.JUMP` + `InterlevelScene.jumpDepth`；`jump()` 直接 `Dungeon.depth = target-1; Dungeon.newLevel()` 重新生成目标层并保留英雄/背包/金币；loading 文案 `scenes.interlevelscene$mode.jump`）。
- **金币**：`+100`、`+1000`、`=99999`、清空（直接改 `Dungeon.gold`）。
- **锁血挂**：`DebugCheats.godMode` 开关；`Hero.damage` 开头若为 true 直接 `HP = HT; return;` 不扣血。
- **一击必杀**（附加）：`DebugCheats.oneHitKill` 开关；`Char.damage` 中英雄对 ENEMY 的伤害改为 `max(dmg, HP+1000)`。
- **回满血**：`hero.HP = hero.HT`。
- **等级 +1**（`hero.earnExp(hero.maxExp(), null)` 走原有升级流程）、**力量 +1**（`hero.STR++`）——用户 2026-12-28 新增；状态栏显示 楼层/金币/等级/力量。
- **物品**：`获得红樱`（新 `WornShortsword` 进背包，用于测试升阶/喂养）、`获得近战武器`（匕首，用于测试强化喂食）。
- **信号球**：`四色球各+1`（`SignalOrbs.debugAdd` 绕过装备红樱限制）、`随机 10 颗球`、`清空信号球`（`SignalOrbs.debugClear`）。
- 状态栏实时显示：当前楼层 / 金币 / 锁血 / 一击必杀 / 信号球数量。
- 开关为运行时静态变量（不存档）。注意 `Badges.DEV_MODE` 当前为 true，关闭它调试按钮就不显示。

## 0.8 阿尔法初始武器「红樱」（WornShortsword 改，2026-12-28）

- 阿尔法初始武器 `items/weapon/WornShortsword.java`（原 恋恋的刀）改名 **红樱**（文案 `items.weapon.wornshortsword.*`，中英）。
- **三消启用条件**：只有阿尔法（WARRIOR）正装备红樱时触发三消机制（`WornShortsword.isHeld(hero)`）：
  不加新信号球（`SignalOrbs.gainRandom/gain` 检查）；`SignalOrbBar` 的点击、`SignalReadyFx` 的雾气/橙红竖线特效都要求装备红樱；
  换成别的武器时已有信号球在 UI 上**变灰**（`OrbButton.setUsable(false)` 用 `tint(0x4A4A4A,0.85)`、白点也染灰）且不可点击，
  切回红樱恢复彩色可点（`SignalOrbBar.update` 用 `lastUsable` 检测变化并刷新）。
- **不支持强化卷轴**：`isUpgradable()=false`。
- **强化按钮**（`AC_ENHANCE`）：只能喂**近战武器**（`MeleeWeapon`，`WndBag.Mode.WEAPON`）→ `fedMelee++`，
  每喂 **1 把**近战武器红樱伤害 +1（用户 2026-12-28 改为 1 把；`flatBonus = fedMelee + ascension*3`，加到 `min/max`）。
- **升阶按钮**（`AC_ASCEND`）：只能喂另一把**红樱**（`WornShortsword`），最多 2 阶；每阶 +3 伤害。
  1 阶解锁效果①：消除信号球（任意颜色、每颗）累积 1 层剑意 `orbStacks`（上限 10 层），每层红樱伤害 +2%
  （`damageRoll` ×(1+0.02×stacks)）；2 阶解锁效果②：进入剑气状态时额外 +1 个剑意球（`SignalOrbs.enterSwordState`：总额外 3 个）。
- **商店固定刷新**：`ShopRoom.generateItems` 中仅当 `Dungeon.hero.heroClass == WARRIOR` 时每个商店额外上架一把红樱，
  售价固定 615 金币（`WornShortsword.PRICE=615`；`WndTradeItem.price` 对红樱特判直接返回 615，不乘 `5*(depth/5+1)` 深度倍率，之前 648 被放大成 6480）；其他角色游玩不刷新红樱。
- 存档字段：`hy_fed` / `hy_asc` / `hy_stacks`（`WornShortsword.storeInBundle/restoreFromBundle`）。

## 0.9 阿尔法专精（2026-12-29 改为「大招 / 核心被动」二选一）

阿尔法（WARRIOR）专精改为大招与核心被动二选一（`HeroSubClass.ULTIMATE`「终式·渊裂」/ `HeroSubClass.CORE_PASSIVE`「赤渊-刀光意」；
`HeroClass.WARRIOR`、`TomeOfMastery`、`WndClass`、`Badges` 映射已改；旧存档 `SIGNAL_BOOST` / `SWORD_INTENT` 读档时迁移为 `CORE_PASSIVE`）：

- **终式·渊裂（ULTIMATE，大招专精）**：大招「渊裂之术」总伤害 750% → **900%**（每段 pct ×1.2：七连 7×60% + 横扫 240% + 终斩 240%）。实现 `AlphaUltimateFx.specDamageMult`（`ULTIMATE_SPEC_MULT=1.20f`）。
- **赤渊-刀光意（CORE_PASSIVE，核心被动专精）**：合并原「星火·信号强化」与「月华·刀光剑意」全部强化——蓝球强化 5→**8 回合**、Adrenaline 同步 8 回合、强化近战附伤 4/8/12%→**6/12/18%**、强化额外剑气 8/16/24%→**12/24/36%**；剑意状态 6→**9 回合**、剑意球剑气 200%→**260%**、释放剑气的霸体 6→**9 回合**。
- 实现：`SignalBoost.isSignalBoostSpec`、`SignalOrbs.enterSwordState`、`SwordIntent.attack` 判断改为 `HeroSubClass.CORE_PASSIVE`；文案 `actors.hero.herosubclass.ultimate*` / `core_passive*`（`actors_zh.properties` UTF-8、`actors.properties` GBK）；调试修改器新增「专精·大招」「专精·核心被动」切换按钮。

## 1. 信号球系统（阿尔法 / WARRIOR）——已完成，勿重做

代码：`actors/hero/SignalOrbs.java`（规则/数据/存档）、`ui/SignalOrbBar.java`（横排 UI + 点击）、
`actors/buffs/SignalBoost.java`（蓝球强化）。设计规格：`docs/superpowers/specs/2026-12-27-blue-orb-boost-design.md`。

### 1.1 用户原始设计（权威规则）

- 阿尔法**攻击命中敌人**时，随机获得 1 个红 / 蓝 / 黄信号球（被闪避不获得、不加球）。
- 信号球单独排成**一排，位于物品栏（工具栏）上方**、固定在屏幕底部。
- 堆积方向按原始需求是**从右往左**堆积；**最多堆积 20 个，屏幕最多只显示 12 个**。
- **相邻连续的同色信号球成组**（不相邻的同色球不算一组），分组**从右往左**判定：从最右(最老)的球
  向左扫描，遇到连续同色的一段，从该段**右端**起每 3 个为一组（三连组）；三连取完后这段左边若还剩
  2 个同色相邻球 → 这 2 个也算一组（二连组）；只剩 1 个为散球。
  例（左→右）：RRR = 三连组；RR = 二连组；RRRR = 三连组(右3) + 左侧 1 散球；RRRRR = 右侧三连组 +
  左侧二连组；RRRRRR = 两个三连组；R B R B R = 各自散球，无组。
- **一组信号球与其他信号球之间用小白点隔开**（从右往左判定）：同组（三连组/二连组）内部没有白点；
  其余相邻球之间都有白点——组的左/右边界若还有下一颗球（散球或另一组）就有白点，两个相邻的散球
  （各自算独立单位）之间也有白点。参考图示例（左=新，右=老）：`[B][BBB][Y][RR][BBB]` →
  `B·BBB·Y·RR·BBB`（`·` 为白色小点）。
- 点击信号球可以消耗：点成组的球 → **直接消掉整组**（三连组消 3 个、二连组消 2 个）；
  点散球 → 只消耗该球（1 个）。
- 消除后剩余球按原顺序紧凑重排（不改变相对顺序）。

### 1.2 当前代码实际行为（截至最新提交，改动前先核对 `git log`）

- **对齐/堆积方向（用户确认的最终方案：右对齐 + 新球在左、老球在右）**：整排始终占屏幕**右侧固定
  12 格**区域（`BANK_W = 12*SLOT - (SLOT-ORB) = 142px`，右边缘距屏幕 `RIGHT_MARGIN=3`）；
  **新球在左、老球在右**：最老的球贴右边缘不动；新球插到 `SignalOrbs` 列表最左（`ORBS.add(0, color)`，
  列表左→右 = 新→老）；球少时整排仍靠右（最老球在右边缘），不占满 12 格。
  **新球不顶掉老球 / 隐藏堆**：屏幕只显示列表**末尾最老的 min(n,12) 个**（`start=max(0,n-12)`）；
  显示已满 12 个时，新获得的球进列表 index 0 并**在左侧隐藏不显示**（最多隐藏 8 个，总容量 20）。
  在可见行消耗球后，隐藏球从最左格**从左往右滑动填充**：消耗位置右侧的球位置不变，左侧的球向右滑一格补位，
  隐藏球从左侧进入最左格。
- **滑动动画**：`SignalOrbs.idAt(i)` 提供运行时稳定 id（不存档）；`SignalOrbBar.refresh()` 刷新前用
  `prevPos`（id → 旧格位 x）快照，新进场的球 `startSlide(-SLIDE_DIST=34)` 从格位左侧滑入 + 0.16s 放大脉冲，
  已在屏上的球若换格位则 `startSlide(oldX - targetX)` 从旧格位滑到新格位（消耗补位时都是向右滑）。
  滑动时长 0.10~0.28s（`SLIDE_SPEED=260`）。
- 布局公式：`count=min(n,12)`，`start=n-count`，`firstSlot=12-count`，第 k 个可见球（k=0 较新）
  放 `firstSlot+k` 格，`k=count-1`（最老、列表末尾）在 11 格（右边缘）。**不要再改成左对齐、
  新球加右侧、或让新球顶掉/挤出老球。**
- **尺寸**：球 `ORB=10`、格距 `SLOT=12`（2px 空位放 2×2 白点）、`HEIGHT=18`。10px 是因为
  uiCamera 宽度约 154~160（桌面窗口 320×540、zoom 2 → 160），12 个 14px 球放不下。
  布局区见 `SignalOrbBar` 常量与注释。
- **显示窗口**：存储 20 个（满了 `gainRandom()` 返回 -1，不再获得）；仅渲染最新/最右的 12 个
  （`start = max(0, n - 12)`，更早的左侧球不显示）。12 可被 3 整除，所以可见窗口内分组天然完整。
- **分组**：`SignalOrbs.groups()` 从右(末尾=最老)往左扫，按**相邻连续同色段**分组：对每段从右端
  每 3 个一组（三连组），剩下的段左端若还有 2 个相邻同色球 → 二连组；剩 1 个保持 -1。
  不相邻的同色球不归为同一组。返回每个球组号（-1=未成组）。
- **点击消耗**（`SignalOrbs.consumeAt(index)` 返回消除数量）：
  - 成组球 → 整组一起消掉（三连组 3 个 / 二连组 2 个）；
  - 散球（红/蓝/黄任意色，未成组）→ 只消掉该球（1 个）；
  - 因此单击蓝球消耗数仍为 1/2/3（三连 3 / 二连 2 / 单球 1），对应 `SignalBoost` 强化等级 1/2/3。
    （注意：按相邻连续分组后，未成组蓝球可能有多颗互不相邻的散球，点哪颗只消哪颗，不再一次清空所有
    未成组蓝球。）
- **蓝球效果（`SignalBoost`，用户 2026-12-28 重做）**：`SignalOrbBar.OrbButton.onClick()` 在点到蓝球时调用
  `SignalBoost.activate(hero, consumed)`：消耗蓝球进入**强化状态** 5 回合；若三消（consumed==3）同时获得
  `Adrenaline`（二倍速）5 回合。强化期间阿尔法每次**近战命中**按消球数额外附加 **2 次**伤害，每次为攻击伤害
  `hero.damageRoll()` 的 **4%/8%/12%**（消 1/2/3 个；`PCT_PER_TIER=0.04f`，`EXTRA_HITS=2`，
  `round(base * tier * 0.04)`，base>0 最低 1，base==0 时 damage(0)；`Hero.onAttackComplete` 命中块调用
  `SignalBoost.onMeleeHit`）。重复触发刷新时长并替换等级。投掷不触发、未命中不触发、主伤害击杀后剩余附伤不再结算。
  三消蓝球（consumed==3 且 color==BLUE）后设置 `SignalOrbs.blueTripleReady=true` 并调用 `SignalReadyFx.start()`：
  角色身边持续**雾气缭绕 + 红色竖线火花粒子**（`effects/SignalReadyFx.java`：作为 Group 加到 `weaponLayer` 并跟随英雄；
  每 0.07s 生成 1 个白色/冰白雾团 `signal_mist_puff.png` 32×32，缓慢上飘外扩、alpha 峰值约 0.40；每 0.09s 生成 1 条
  `signal_red_spark_line.png` 2×9 橙红色细竖线（很细小）向上飘起 14~24px/s；贴图脚本 `D:\temp\luna-art\make_blue_triple_ready_fx.py`）。
  该特效一直持续到**下一次任意三消触发剑意状态**（`SignalOrbBar.onClick` 里 `enterSwordState()` 后立即 `SignalReadyFx.stop()`；
  `SignalReadyFx.update` 也会在 `blueTripleReady` 为 false/英雄死亡时自动清除）；`SignalOrbBar.update` 负责读档/切层后恢复。
- **红/黄球效果**：
  - **红球（伤害/击飞机制）**：`actors/hero/RedOrbAttack.java`，点击红球时
    `SignalOrbBar.onClick` 在 `SignalRedSlashFx.show()` 后调用 `RedOrbAttack.use(consumed)`：
    **攻击范围 = 以自机为中心的 3 格（不含自机所在格）**（`SignalRedSlashFx.ATTACK_RANGE=3`）：
    目标 = `SignalRedSlashFx.targetsInRange(hero)` —— 所有存活、在 **heroFOV 内可见**、与自机切比雪夫
    `Dungeon.level.distance <= 3` 的 ENEMY 敌人都会各结算一份伤害（三消各自击飞 1 格）；范围内无可见敌人时
    只播自机前方的剑气、不结算伤害。`SignalRedSlashFx.show()` 在每个目标处各播一份斩击特效。
    （`SignalRedSlashFx.pickTarget(hero, maxDist)` 现在只给黄球 `YellowOrbDash` 单选目标用，带 5 格限制。）
    注意：**只选可见目标** —— 曾为“门后突袭”允许打关着的门后的敌人，但那种敌人精灵是隐藏的，伤害数字也
    显示在隐藏精灵上，玩家只看到剑气、看不到敌人也看不到伤害数字（误以为红球没伤害），已撤销该规则；
    “英雄在门后、敌人开门”的场景由 `levels/features/Door.enter` 修复：开门后**总是** `Dungeon.observe()`
    （原来只有门格已在旧 heroFOV 内才 observe，而信号球点击不占回合 `Hero.act` 不跑），重算 FOV 并让
    `afterObserve` 把 heroFOV 内的 `mob.sprite.visible` 置 true，敌人开门后立刻显示、可被红球选中。
    基础 = `hero.damageRoll()`；按消球数造成 **25% / 50% / 75%** 伤害（`round(base * consumed*0.25)`，必中，
    直接 `target.damage(dmg, hero)`；**base>0 时最低 1 点**，避免 25% 四舍五入成 0 被误认为没伤害；base==0 时
    照常调用 damage(0) 显示 “0”）。**三消 = 一次点击消耗 3 个同色红球（点击三连组，consumed>=3）**：
    **先击飞 1 格**（`KNOCK_POWER=1`；方向 = 自机→目标 8 方向 sign 再走 1 格；落点越界/solid/不可通行/被占
    → 不飞；合法则用 `KnockSlide` Visual 0.15s smoothstep 滑动，结束才更新 `target.pos` + `occupyCell` +
    `Dungeon.observe()` + `GameScene.updateFog()`；直接自己滑+落位，不走 `WandOfBlastWave.throwChar`/Actor
    延迟调度，避免 UI 点击回调里击退不生效），**再**结算 75% + 额外一次 75% 伤害（两次独立 damage，共 150%）。
    先击飞再伤害是为了防止目标被两段伤害直接打死而看不到击飞。红球不移动。
  - **黄球（向前突击 + 沿途伤害）**：剑气特效 `SignalSlashFx` + 位移 `YellowOrbDash.use(consumed)`：
    **攻击范围 = 5 格**（`YellowOrbDash.ATTACK_RANGE=5`）：目标 = `SignalRedSlashFx.pickTarget(hero, 5)`
    （优先 lastTarget，否则视野内最近的可见 ENEMY 且距离必须 ≤ 5 格）；5 格内没有可见敌人 → 不位移不伤害。
    自机沿直线突击穿过沿途敌人到目标身后
    （身后是墙/不可站立则与目标交换位置），滑到位/交换完成后对**沿途所有 ENEMY 敌人**（自机→落点直线
    `Ballistica.WONT_STOP` 到落点为止的格，去重，并保证主目标在内；落点为敌人原格时也在路径内）各造成一次伤害：
    **83.33% / 166.67% / 250%**（按消球数 consumed 1/2/3；原 250/500/750 的三分之一，`PCT_PER_ORB = 2.5f / 3f`，
    `round(hero.damageRoll() * consumed * (2.5/3))`，base>0 时最低 1；base==0 时 damage(0)）。
    无可见目标时不位移、不造成伤害（只播剑气）。
  - **核心被动·剑意状态**（用户需求；数据 `SignalOrbs` 状态位 + 战斗 `actors/hero/SwordIntent.java`：
    `SignalOrbBar.OrbButton.onClick` 里判定）：
    1) 先三消一次**蓝色**信号球（一次点击消耗 3 个同色蓝球，consumed==3 且 color==BLUE）→ `SignalOrbs.setBlueTripleReady(true)`；
    2) 之后**任意一次三消**（任意颜色，consumed==3，包括再次蓝色三消）→ `SwordIntent.backstep()` 后撤 1 格
       （面向反方向 0.18s 滑动，落点越界/墙/不可通行/被占则不后退）+ `SignalOrbs.enterSwordState()`：
       现有全部信号球转化为**剑意球**（`SWORD=3`，图标白色月牙剑气），最左额外获得 2 个剑意球（上限 20）；
       清除 blueTripleReady、swordState=true，并给英雄挂 6 回合计时 Buff `SwordState`
       （`actors/buffs/SwordState.java`，`DURATION=6f`；到期 `detach()` 调 `SignalOrbs.exitSwordState()`：
       剩余剑意球还原为随机普通球、blueTripleReady 清零，需重新“蓝球三消 + 任意三消”才能再进）；
       剑意状态期间普通攻击命中获得的球（`gainRandom`/`gain`）也固定为剑意球；状态随存档保存；
    3) 点击剑意球（散球 1 / 二连 2 / 三连 3）→ `SwordIntent.attack(consumed)`：先播挥剑动作
       （`hero.sprite.attack(cell, () -> hero.sprite.idle())`，朝目标格/面向方向，不触发 `onAttackComplete`），
       同时给英雄挂 **6 回合**霸体 `SwordArmor`
       （`SwordArmor.DURATION=6f`，重复释放刷新回 6 回合；免疫攻击 `Hero.damage` 直接 return，
       `Hero.add` 拦截 Paralysis/Vertigo，`WandOfBlastWave.throwChar` 跳过英雄 = 免疫攻击/麻痹/眩晕/击退），
       **类似投掷物品可选择攻击对象，攻击范围 20 格、不能穿墙**：优先 `QuickSlotButton.lastTarget`，否则视野内最近满足条件的敌人（`SwordIntent.pickTarget`/`isValidTarget`：存活 ENEMY、heroFOV、距离 ≤ `SwordQiFx.RANGE_TILES=20`、`lineClear` 用 `Ballistica.MAGIC_BOLT` 检查投掷路径无地形/角色阻挡），发射**单个较小的白色月牙剑气**沿 `Ballistica.MAGIC_BOLT` 投掷物路径飞向目标、撞墙/遇到第一个角色即停（`effects/SwordQiFx.launchAt`，素材 `signal_slash_wave.png`，缩放 0.28→0.36 约 27→35px 宽，`SPEED=380px/s`，有移动动画）；无可见敌人时朝面向方向直飞 6 格（撞墙前停，`launchForward`）；
       **一个剑气只能攻击一个敌人**：沿路径到达第一个存活 ENEMY 时先触发受击反馈（`HeroSprite.onAttackHit(mob)`，战士为 impactCross）再结算伤害，随即命中消失（不穿透、不伤害后面的敌人）；路径上没有敌人则飞到终点消失（终点兜底判定）；**每个被消耗的剑意球各造成一次 200% 攻击伤害**；**强化状态（SignalBoost）下消除剑意球额外释放 `EXTRA_QI_COUNT=2` 段剑气**，每段按消球数 1/2/3 造成 **8%/16%/24%** 攻击伤害（`EXTRA_QI_PCT_PER_ORB=0.08f`，`round(base*consumed*0.08)`，base>0 最低 1），错峰 0.08s/0.16s 发射，每段同样只命中路径上第一个敌人并带受击反馈
       （`DMG_PCT=2.0f`，`round(hero.damageRoll()*2.0)`，base>0 最低 1；base==0 时 damage(0)）；消耗 1 回合。
  - **回合消耗（所有颜色统一）**：每次点击消耗信号球都占用 **1 回合**（无论红/蓝/黄、消 1/2/3 个）。
    `OrbButton.onClick()` 开头要求 `hero.isAlive() && hero.ready`（未就绪时点击无效，避免免费消耗）；
    红/蓝/无位移目标的黄球：先 `hero.busy()` 并在 `TURN_SETTLE_DELAY=0.18s` 硬直（与黄球瞬身最短时长一致，
    期间不可操作）后由 `SignalOrbBar.TurnDelay`（Visual，加在 weaponLayer）调用 `hero.spendAndNext(1f)` 结算回合；
    黄球瞬身 `YellowOrbDash.use()` 返回 true 时由它在滑到位、更新完位置/视野后再 `spendAndNext(1f)`
    （`deferredTurn` 标记，避免重复扣回合）。注意：之前红/蓝在点击同一帧立即 spendAndNext，下一帧英雄就
    重新 ready，看起来像没占用回合，所以改成有短暂硬直后再结算。
  - 要加新效果在 `SignalOrbBar.OrbButton.onClick()` 按 color 分支，可仿照 `SignalBoost` 新建 Buff。
- **点击反馈**（`SignalOrbBar.playClickFeedback`，特效加在 SignalOrbBar 自身 → 继承 uiCamera 的 UI 坐标）：
  - 单球（散球）：球周围 8 颗同色/白色 `HeroTipSpark` 粒子 + 一圈小白环（`orb_ring.png`，`RingFx`，
    0.18s 从 0.35→0.85 放大淡出）+ 轻音效 `SND_CLICK`(0.7, 1.05~1.2) + `SND_DEWDROP`(0.5, 1.35~1.5)。
  - 成组（二连/三连）：组内每颗可见被消球周围各 5 颗同色粒子 + 组中心 10 颗放射粒子 + 组中心较大白环
    （二连 0.24s/1.4x，三连 0.30s/1.8x）+ `SND_DEWDROP`(0.9, 三连 1.05 / 二连 1.2) +
    `SND_EVOKE`(0.45, 1.3~1.45)。
  - 粒子色板 `ORB_PALETTE`（红/蓝/黄各 4 级浅→深），`spawnOrbSparks` / `spawnBurstSparks` 控制数量/速度/寿命。
  - **红/蓝/黄球各自专用点击音效**（`SignalOrbBar.orbSfx(color)`；单球 vol 0.85、成组 vol 1.0、pitch 1.0）：
    - **蓝球** `Assets.SND_BLUE_ORB = "snd_blue_orb.mp3"`：用户录屏
      `C:\Users\Administrator\Videos\屏幕录制\屏幕录制 2026-12-27 113856.mp4`（原音频 2.35s）取 0.68~1.90s；
      脚本 `make_blue_orb_sfx.py`。
    - **黄球** `Assets.SND_YELLOW_ORB = "snd_yellow_orb.mp3"`：用户录屏
      `C:\Users\Administrator\Videos\屏幕录制\屏幕录制 2026-12-27 114121.mp4`（原音频 2.60s）取 0.82~1.78s；
      脚本 `make_yellow_orb_sfx.py`。
    - **红球** `Assets.SND_RED_ORB = "snd_red_orb.mp3"`：用户录屏
      `C:\Users\Administrator\Videos\屏幕录制 2026-12-27 114313.mp4`（原音频 2.30s）取 0.56~1.90s；
      脚本 `make_red_orb_sfx.py`。
    - 三个片段都峰值归一到 0.9、20ms 淡入 / 80ms 淡出、44.1k 立体声 192k mp3。
      新音效需在 `SatoriPixelDungeon` 的 `Sample.INSTANCE.load(...)` 列表里注册
      （已加 SND_BLUE_ORB、SND_YELLOW_ORB、SND_RED_ORB）。
    - 这是新会话容易改错的地方：三种颜色都已在 `orbSfx` 映射；改某个颜色音效只改对应 mp3 和 Assets 常量。
  - 新资源 `orb_ring.png`（16×16 白环，脚本 `D:\temp\luna-art\make_orb_ring.py`）。
- **红球额外世界特效**（`effects/SignalRedSlashFx.java`，参考录屏 屏幕录制 2026-12-28 125356.mp4；**点击红球最主要的是“画三角的过程”**）：
  点击红球（散球/二连组/三连组都会）时 `SignalOrbBar.onClick` 调用 `SignalRedSlashFx.show()`，全部加在
  `GameScene.weaponLayer`；中心 = 目标敌人格（优先 `QuickSlotButton.lastTarget`，否则视野内最近 ENEMY；
  没有可见敌人则自机面向方向前方 20px）。特效本身为纯视觉；伤害/击飞由 RedOrbAttack.use(consumed) 另行结算（见 1.2 红/黄球效果）：
  - **画三角（`spawnTriangleThenSlash`，用户 2026-12-28 强调；参考手绘图 1→2→3 三笔箭头形笔画）**：围绕每个目标画一个随机轻微旋转（±10°）、
    纵向 ×0.8 压扁、外接半径 34px（用户要求整体再放大点：26→34px；刀光/碎片/火花同步放大并仍包在三角形内）的三角形；三条边按 0→1、1→2、2→0 依次用 `TriEdge`
    （`signal_red_tri_edge.png` 64×14 **白色**渐尖笔画 + 末端箭头）通过 `frame(RectF)` 从起点到终点裁剪逐段画出
    （每笔 `TRI_EDGE_TIME=0.08s`，延迟 0/`TRI_EDGE_DELAY=0.10`/0.20s），笔触头部有白色亮点 `EdgeHead`（`spark_white.png`）；
    **每一笔画完只保持 `TRI_HOLD=0.05s` 就 `TRI_FADE=0.14s` 淡出**——第一笔在第二/三笔出现时已消失，三角形不完整、
    呈“画一笔就消失”的趋势；同时弹出 7 枚白色三角碎片 `signal_red_tri_shard.png` 向外飞散。
    **三角与后面的刀光同时进行**（用户 2026-12-28；不再等 `TRI_TOTAL`）；素材脚本 `D:\temp\luna-art\make_red_triangle_fx.py`。
  - **中间三笔交叉白色刀光（像刀光插在敌人身上：参考图 9668da59…png + 视频帧 m_2.5.png；旧的 beams/burst/arc 多光束爆发已删除）**：
    在目标（敌人）身上依次插出两长一短三笔白色刀光——`\`（左上→右下穿过敌人，约 28px）、`/`（右上→左下穿过敌人，约 28px）、
    `—`（左→右微上斜短横线，约 19px），三笔在敌人处交叉；每笔起点粗亮、向敌人方向渐细，读作“刀光插到敌人身上”。
    **用户 2026-12-28 要求后面的刀光“小一点、再小一点、细一些”**：长度缩到约 55%、`SlashLine` 纵向缩放 0.78（整体放大）、三角碎片 scale 0.85、`EdgeHead` 2.8 倍。`SlashLine` 用 `signal_red_slash_line.png` 64×12（左端粗亮、向右渐细渐淡的白色笔触，脚本
    `D:\temp\luna-art\make_red_slash_line.py`）通过 `frame(RectF)` 从左到右裁剪画出：每笔 `SLASH_LINE_TIME=0.07s`，
    延迟 `0/0.05/0.10s`（与画三角同时），保持 `SLASH_LINE_HOLD=0.10s` 后 `SLASH_LINE_FADE=0.22s` 淡出。
    同时弹出 7 枚白色三角碎片（`signal_red_tri_shard.png`）+ 14 颗火花（白 50% / 冰白 0xE6EEFF 30% /
    红 0xE63B4E 12% / 深红 0xC4141C 8%，只伴一点点红火花）。
- **蓝球额外世界特效**（`effects/SignalCrackFx.java`，参考录屏 屏幕录制 2026-12-27 113856.mp4 的裂地效果）：
  点击蓝球（散球/二连组/三连组都会）时 `SignalOrbBar.onClick` 调用 `SignalCrackFx.show()`：
  - 自机周围地面裂痕：`signal_crack.png`（64×64 白色/冰蓝放射裂纹+暗描边+淡光晕，脚本
    `make_signal_crack.py`），加在 `GameScene.shadowLayer`（角色/怪物/墙之下，像地面裂开），
    中心=自机脚下（hero.sprite.center()+y6）；前 0.12s 从 0.7→1.0 倍展开，最后 0.35s 淡出，
    总时长 `DURATION=1.0s` 后自动销毁。
  - 白色粒子：`HeroTipSpark`（白/冰蓝 0xCFE8FF）加在 `GameScene.weaponLayer`；开场 10 颗，
    前 0.75s 每 0.05s 在自机周围半径 12~30px 随机位置向上飘 1 颗（life 0.35~0.8s）。
  - 与 `SignalBoost` 独立：点蓝球即触发，不要求强化状态；散球/成组点击都触发一次。
  - 改法：时长改 `SignalCrackFx.DURATION`；贴图改 `make_signal_crack.py`；粒子看 `spawnSpark` 与 `0.05f`；
    图层改 `show()` 里的 shadowLayer/weaponLayer。
- **黄球额外世界特效**（`effects/SignalSlashFx.java`，参考录屏 屏幕录制 2026-12-27 114121.mp4 的白色剑气；用户 2026-12-28 最终决定**改回最初这个版本**）：
  点击黄球（散球/二连组/三连组都会）时 `SignalOrbBar.onClick` 调用 `SignalSlashFx.show()`，全部加在
  `GameScene.weaponLayer`（世界坐标，角色/墙之上）：
  - 扩散白环 `signal_slash_ring.png`（96×96）：0.55s 内 0.25→1.25 倍，后段淡出；
  - 月牙剑气 `signal_slash_wave.png`（96×40）：主月牙 0.42s 0.55→1.55 倍向自机面向方向扫出（vx=±10），
    反向第二道延迟 0.10s（旋转 180°），第三道斜月牙延迟 0.18s（±28°）；
  - 前方星爆 `signal_slash_star.png`（32×32）：延迟 0.20s 出现在自机前方（facing 方向 22px），
    0.50s 0.45→1.55 倍，旋转 -40°/s；
  - 残留细弧剑光 `signal_slash_streak.png`（64×10）：4 条角度 -32/8/52/128°、延迟 0.10~0.34s、
    0.85s 内放大淡出并沿角度方向外移；
  - 火花：26 颗 `spark_white.png`（白 70% / 冰白 0xE6EEFF 30%，特效只用白色/冰白），
    0~0.45s 随机延迟，从中心向外喷（vx 偏向 facing 方向 10px/s）。
  - 素材脚本 `make_yellow_slash_fx.py`（生成 4 张 png，预览 `prev_signal_slash_*.png`）；
    改法：时长/大小改 `TimedFx` 构造参数（delay/dur/s0/s1/rotDeg/fadeStart）与 `SignalSlashFx.DURATION`。

- **黄球位移“瞬身斩”**（`effects/YellowOrbDash.java`，用户需求：用黄球移动到敌人身后；身后是墙则与敌人
  交换位置；过程要有移动动画 + 挥剑动画）。`SignalOrbBar.onClick` 点到黄球时在 `SignalSlashFx.show()` 后调用
  `YellowOrbDash.use()`：
  - 目标敌人：优先 `QuickSlotButton.lastTarget`（活着、ENEMY、在 `heroFOV` 内），否则视野内最近 ENEMY 怪物；
    没有可见敌人则只播剑气和点击反馈，不移动（黄球照常消耗）。
  - 身后格：`sign(enemy - hero)` 方向越过敌人一格；若在界内且 `!solid && passable && Actor.findChar==null`
    → 自机滑到身后格（敌人不动）；否则（墙/不可站立/越界/被占）→ 与敌人交换位置。
  - 动画：移动用 `Slide`/`SwapSlide`（`Visual` 子类，smoothstep 缓动，时长 clamp(距离*0.055s, 0.18s, 0.34s)）；
    挥剑用 `hero.sprite.attack(target.pos, () -> hero.sprite.idle())` —— 播放攻击帧 + `showWeapon` 的
    8 方向红剑挥砍/刀尖火花，但走带 callback 的重载所以**不会触发 `onAttackComplete`，不造成伤害**。
  - 结算：`hero.move(dest)`（交换时 `hero.move(enemyPos); enemy.move(heroPos)`）+ `occupyCell` +
    `Dungeon.observe()` + `GameScene.updateFog()` + `Camera.main.panFollow` + `hero.spendAndNext(1f)`（耗 1 回合）。
    入口有 `hero.isAlive() && hero.ready` 保护；要加伤害就把 `attack(target.pos, cb)` 换成真正的攻击流程。
- **UI**：`SignalOrbBar.HEIGHT=18`，放在 `GameScene` 工具栏正上方（`y = toolbar.top() - HEIGHT`，
  仅 WARRIOR 存活时显示）；`GameScene.layoutTags()` 在 `SignalOrbBar.isActiveHero()` 时把日志/标签
  上移同样高度。球 10×10（`ORB=10`），格距 `SLOT=12`（球间 2px 空位正好放 2×2 白点），右边距
  `RIGHT_MARGIN=3`，bank 宽 `BANK_W=142`。相邻两球满足
  `needsDot = !(同组 && 组号 != -1)`（只有同一组内部不画，其余相邻球之间都画）时，在 2px 空位里
  画白点（`x = bankLeft + k*SLOT + ORB`）。参考图 `[B][BBB][Y][RR][BBB] → B·BBB·Y·RR·BBB`。
  注意旧规则“两个散球之间不画点”已被参考图否掉。
- **贴图**：`signal_orbs.png`（32×10：红/蓝/黄各 10×10 三帧 + 白点帧 `(30,4,2,2)`，白点在 sheet 第 4~5 行），
  生成脚本 `D:\temp\luna-art\make_signal_orbs.py`；帧序 = `SignalOrbs.RED=0 / BLUE=1 / YELLOW=2`。
  注意：frame 的 y 必须是 `(ORB-2)/2=4`，写成 y=0 会采到透明行（曾导致白点不显示）。
- **刷新**：`SignalOrbs.revision()` 每次变化自增；`SignalOrbBar.update()` 轮询到变化即 `refresh()`；
  新球有 0.16s 放大脉冲。
- **获取钩子（命中才给）**：近战 `Hero.onAttackComplete()` 的 `if (hit && enemy != null)` 块；
  投掷 `Hero.shoot()` 的 `if (hit)` 块；法杖伤害 `Char.damage()` 中 `src instanceof Wand` 分支。
- **存档**：键 `signal_orbs`（`int[]` 颜色序列左→右），`Dungeon.saveGame` 调 `SignalOrbs.store`、
  `loadGame` 调 `restore`（旧档无键自动清空）、`Dungeon.init()` 调 `reset()`。

### 1.3 常见改动对照

| 想改什么 | 改哪里 |
|---|---|
| 上限 20 / 显示 12 | `SignalOrbs.MAX_ORBS` / `SignalOrbs.MAX_VISIBLE`（同时看 `SignalOrbBar.MAX`） |
| 获得概率/颜色权重 | `SignalOrbs.gainRandom()`（当前 `Random.Int(3)` 等概率） |
| 分组规则（相邻连续同色、从右往左：3 个一组 + 段左端余 2 个为二连组） | `SignalOrbs.groups()`（按连续同色段扫描，`p-left==2` 二连组分支） |
| 点击消耗规则 | `SignalOrbs.consumeAt()` 与 `SignalOrbBar.OrbButton.onClick()` |
| 蓝球强化数值/时长/次数 | `SignalBoost.DURATION`、`tier`、`PCT_PER_TIER=0.04f`（4/8/12%）、`EXTRA_HITS=2`、`onMeleeHit()`；额外剑气见 `SwordIntent.EXTRA_QI_COUNT=2` / `EXTRA_QI_PCT_PER_ORB=0.08f`（8/16/24%） |
| 白点规则 | `SignalOrbBar.needsDot()` |
| 排的位置/大小/间距 | `SignalOrbBar.HEIGHT`、`ORB/SLOT/RIGHT_MARGIN/BANK_W`、`GameScene` 里 `signalOrbs.setRect`、`layoutTags()` 的 `barBottom` |
| 球贴图/颜色 | 改 `D:\temp\luna-art\make_signal_orbs.py` 重新生成 `signal_orbs.png`（保持 3 帧 10×10 + 白点帧 (30,4,2,2)；改尺寸要同步 ORB/SLOT） |
| 对齐/堆积方向（当前：右对齐，新球在左、老球在右，满12后新球左侧隐藏，消耗后隐藏球左→右滑动补位） | `SignalOrbs.gainRandom/gain`（`add(0, ...)`）、`SignalOrbs.idAt`；`SignalOrbBar.refresh()` 的 `start=n-count`/`firstSlot+k`/`prevPos` + `OrbButton.startSlide`（`SLIDE_DIST/SLIDE_SPEED`）；用户已确认，勿改左对齐/新右旧左/新球顶老球 |
| 红球伤害/击飞 | `actors/hero/RedOrbAttack.java`：`PCT_PER_ORB=0.25`（1/2/3 消 = 25/50/75%，base>0 最低 1）、`EXTRA_TRIPLE_PCT=0.75`、`KNOCK_POWER=1`；入口 `RedOrbAttack.use(consumed)` |
| 黄球位移/伤害 | `effects/YellowOrbDash.java`（`use(consumed)`，`PCT_PER_ORB = 2.5f/3f` 即 1/2/3 消 = 83.33/166.67/250%，原 250/500/750 的 1/3）；剑气 `effects/SignalSlashFx.java` |
| 其它颜色新效果 | 新建 Buff（仿 `SignalBoost`）或 effects 类，在 `SignalOrbBar.OrbButton.onClick()` 按 color 分支调用 |

### 1.4 信号球提交历史（了解谁改过什么）

- `eba08eb` 初始实现：右对齐、从右往左堆积；同色每 3 个一组（非相邻）；白点分隔；点击消 1 或整组 3。
- `cebd959` / `4078b26` 蓝球强化 `SignalBoost`（用户在设计文档中确认的方案）+ 未成组蓝球一次清空。
- `6a92aed` 曾改为左对齐、从左往右堆积（新会话的改动）。
- 用户先要求“右对齐排列、保留蓝球强化”→ 回退为右对齐；随后确认最终方案：**右对齐固定 12 格 bank，
  新球在左、老球在右，整体靠屏幕右侧**（`SignalOrbs` 新球 `add(0,...)` 插最左；球 10×10 以放下 12 格）；
  **新球不顶掉老球**：显示满 12 个后新球在左侧隐藏堆（总上限 20），消耗可见球后隐藏球从左往右滑动补位
  （稳定 id + 旧位置快照实现补位滑动；新进场球从左侧 34px 滑入，0.16s 放大脉冲）。
  蓝球强化 `SignalBoost` 保留。

## 2. 攻击动画与命中反馈（4 个已做角色）

**核心原则：受击反馈特效只在真实命中时触发；敌人闪避（`Char.attack` 返回 false）时不触发任何受击特效。**
攻击动画（武器挥动等）每次攻击都播放，命中特效单独在命中判定成功后生成。

### 2.1 流程

1. 近战：`Hero.actAttack` → `HeroSprite.attack(cell)` → `showWeapon(cell)` **只播武器动作**
   （`HeroWeapon.showDirected/showThrust` 或 `HeroRing.show`）。
2. 攻击帧播完：`CharSprite.onComplete(attack)` → `Hero.onAttackComplete()` → `boolean hit = attack(enemy)`
   （内部 `Char.attack` 掷命中，闪避走 miss 分支返回 false）。
3. 命中块 `if (hit && enemy != null)`（`Hero.java`）统一触发：
   - `SignalOrbs.gainRandom()`（阿尔法，信号球）；
   - `((HeroSprite) sprite).onAttackHit(enemy)`（各角色受击特效，**按 heroClass 分支**）；
   - `SignalBoost.onMeleeHit(this, enemy)`（阿尔法蓝球强化附伤）。
4. 远程/投掷：`HeroSprite.zap(cell)` → `showGun(cell)` 只播罗兰枪械 8 向瞄准后坐力动画；
   命中血溅在真正命中后：法杖 → `Char.damage(dmg, src instanceof Wand)` 钩子 → `onGunHit`；
   投掷 → `Hero.shoot()` 命中 → `onGunHit`（阿尔法投掷命中同样加球）。

### 2.2 角色 → 攻击动作 / 命中反馈对照

| 角色 | HeroClass | 近战动作（每次攻击） | 命中反馈（仅命中，`HeroSprite.onAttackHit`） | 贴图 | 生成脚本 (`D:\temp\luna-art\`) |
|---|---|---|---|---|---|
| 阿尔法 | `WARRIOR` | `weapon_warrior.png` 28×5，grip(6.5,2.5)，tip 21.5，8 向挥砍弧 + 刀尖火花 | `HeroSlashFx.impactCross`：银白交叉双斩 X + 猩红核心 + 血迹/2px 血滴 + 8 颗银白/红火花 + 5 颗暗红血滴粒子（重力 +14），8 方向选帧 | `slash_hit_mage.png`（24×24×8 帧，192×24） | `make_mage_slash_hit.py` |
| 罗兰（近战） | `MAGE` | `weapon_mage.png` 48×12，grip(15.5,5.5)，tip 31，手部轨迹 `MAGE_HAND_PATH`，8 向 | `HeroSlashFx.impactBlunt`：钝击冲击波 4 段圆弧 + 方头粗十字 + 暖白中心 + 灰白碎块尘埃（慢速），贴图已叠血迹/血丝/20 血滴 | `impact_blunt.png` 31×31 | `make_blunt_hit.py` |
| 罗兰（远程/投掷） | `MAGE` | `weapon_mage_gun.png` 46×12，grip(5,9)，tip 40，8 向瞄准后坐力（kick 2.2、抬枪 -12°），`HeroWeapon.STYLE_RECOIL` | `HeroSprite.onGunHit` → `HeroThrustFx.impact`：血色溅射 + 14 颗血滴粒子 | `thrust_impact.png` 32×32 | `make_thrust_fx.py` |
| 拉弥亚 | `ROGUE` | `weapon_rogue.png` 100×13（原 1622×203 预缩小），scale 0.7，grip(38,9)，tip 43，8 向突刺（前刺 0.18~0.46）；V 型空气楔 `thrust_streak.png` 54×19 + 3 层冰蓝残影（0.15s）+ 冰蓝尖端火花 | `HeroThrustFx.impact`：血色溅射 `thrust_impact.png` + 14 颗血滴粒子（0.30s） | `thrust_streak.png`、`thrust_impact.png` | `make_thrust_fx.py` |
| 露娜 | `HUNTRESS` | `ring_huntress.png` 16 帧 32×32（一整圈），在目标格旋转 0.42s，中心比格子中心高 6px；**上下分两半**：上半进 `shadowLayer`（敌后），下半进 `weaponLayer`（敌前） | `HeroRingFx.impact`：4 帧 31×31 向内切割螺旋（外→内收缩成中心闪光）+ 10 颗向心螺旋火花（0.26s） | `impact_ring.png`（4 帧 124×31） | `make_ring_hit.py` |
| 灰鸦指挥官 | `MAHOU_SHOUJO` | 暂未做武器动作/特效（`showWeapon` 无分支） | 无 | — | — |

旧版 `HeroSlashFx.impact`（`slash_hit.png` 月牙细斩）当前未被调用，保留备用。

### 2.3 实现要点 / 怎么改

- `HeroSprite.showWeapon(cell)`：按 heroClass 传贴图、grip、tipLen、handPath、方向给 `HeroWeapon`/`HeroRing`。
  **不要在这里生成命中特效**。`HeroSprite.attackDirection(cell)` 返回“朝右等效屏幕角”
  （右 0、右下 45、下 90、右上 -45、上 -90；左侧镜像为等效右向角），`HeroWeapon` 内部按
  `facingLeft()` 做水平翻转/角度取负。`screenDeg = 目标在左 ? 180 - aim : aim`（用于 8 方向斩击选帧）。
- `HeroSprite.onAttackHit(enemy)`：受击特效中心为 `DungeonTilemap.tileCenterToWorld(enemy.pos)`，
  y 偏移：斩击/钝击/突刺/枪为 `-2f`，露娜环刃为 `-6f`。新增角色：在这里加 `else if` 分支；
  新特效方法放到 `HeroSlashFx`/`HeroThrustFx`/`HeroRingFx`（统一 `add()` 到 `GameScene.weaponLayer`），
  素材放 `assets/`，生成脚本放 `D:\temp\luna-art\`。
- `HeroWeapon`：`STYLE_SWING`（挥砍弧 -110→-130→+50→+75 三段 + `aimDeg` 旋转 + 刀尖火花）、
  `STYLE_RECOIL`（枪：`kick=2.2`、`tilt=-12`、节奏 0.12/0.78，沿 `aimDeg` 偏转）、
  `STYLE_THRUST`（突刺：拉回 0.18、前刺 0.28、回收；`ghost/streak/冰蓝火花` 属于攻击动作，每次攻击都播）。
  `DURATION=0.33s` 与攻击帧（5 帧 @15fps）对齐。`verticalEdgeFlip = !texture.equals("weapon_warrior.png")`
  （只有阿尔法红剑不垂直翻转；罗兰枪刃垂直翻转，左向用 180°−角，其他水平镜像）。
  改手感：改 `updatePose` 的角度/节奏/常量；改 `SPARK_SPACING` 改刀尖火花密度。
- `HeroRing`：只负责旋转动画（16 帧），命中反馈已拆到 `HeroRingFx`，**不要**在 `HeroRing.update` 里再生成受击特效。
- `HeroThrustFx.impact` 被拉弥亚近战与罗兰远程枪共用（血溅）；`ghost/streak` 只用于攻击动作。
- 特效节奏：`HeroSlashFx.impactCross` MAX_LIFE 0.22s；`impactBlunt` 0.24s；`HeroThrustFx.impact` 0.30s；
  `HeroRingFx.impact` 0.26s。粒子颜色/速度/数量都在对应方法里（`HeroTipSpark` 为方形像素粒子）。
- 判定必须真实：不要用 `Actor.findChar(cell) != null` 代替命中判定（之前就是按“格子里有敌人”生成，导致闪避也出特效）。

## 3. 图层（`scenes/GameScene.java`）

绘制顺序（从下到上）：地面 tiles → 物品 heaps → `shadowLayer`（英雄影子、露娜环刃上半等）→ `mobs`（敌人）
→ `raisedTerrain`（高草）→ `heroLayer`（主角，高于高草）→ `walls` / `customWalls` / `wallBlocking`
（墙遮挡角色）→ `weaponLayer`（武器、斩击/受击特效、环刃下半，位于墙和角色之上）→ 其它 effects / UI。

- 修复记录：`ca4e820` 把 `heroLayer` 提到 `walls` 之前，解决“第一角色图层高于墙”。
- 露娜环刃上半从 `target.parent.addToBack` 改为进 `shadowLayer`（否则主角在其他敌人上方时上半环会跑到敌人前面）。
- UI 层：`StatusPane` 顶部、`Toolbar` 底部（物品栏/快捷栏）、`SignalOrbBar` 紧贴 toolbar 上方；
  `GameScene.layoutTags()` 负责 log/提示标签让位（`barBottom = SignalOrbBar.isActiveHero() ? HEIGHT : 0`）。

## 4. 其它已完成的 mod 内容（简要索引）

- **首页/菜单背景**：`ui/FoliaTitleBackground.java`（Title/Welcome/About/Badges/Changes/Rankings/Start/Surface 都用）：
  `title_bg_luna.png`（`blue_moon_cover.jpg` 裁 (70,20,530,480)→780×780，模糊 4px）+ `title_bg_veil.png`
  （暗灰 56%→黑 84% 渐变）+ `#2E3036` 灰黑竖线；慢速放大晃动，baseScale 1.32。
  脚本：`make_title_bg_cover.py`、`make_veil_gradient.py`。
- **标题**：`banners.png` 字母暗红、头像上撇号灰色 (154,152,158)/(122,120,127)、闪烁特效猩红；两侧火焰猩红（实色混合叠加两次）。脚本 `make_banner_red.py`、`make_apostrophe_dark.py`。火焰粒子 `effects/Fireball.java`（猩红 0xFF3B2A~0xA01412）。
- **UI 配色**：`chrome.png` 暗灰框 + 红底；`Window.TITLE_COLOR=0xFFE6E4EA`、`SHPX_COLOR=0xFFC9C7CE`。
- **BGM**：首页 `Assets.THEMEOFSATORI = "theme_luna.ogg"`（Blue Moon）；按层 `GameScene`：depth 0 `bgm_study.ogg`
  (LAMIA-part1)，1–4 `bgm_sewers.ogg` (LAMIA-part2)，5 `bgm_boss1.ogg` (LAMIA-part3)，6+ `game.ogg`。
- **文本**：`messages/actors/actors_zh.properties` 等已改为 PGR 五人设定与选人文本；剧情“古明地觉/觉的书房/觉小姐”
  → “露娜/露娜小姐”；`AboutScene` 重写（含开发交流群 1091767355）；`vLuna_1_Changes.java` 为 v0.1 changelog（含来路/致谢）。
  旧设定词（紫/恋/符卡/隙间/半灵/白楼剑/绯想之剑/赫卡提亚/八云紫等约 98 条）待用户指定批量替换，脚本 `D:\temp\luna-art\find_old_lore.py`、`export_texts.py`、`game_texts_old_lore.md`。
- **武器物品图标**：`weapon_warrior/mage/rogue` 攻击图标改自 `items.png` 索引 96（红剑）/101（罗兰枪刃 X）/100（蓝矛）/98（红黑环），`assignItemRect` 16×16；脚本 `make_weapon_icons.py`。
  贴图：`weapon_warrior.png`、`weapon_mage.png`、`weapon_mage_gun.png`、`weapon_rogue.png`、`ring_huntress.png`。
- **5 角色初始**：`HeroClass.java` 各 `init*`；未做：第 5 角色武器/小图标（`MahoStaff` 现共用 `MAGES_STAFF` 图标可接受）。

## 5. 资源 / 脚本清单（`D:\temp\luna-art\`）

- 信号球：`make_signal_orbs.py` → `signal_orbs.png`，预览 `signal_orbs_preview.png`
- 阿尔法命中：`make_mage_slash_hit.py` → `slash_hit_mage.png`，预览 `slash_hit_mage_preview.png`
- 罗兰钝击：`make_blunt_hit.py` → `impact_blunt.png`，预览 `impact_blunt_preview.png`
- 拉弥亚/枪远程：`make_thrust_fx.py` → `thrust_streak.png`、`thrust_impact.png`
- 露娜：`make_ring_hit.py` → `impact_ring.png`，预览 `impact_ring_preview.png`；`make_ring_strip.py` → `ring_huntress.png`
- 武器/枪/矛：`make_mage_weapons*.py`、`make_gun_sprite*.py`、`make_spear_*.py`、`make_weapons.py`
- 信号球点击反馈：`make_orb_ring.py` → `orb_ring.png`（16×16 白环），预览 `orb_ring_preview.png`；
  `make_blue_orb_sfx.py` → `android/src/main/assets/snd_blue_orb.mp3`（蓝球点击音效，来自用户录屏）；
  `make_yellow_orb_sfx.py` → `android/src/main/assets/snd_yellow_orb.mp3`（黄球点击音效，来自用户录屏）；
  `make_red_orb_sfx.py` → `android/src/main/assets/snd_red_orb.mp3`（红球点击音效，来自用户录屏）；
  `make_signal_crack.py` → `android/src/main/assets/signal_crack.png`（蓝球点击地面裂痕，64×64），
  预览 `signal_crack_preview.png`；
  `make_yellow_slash_fx.py` → `signal_slash_wave.png`（96×40）、`signal_slash_ring.png`（96×96）、
  `signal_slash_star.png`（32×32）、`signal_slash_streak.png`（64×10）（黄球点击剑气），
  预览 `prev_signal_slash_wave/ring/star/streak.png`；
  `make_red_slash_fx.py` → `signal_red_beam.png`（96×18）、`signal_red_burst.png`（48×48）、
  `signal_red_arc.png`（64×24）（红球点击斩击），预览 `prev_signal_red_beam/burst/arc.png`
- 标题/UI：`make_title_bg_cover.py`、`make_veil_gradient.py`、`make_banner_red.py`、`make_apostrophe_dark.py`、`make_chrome_red.py`
- 会话笔记（历史）：`D:\temp\luna-art\SESSION_NOTES.md`

## 6. 构建 / 运行 / 提交

```powershell
# 构建 APK
$env:JAVA_HOME='D:\Tools\jdk8'; $env:GRADLE_USER_HOME='D:\caches\gradle';
$env:ANDROID_HOME='D:\Android\sdk'; $env:ANDROID_SDK_ROOT='D:\Android\sdk'
& D:\Tools\gradle\gradle-5.6.4\bin\gradle.bat :android:assembleDebug --console=plain --no-daemon
# 产物：D:\mywork\luna-s-dungeon\android\build\outputs\apk\debug\android-debug.apk

# 桌面实测：先杀旧窗口
Get-Process java -ErrorAction SilentlyContinue | Where-Object { $_.MainWindowTitle -like '*Luna*' -or $_.MainWindowTitle -like '*Crash*' } | Stop-Process -Force
Start-Process cmd.exe "/c","D:\Tools\gradle\gradle-5.6.4\bin\gradle.bat :desktop:runDebug --console=plain --no-daemon > D:\temp\luna-art\desktop_runN.log 2>&1"
# 约 40s 后 Win32 SetWindowPos/SetForegroundWindow 置顶；日志在 D:\temp\luna-art\desktop_run*.log
```

- git 全路径 `C:\Program Files\Git\cmd\git.exe`；推送需 `GIT_TERMINAL_PROMPT=0` + 循环重试
  （`-c http.lowSpeedLimit=0 -c http.lowSpeedTime=20`，5s 间隔最多 12 次；网络差时多试）。
- 每次改完：重编 APK → 重启桌面 → `git add -A && git commit` → 后台重试 push → 回复极简并给完整路径。

## 7. 待办 / 未定

- 信号球：红球（25/50/75% 伤害 + 三消额外 75% 并击飞 2 格）、蓝球（SignalBoost 强化）、黄球（剑气 + 瞬身斩到敌后/交换）均已实现；对齐/堆积已确认固定为“右对齐，新球在左、老球在右，满 12 后新球左侧隐藏不顶掉老球，消耗后隐藏球从左往右滑动补位”。
- 第 5 角色灰鸦指挥官武器/特效/图标未做。
- 剧情旧设定文本约 98 条待批量替换。
- 信号球消耗后的通用技能效果（当前仅蓝球强化 `SignalBoost`）。

- **信号球位置（2026-12-28 手机适配）**：`SignalOrbBar.refresh` 默认以 Toolbar 背包按钮（`Toolbar.inventoryCenterX/onLeft`）上方为起点对齐：普通布局信号球整排右边界 = min(背包按钮右边界 - RIGHT_MARGIN, 屏幕宽 - 2)，向左延伸；flipToolbar（背包在左半边）时左边界 = 背包左边界 + RIGHT_MARGIN，右侧夹到屏幕宽 - 2；可用宽度 < BANK_W 时按比例缩小整排（pitch=SLOT*scale、orb=ORB*scale、dots 同步 scale）保证 12 格全部留在屏幕内（手机窄屏 uiCamera 宽度可能 <142px 会溢出）；并夹取在屏幕宽度内（左右各留 2px），`SignalOrbBar.update` 在背包锚点变化时自动重新 refresh。修复手机信号球跑出屏幕外。

## 0.6 「意识卡槽」与「意识」（2026-12-28，替换第三只眼）

- **第三只眼 → 意识卡槽**：`items/BrokenSeal.java` 改名「意识卡槽」（`items.brokenseal.*`、`items.armor.armor.detach_seal`、
  `seal_attached`、选人界面 `warrior_desc_misc`）；原机制保留（安装到护甲 / 随护甲转移 / 携带一次升级 /
  逆元护盾上限护甲等级+阶数+1）；**随机移动（传送）效果已删除**（`AC_TP`、`manaRequire`、`ScrollOfTeleportation` 相关代码已移除）。
- **护甲新增按钮「搭配意识」**（`Armor.AC_MEMORY`，仅 `seal != null` 时在 `Armor.actions` 出现）→ `windows/WndMemorySlots.java`：
  **2 排 × 3 列（3 列 2 行）共 6 格**；号位**上排 1 2 3，下排 4 5 6**，
  `WndMemorySlots.slotForGrid(i)` 换算；空位点击弹出背包选号位一致的 `items/Memory`「意识」放入 `BrokenSeal.memories[slot-1]`，
  已搭配点击卸下回背包（满则掉脚下）；每颗意识使 `Hero.drRoll` **防御 +1**。
- **意识套装「巴顿」**（`items/Memory.java`，`SET_PATTON`）：6 张卡（1..6 号位，`Memory.patton(slot)` / `Memory.randomCard()`），售价 110；
  - 2 件套：攻击 +3%（`Hero.damageRoll`）、伤害 +7%（`Hero.attackProc`）。
  - 4 件套：额外伤害加成 +10%（合计伤害 +17%）；攻击使目标陷入「刺伤」（`actors/buffs/Puncture.java`，8 回合，
    `Char.damage` 中受到的伤害 ×1.07 即伤害抗性 -7%）；同一目标 10 回合冷却（`PunctureCooldown`）；
    攻击已刺伤目标触发爆炸 200% 伤害（`PunctureBoomCooldown` 6 回合冷却）。
- **获取途径**：每两层（偶数层非 Boss 层）全图随机掉落 1 张（`Level.create` → `itemsToSpawn`）；开宝箱 20% 概率与其他物品同时掉落
  （`Heap.open`）；打怪 8% 小概率掉落、Boss 必掉 1 张（`Mob.rollToDropLoot`，Yog 四拳头不单独掉落）；
  商店 NPC 对话菜单（`Shopkeeper.menu`）新增「购买意识」→ `windows/WndBuyMemories.java`（巴顿/达尔文/凯瑟琳/腓特烈四套各六张不同号位，每张 110 金币，
  直接扣 `Dungeon.gold`；每套 3 行×2 列紧凑按钮布局；标题「购买意识（四套）」）。
- 调试修改器「获得意识」给随机号位巴顿/达尔文/凯瑟琳/腓特烈意识；「获得巴顿全套」「获得达尔文全套」「获得凯瑟琳全套」「获得腓特烈全套」给 1..6 号位各一张；「获得意识卡槽」给卡槽。
- **意识套装「达尔文」**（`items/Memory.java`，`SET_DARWIN`）：6 张卡（1..6 号位，`Memory.darwin(slot)` / `Memory.randomCard()` 四套各 1/4 随机），售价 110；
  - 2 件套：每消除 1 个信号球，额外伤害加成 +3%，持续 4 回合，最多叠加 5 层（+15%），重复触发刷新持续时间。
    实现：`actors/buffs/DarwinBoost.java`（FlavourBuff，`DURATION=4f`、`BONUS_PER_STACK=0.03f`、`MAX_STACKS=5`，`storeInBundle/restoreFromBundle` 保存层数）；
    入口 `SignalOrbBar.onClick` 消球后 `DarwinSet.onOrbConsumed(hero, consumed, color)` → `DarwinBoost.onOrbsConsumed`（一次消 N 球叠 N 层，`Buff.prolong` 刷新 4 回合）；
    伤害结算 `Hero.damageRoll()` 中按 `1 + 0.03 * stacks` 乘算（与巴顿 2 件套乘算叠加）。
  - 4 件套：消除红/蓝/黄信号球时记录该颜色标记（`actors/buffs/DarwinMarks.java`，无到期 Buff 随英雄存档，3 位掩码 RED=1/BLUE=2/YELLOW=4，剑意球不计，有标记时显示金色 MARK 图标）；
    三色集齐（7）后以角色为中心释放直径 10 格（半径 5 格，切比雪夫距离）冲击波，对范围内 `heroFOV` 可见存活敌人造成 200% `hero.damageRoll()` 伤害并清空标记，
    视觉 `effects/DarwinShockwaveFx.java`（双圈金白 `signal_slash_ring.png` 扩散至约 10 格直径 + 18 颗金白火花，`weaponLayer`）；逻辑 `actors/hero/DarwinSet.java`（`SHOCKWAVE_PCT=2.0f`）。
- **意识套装「凯瑟琳」**（`items/Memory.java`，`SET_CATHERINE`，用户 2026-12-28 新增第三套，与巴顿/达尔文并存）：6 张卡（1..6 号位，`Memory.catherine(slot)`），售价 110；
  - 2 件套：3 消技能使目标防御降低 20%（受到的伤害 ×1.2，持续 8 回合，10 回合冷却）。
    实现：`actors/buffs/CatherineDefenseDown.java`（`MULT=1.2f`，`Char.damage` 在巴顿刺伤 ×1.07 之后乘算）、
    `actors/buffs/CatherineDefenseCooldown.java`（英雄全局 10 回合冷却）；入口 `actors/hero/CatherineSet.java` 的 `tryDefenseDown`：
    红球 `RedOrbAttack.use`、黄球 `YellowOrbDash.damageVictims`、剑意 `SwordIntent.attack` 在 consumed==3 且伤害结算前对命中目标施加；
    蓝球 3 消无直接目标，`SignalOrbBar.onClick` 调 `CatherineSet.onBlueTriple(hero)`，取 5 格内最近可见敌人为目标；施加后当前 3 消即享受 +20%。
  - 4 件套：受到伤害时获得 10 点生命护盾（`actors/buffs/CatherineShield.java`，继承 `ShieldBuff`，`SHIELD_AMOUNT=10`）并使自身伤害 +15% 持续 5 回合
    （`actors/buffs/CatherinePower.java`，`Hero.damageRoll()` 在达尔文加成之后乘算），8 回合全局冷却（`actors/buffs/CatherineRageCooldown.java`）；
    入口 `Hero.damage` 在 `super.damage(dmg, src)` 后（`dmg>0`、仍存活、排除 `Hunger` 与 `Viscosity.DeferedDamage`）调 `CatherineSet.onHeroDamaged(this)`。
  - 参考图来源：用户 2026-12-28 第二轮消息的 3 张黑发红玫瑰哥特少女附件，落盘 `D:\temp\luna-art\catherine_ref\catherine_ref_1..3.png`（350×441 RGBA），
    从左往右 1/4、2/5、3/6 号位；旧 Downloads 白发图属于达尔文，不要混用。`Memory.SET_DARWIN` 与旧存档 `"darwin"` 保持原样，不做映射/改名。
- **意识套装「腓特烈」**（`items/Memory.java`，`SET_FREDERICK`，用户 2026-12-28 第三轮新增第四套，与巴顿/达尔文/凯瑟琳并存）：6 张卡（1..6 号位，`Memory.frederick(slot)`），售价 110；
  - 2 件套：每次闪避获得 5% 额外伤害加成（`actors/buffs/FrederickBoost.java`，`BONUS_PER_STACK=0.05f`、`MAX_STACKS=3`、`DURATION=5f`；`Hero.damageRoll()` 乘算 `1+0.05*stacks`），
    持续 5 回合、最多 3 层、重复触发刷新持续时间；每次闪避另有 15% 概率获得二倍速（沿用 `Adrenaline`，5 回合；`Char.speed()` 中速度 ×2）。
  - 4 件套：闪避时使全场存活敌人速度减半（复用 `Slow`，`Char.spend` 中 timeScale ×0.5，持续 4 回合）并使自身对来自敌人的伤害减免 15%
    （`actors/buffs/FrederickGuard.java`，`DAMAGE_REDUCTION=0.15f`，`Hero.damage` 中对 `src instanceof Char && alignment == ENEMY` 的伤害乘算），持续 4 回合，8 回合全局冷却（`actors/buffs/FrederickGuardCooldown.java`）。
  - 入口：`actors/hero/FrederickSet.java` 的 `onHeroDodged(Hero)`，由 `Char.hit(attacker, defender, magic)` 判定未命中且 `defender == Dungeon.hero`、攻击者为 ENEMY 时调用；同一闪避同时触发 2 件套叠层与 4 件套（若 ≥4 件且冷却结束）。
  - 参考图来源：用户 2026-12-28 第三轮消息的 3 张银发粉黑裙少女附件，落盘 `D:\temp\luna-art\frederick_ref\frederick_ref_1..3.png`（350×441 RGBA），从左往右 1/4、2/5、3/6 号位。
- **卡片像素画**：16×16，来自用户给的 3 张巴顿立绘按号位裁切缩放（1/4 号位=举刀前倾图，2/5 号位=粉外套站姿图，3/6 号位=红雷动态图），
  左上角金色号位数字 + 1px 深色描边；写入 `android/src/main/assets/items.png` 496..501 号格
  （`ItemSpriteSheet.PATTON_MEMORY_1..6 = xy(1,32)`，rect 16×16），`Memory.updateImage()` 按套装+号位切换；脚本 `D:\temp\luna-art\gen_patton_cards_from_refs.py`（从 `items_before_patton.png` 重建）。
  达尔文卡片同样 16×16（3 张立绘按 1/4、2/5、3/6 裁切缩放），写入 `items.png` 502..507（`DARWIN_MEMORY_1..6 = xy(7,32)`）；
  脚本 `D:\temp\luna-art\gen_darwin_cards_from_refs.py`（从 `items_before_darwin.png` 重建）。两套脚本各自会覆盖 items.png，先跑巴顿再跑达尔文。
  凯瑟琳卡片 16×16（`catherine_ref_1..3.png` 按 1/4、2/5、3/6 裁切缩放），写入 `items.png` 512..517（`CATHERINE_MEMORY_1..6 = xy(1,33)`）；
  `items.png` 已从 256×512 扩高到 256×528（新增 row 33），脚本 `D:\temp\luna-art\gen_catherine_cards_from_refs.py` 从
  `D:\temp\luna-art\items_before_catherine_third.png`（256×512 含巴顿+达尔文）恢复后只写 512..517，并断言前 512 像素行未变；不要用旧的 `items_before_catherine.png`。
  腓特烈卡片 16×16（`frederick_ref_1..3.png` 按 1/4、2/5、3/6 裁切缩放），写入 `items.png` 528..533（`FREDERICK_MEMORY_1..6 = xy(1,34)`）；
  `items.png` 已从 256×528 扩高到 256×544（新增 row 34），脚本 `D:\temp\luna-art\gen_frederick_cards_from_refs.py` 从
  `D:\temp\luna-art\items_before_frederick_fourth.png`（256×528 含巴顿+达尔文+凯瑟琳）恢复后只写 528..533，并断言前 528 像素行未变。
- **高清大图**：用户 2026-12-28 要求单击可看高清大图。`Memory.artAsset()` 按套装+号位分组返回 `patton_art_1..3.png` / `darwin_art_1..3.png` / `catherine_art_1..3.png` / `frederick_art_1..3.png`
  （1/4→1、2/5→2、3/6→3；原始分辨率立绘裁掉透明边后放 `android/src/main/assets/`）；
  `WndItem` / `WndInfoItem` 在卡片图标 + 标题 + 说明区域覆盖透明 `Button`，单击该区域打开 `WndMemoryArt`
  （线性过滤，按最大 144×104 等比缩放，单击任意处/返回关闭）；底部「放下/扔出」按钮优先级更高不受影响。
- **文案**：`items_zh.properties` / `items.properties` 新增 `items.memory.name_darwin`、`items.memory.desc_darwin`、`items.memory.name_catherine`、`items.memory.desc_catherine`、`items.memory.name_frederick`、`items.memory.desc_frederick`（`Memory.name()/desc()` 按套装取 key）。

## 0.10 阿尔法大招「次元斩」动作/特效预览（2026-12-28，2026-12-29 修订）

- 参考视频 `屏幕录制 2026-12-28 234428.mp4`；`effects/AlphaUltimateFx.java` 提供 `playA()`（STYLE_A，6.7s 纯场内像素次元斩）与 `playB()`（STYLE_B，真实 6.7s = 开场 CG 2.05s + 其他特效 4.65s）；调试修改器新增「大招A·场内」「大招B·特写」预览（仅 WARRIOR；不结算伤害/能量，正式能量系统后续接入；设计文档 `docs/superpowers/specs/2026-12-28-alpha-ultimate-fx-design.md`）。
- 方案 A 分镜（6.70s，音频与参考视频 0-6.60s 连续一致、台词完整）：0.00-0.80 蓄势 → 0.80 一闪（残影/长斜斩/闪屏）→ 1.00 黑洞球出现（0.80-2.05 保留完整台词段、不提前打连斩）→ 2.05-4.30 七连次元斩（斩击 2.15/2.45/2.75/3.05/3.35/3.65/3.95；亮斩 + 暗红裂痕 + 星爆/火花 + 「连斩 ×N」）→ 4.30 横扫 → 5.40 终斩（三层粉白光环/交叉斩/34 火花/闪屏/震屏）→ 6.7 结束。
- 方案 B 分镜（真实 6.70s）：**0.00-2.05s 释放大招第一时间只亮 CG**——全屏纯黑底幕（alpha 1.0）+ 固定屏幕中心锚点（每帧按 (屏宽-缩放后宽)/2, (屏高-缩放后高)/2 居中，不用 origin）并 cover 铺满：横屏用 `alpha_ult_cutin.png`（1280×720），竖屏/小窗（宽高比<0.95）改用 `alpha_ult_cutin_portrait.png`（720×1280 脸部特写，`D:\temp\luna-art\make_alpha_ult_cutin_portrait.py` 生成；无黑边，滑入/轻缩放/淡出），期间时间轴暂停、不生成/不更新任何其他特效、CG 上不叠任何斩线/闪屏，音效 `snd_alpha_ult_cg.mp3`（0-2.05 完整台词段）→ CG 消失后接 combo 音，2.09 一闪 / 2.20 黑洞球+连斩文字 / 2.30-4.10 七连 / 4.30 横扫 / 5.40 终斩 / 6.7 结束。
- **图层修复**：`GameScene.ultimateLayer`（在 `fog`/状态层之上、HUD 之下的世界坐标层）承载全部大招世界特效，避免被未探索黑色区域遮住；`GameScene.ultimateUiLayer`（所有 HUD 之上、`uiCamera` 屏幕坐标）承载暗角、闪屏、方案 B 底幕/CG、连斩文字。旧 `weaponLayer` 在 fog 之下，不要放大招特效。
- 素材：脚本 `D:\temp\luna-art\make_alpha_ultimate_fx.py` 生成 `alpha_ult_slash.png`(256×28)、`alpha_ult_rift.png`(256×32)、`alpha_ult_ring.png`(256×256)、`alpha_ult_orb.png`(128×128)、`alpha_ult_vignette.png`(256×144)、`alpha_ult_flash.png`(8×8)、`alpha_ult_cutin.png`(1280×720，取自参考视频 1.8s 帧裁掉 HUD)；预览 `D:\temp\luna-art\alpha_ult_fx_preview.png`。
- 音效：脚本 `D:\temp\luna-art\make_alpha_ult_sfx.py` 从参考视频连续截 6 段 `snd_alpha_ult_{charge,dash_cutin,cg,combo,sweep,finish}.mp3`（0-6.60s 完整台词/打击音、无截断无重叠；A/B 共用，B 开场用 cg 整段），已加入 `Assets.SND_ALPHA_ULT_*` 和 `SatoriPixelDungeon` 的 `Sample.load`。
- 大招图标（用户提供）：`alpha_ult_icon.png`（原图 70×66 白色斩击线稿居中到 72×72 透明底，源 `D:\temp\luna-art\alpha_ult_icon_ref\icon_ref_1.png`），常量 `Assets.ALPHA_ULT_ICON`，供后续能量槽/大招按钮使用。

## 0.11 阿尔法大招能量系统（2026-12-29）

- `Hero.energy`：0..`MAX_ENERGY`=60，`ULT_ENERGY`=45；随存档保存（`energy` 字段，旧存档默认 0）。`Hero.addEnergy(int)` / `ultReady()` / `spendUltEnergy()`。
- 积攒：阿尔法**近战普攻命中** +1（`Hero.onAttackComplete` 的 `hit && enemy!=null` 内，被闪避不加）；**每消除 1 个信号球** +1（`SignalOrbBar.OrbButton.onClick` 按 `consumed` 加）。上限 60。
- 顶部状态栏 `StatusPane`：在生命条/蓝条下面新增 2px 能量条（y=9，x=30）：底槽 `energy_bar_bg.png`（深色 + x=37 金刻度=45/60），填充 `energy_bar.png` 按 `energy/60` 缩放；≥45 呼吸闪烁。脚本 `D:\temp\luna-art\make_energy_bar.py`。
- 角色属性 `WndHero$StatsTab`：新增「能量」`energy/60`（`windows.wndhero$statstab.energy`，中英文/GBK 已加）。
- 大招按钮 `ui/AlphaUltimateButton.java`：仅阿尔法 `energy ≥45` 时显示（右下角、信号球条上方，`alpha_ult_orb.png` + 脉冲 `alpha_ult_ring.png` + 用户图标 `alpha_ult_icon.png`）；`GameScene.update` 统一维护 `visible/active`（ready 且非演出中）。点击扣 45 能量 + `hero.busy()` 锁输入 + `AlphaUltimateFx.playB(onFinished)` 播放方案 B（开场优先只亮 CG 2.05s，之后其他特效）→ 结束回调 `hero.spendAndNext(1f)` 结算 1 回合并恢复输入。
- 调试修改器新增「能量 +15」「能量 = 60」；原「大招A·场内」「大招B·特写」仍为不扣能量/回合的预览。

## 0.12 阿尔法大招「渊裂之术」名称与伤害（2026-12-29）

- 名称 **渊裂之术**（`AlphaUltimateFx.ULT_NAME`）：释放时屏幕上方居中显示名字约 1.3s（B 在 CG 消失后显示）；`WndHero` 属性页新增「大招」行（阿尔法=渊裂之术，其余=—；属性窗 HEIGHT 120→170 容纳新行）。
- 目标「前方」：`AlphaUltimateFx.pickFrontTarget(hero, 8)` 取自机面向半区（`facingLeft`）内可见存活 ENEMY 中最近者（8 格）；释放瞬间锁定主目标 + 其周围 2 格（切比雪夫）内可见存活敌人为 victims。
- 伤害共 **750%**：七连每次 50%（7×50%=350%，`comboHit` 各结算）+ 横扫 200%（`sweepStrike`）+ 终斩 200%（`finisher`）；每段 `m.damage(dmg, hero)`，`baseDamage=hero.damageRoll()` 在释放瞬间抓取，`Math.max(1, Math.round(base* pct + carry))` 并保留四舍五入 carry；目标死亡跳过后续；base=0 伤害 0。`AlphaUltimateFx.TOTAL_DAMAGE_PCT=7.50f`。
- 调试预览（大招A/B）同样结算伤害；正式释放仍走按钮（扣 45 能量、锁输入、结束 `hero.spendAndNext(1f)`）。

## 0.13 小屏 UI 修复：可见性/文本溢出与作弊菜单滑动（2026-12-29）

- **文字被遮住 / 跨出屏幕**：手机竖屏 UI 逻辑宽约 135，`WndBuyMemories` 原固定宽 148、`WndDebugCheats` 原固定宽 136 超出屏幕，导致标题/提示/状态文字左右被裁。两窗口改为宽度自适应：`min(原宽, 屏宽 - 6)`（`PixelScene.uiCamera.width`）；`tip`/`goldLabel`/`status` 用 `maxWidth(contentWidth - 4)` 正确换行；按钮宽度按内容宽重新计算。
- **作弊菜单可滑动**：`WndDebugCheats` 全部内容（标题、状态、按钮）放入 `com.watabou.noosa.ui.Component` 作为 `ScrollPane` 内容；滚动区高度 `min(contentH, uiH - 30)`，底部「关闭」按钮固定不滚；窗口总高 ≤ 屏高。`ScrollPane` 的 `PointerController` 会优先拦截点击，因此覆盖 `ScrollPane.onClick(x,y)`（content 相机坐标）按按钮 `inside` 命中后调用其动作（`CheatButton.perform`）。
- **购买意识窗口**：同样放入 `ScrollPane`（滚动区 `min(contentH, uiH - 34)`，底部关闭固定），`onClick` 按 `buyButtons[s][slot-1].inside` 转发调用 `buy(s, slot)`。
- 改动文件：`windows/WndDebugCheats.java`、`windows/WndBuyMemories.java`。

## 0.14 意识机制检查（2026-12-29）

- 静态检查四套意识触发链（装备卡槽 → 件数统计 → 触发 → Buff/伤害结算）：巴顿/达尔文/凯瑟琳/腓特烈全部已接入；每颗意识防御 +1（`Hero.drRoll`）。
- 修复巴顿 2/4 件套伤害加成此前只在 `Hero.attackProc`（普通/投掷攻击）生效、信号球技能/大招/达尔文冲击波等 `hero.damageRoll()` 伤害吃不到的问题：`+3% 攻击`、`+7% 伤害`、4 件套额外 `+10%` 统一在 `Hero.damageRoll()` 中乘算；`attackProc` 只保留 4 件套刺伤/爆炸；爆炸改为 `damageRoll()*2`（不再重复乘 1.17）。
- 触发入口：巴顿 4 件套刺伤/爆炸 `Hero.attackProc`（`Puncture`×1.07 在 `Char.damage`）；达尔文 2/4 件套 `SignalOrbBar.onClick → DarwinSet.onOrbConsumed`（`DarwinBoost` 在 `Hero.damageRoll`，`DarwinMarks` + `DarwinShockwaveFx`）；凯瑟琳 2 件套红/黄/剑意/蓝三消 → `CatherineSet.tryDefenseDown/onBlueTriple`（`Char.damage`×1.2），4 件套 `Hero.damage → CatherineSet.onHeroDamaged`（`CatherineShield`+`CatherinePower`）；腓特烈 2/4 件套 `Char.hit` 闪避 → `FrederickSet.onHeroDodged`（`FrederickBoost`/`Adrenaline`/`Slow`/`FrederickGuard`）。

## 0.15 第五套意识「库莉珂」（2026-12-29）

- 名称/资源：`Memory.SET_KURIKO="kuriko"`；6 张 1..6 号位，售价 110；卡片 `items.png` 544..549（`ItemSpriteSheet.KURIKO_MEMORY_1..6 = xy(1,35)`，图集扩高到 256×560），高清大图 `kuriko_art_1..3.png`；参考图 `D:\temp\luna-art\kuriko_ref\kuriko_ref_1..3.png`（1/4、2/5、3/6），脚本 `D:\temp\luna-art\gen_kuriko_cards_from_refs.py`，基准备份 `D:\temp\luna-art\items_before_kuriko_fifth.png`。商店/调试修改器「获得库莉珂全套」/随机五套各 1/5；角色属性增加 `name_kuriko/desc_kuriko` 文案（`items_zh.properties`/`items.properties` 独立行）。
- 2 件套：消球额外获得 20% 能量、必杀技（大招）所需能量 -20%。实现：`Hero.energy` 改为 float（旧存档整数用 `Bundle.getFloat` 兼容）；`Hero.addOrbEnergy(consumed)` 装备库莉珂 ≥2 件时 `consumed*1.2`（普通 `addEnergy` 仅普攻 +1）；`Hero.ultEnergyCost()` 返回 45 或 36；`ultReady()/spendUltEnergy()`、大招按钮显示（`GameScene` 用 `ultReady()`）、`WndHero` 用 `energyText()`（保留 1 位小数）。能量条底槽不再烘焙刻度，`StatusPane` 用金色 1×2 `ColorBlock` 按 `ultEnergyCost()/60` 动态画门槛线。
- 4 件套：释放大招时（`AlphaUltimateButton.onClick` 成功 `playB` 后调 `KurikoSet.onUltReleased(hero)`；需库莉珂 ≥4 件）——`KurikoPower`：`Hero.damageRoll` 乘 `1+0.15`，10 回合；`KurikoStance`：霸体（免疫 Paralysis/Vertigo/击退，`Hero.add` 与 `WandOfBlastWave.throwChar` 检查；不免疫伤害），5 回合；`KurikoGuard`：`Hero.damage` 乘 `1-0.20`，5 回合；重复释放 `Buff.prolong` 刷新。

## 0.16 发布初始化、开发者入口密码与大招 CG 开关（2026-12-29）

- **为什么之前有多余装备/全角色解锁**：`DeviceCompat.isDebug()` 通过 `Game.version` 是否含 `INDEV` 判断（Android debug 包带 `versionNameSuffix '-INDEV'`），导致 `HeroClass.initCommon` 给每个角色塞入整套测试装备（`Shuriken 10`、升级卷轴 10、各种药水/戒指/Ankh/Amulet/三向剑/精通卷轴等）、`HeroClass.isLocked()` 直接返回 false 全角色解锁；同时 `Badges.DEV_MODE=true` 在启动时 `Badges.unlockAll()` 解锁全部成就。修复：`DeviceCompat.isDebug()` 固定返回 `false`、`Badges.DEV_MODE=false`、移除 Android debug 的 `-INDEV` 后缀；新角色只拿正常初始物品，其他角色恢复正常解锁条件。
- **一次性初始化**：`SatoriPixelDungeon.create()` 调 `resetOldDataOnce()`：首次运行本版本（`SPDSettings` 标记 `clean_reset_20261229`）删除 `game0..game4`、`badges.dat`、`journal.dat`、`rankings.dat`、`bones.dat` 并清空内存 `GamesInProgress` 缓存；之后不再重复清。
- **开发者入口与密码**：主菜单「关于」页左下角新增「开发者入口」按钮 → `WndDevPassword(..., MENU_PASSWORD=114514, ...)` 输入密码 **114514** → `Badges.unlockCharacters()` 直接解锁法师/盗贼/女猎手/魔少女（写入解锁徽章并保存）；游戏内暂停菜单「开发者模式」密码改为 **1919810**（`WndDevPassword.GAME_PASSWORD`）→ `DebugCheats.enabled=true` 显示左上角调试修改器齿轮。`WndDevPassword` 支持标题/密码/回调通用构造。
- **大招 CG 开关**：设置 → 用户界面新增「大招 CG（开=方案B / 关=方案A）」(`SPDSettings.alphaUltCg()`, 默认开，`windows.wndsettings$uitab.ult_cg`)；`AlphaUltimateButton` 释放时按开关选择 `AlphaUltimateFx.playB(onFinished)`（B 方案：开场 CG 2.05s → 其他特效）或 `playA(onFinished)`（A 方案：纯场内次元斩 6.7s）；WndSettings 高度 138→162 容纳新复选框。

## 0.17 窗口/文本框小屏适配（2026-12-29）

- 新增 `ui/WindowFit`：按 `PixelScene.uiCamera` 逻辑尺寸夹取窗口宽高（竖屏最小逻辑宽 135、横屏最小逻辑高 160），提供 `maxWidth/maxHeight/width/height`。
- 文本类窗口内容超屏时自动改滚动（`ScrollPane`，标题/按钮固定）：
  - `WndMessage`（角色初始装备/技能/专精/解锁说明，选人界面长文本）、`WndTitledMessage`、`WndInfoItem`（意识卡点击看大图保留）、`WndItem`（说明区滚动、动作按钮固定底部）、`WndChooseWay`（专精二选一）、`WndOptions`、`WndStory`（章节过场）、`WndClass` 的天赋/专精 Tab。
- 选人/主界面框：`WndStartGame` 宽度 150→按屏宽夹取，高度按屏高夹取，5 个头像按钮与立绘自适应缩放；`StartScene` 存档槽宽/高/间距自适应；`WndGameInProgress` 高度按属性行动态计算；`WndHero` 高度夹取并小屏压缩行距；`WndChallenges` 行高自适应；`WndDevPassword`/`WndMemoryArt` 宽度按屏宽夹取。

- 2026-12-29：修复文案乱码——字体不支持 `→` 符号，`core_passive_desc` 改为「5 回合提升至 8 回合」等中文表述，`desc_kuriko` 改为「45 降低至 36」；同步清理 `warrior_desc_subclasses` 中旧的星火/月华专精说明，改为指向新的「终式·渊裂 / 赤渊-刀光意」。

- 2026-12-29：修复大招按钮「图标在乱转」——`AlphaUltimateButton.update` 去掉光环/黑球角度旋转（angle 固定 0），仅保留呼吸缩放与透明度脉冲。

- 2026-12-29：大招按钮重做——`AlphaUltimateButton.center()` 把 `origin` 设为贴图中心（修复此前围绕左上角乱转/偏移），光环顺时针自转（55°/s）；图标下方新增淡蓝色透明雷达：`alpha_ult_radar.png`（淡蓝色半透明圆盘，无网格）与 `alpha_ult_radar_sweep.png`（顺时针 90°/s 扫描扇形，路径留蓝色渐淡拖尾）；贴图脚本 `D:\temp\luna-art\make_alpha_ult_radar.py`。

- 2026-12-29：大招按钮光环 `HALO_SIZE` 38→42 并改到最上层（套在雷达/按钮最外沿），`GameScene` 中按钮位置左移/上移 6px（`width-38`, `toolbar.top()-SignalOrbBar.HEIGHT-40`）避免光环被屏幕右缘裁切。

- 2026-12-29：修复打开调试修改器报错 `NullPointerException at ScrollPane.layout(ScrollPane.java:64)`——`ScrollPane.setRect()` 的 layout 需要 `camera()`，必须先 `add(pane)` 再 `setRect`。已修正 `WndDebugCheats`、`WndBuyMemories`、`WndMessage`、`WndTitledMessage`、`WndInfoItem`、`WndItem`、`WndChooseWay`、`WndOptions`、`WndStory`；`WndClass` 的 Tab 在构造时未挂到窗口，改为加入窗口后再 `layoutPane()`。

- 2026-12-29：修复作弊菜单等滚动窗口错位——`ScrollPane.setRect()` 依赖 Window 的最终相机尺寸，必须先 `resize()` 窗口（及 `add(pane)`）后再 `setRect()`。已修正 `WndDebugCheats`/`WndBuyMemories`/`WndMessage`/`WndTitledMessage`/`WndInfoItem`/`WndItem`/`WndChooseWay`/`WndOptions`/`WndStory`/`WndClass`。

- 2026-12-29：调试修改器标题「调试修改器」与状态文字移出 ScrollPane，固定在窗口顶部（按钮列表从 `listTop=status.bottom()+3` 开始滚动），避免滚动态遮住顶部文本。

- 2026-12-29：调试修改器顶部再留白——标题 y=8、标题与状态间距 6、状态与按钮列表间距 8；窗口高度改为 `listTop+paneH+4+16+4`，避免文字被边框/按钮遮挡。

- 2026-12-29：调试修改器状态文字第二行被遮修复——`updateStatus()` 提前到计算 `listTop` 之前，按实际两行高度留出 8px 间距。

- 2026-12-29：大招按钮整体移到左下角（`GameScene` 中 `x = 8`，y 仍在信号球条上方 `toolbar.top()-SignalOrbBar.HEIGHT-40`），光环外沿距左 2px 不裁切。

- 2026-12-29：阿尔法大招范围改为以自机为半径 **6 格**（`Dungeon.level.distance`），victims 仅包含面向方向（特效方向，`facingLeft` 半区）内可见存活敌人；与特效方向相反的背后敌人不受伤（不再以目标为中心波及 2 格）。`pickFrontTarget(hero, 6)`。

- 2026-12-29：明确大招命中方向判定 `inFrontHalf(dx, facingLeft)`：正方向半区含正前方、正前方左右两侧（dx=0）与左右斜前方（投影>=0）全部可命中；只有反方向一侧（背后，投影<0）不受伤。

- 2026-12-29：剑意球剑气改为**可穿透敌人、不能穿墙**——`SwordQiFx.launchAt` 用 `Ballistica.STOP_TERRAIN` 沿自机→目标方向取到墙/不可通行格前或 20 格射程；`Crescent.update` 经过每个存活敌人依次回调（`hitMobs` 去重）后继续飞，终点补齐遗漏；强化状态额外剑气同样穿透。

- 2026-12-29：设置里开关文案精简为「大招 CG」（去掉括号说明，避免文字过长与复选框重叠）；`windows_zh.properties` 与 GBK `windows.properties` 同步。

- 2026-12-29：阿尔法大招改为**群攻 + 必中**：victims = 以自机为半径 6 格（`Dungeon.level.distance`）内 360° 全方向所有可见存活敌人，取消面向/背后方向限制；目标选择 `pickNearestTarget(hero,6)` 取任意方向最近敌人作特效落点；伤害仍直接 `mob.damage(dmg, hero)`（不走 `Char.hit` 命中/闪避判定 = 必中），每段必中。

- 2026-12-29：按用户要求把大招按钮还原为预览图版本（`alpha_ult_radar_preview.png`）：`HALO_SIZE=38` 光环在下层自转、`alpha_ult_radar.png`/`alpha_ult_radar_sweep.png` 恢复为未增强版本（淡蓝半透明圆盘 + 顺时针扫描拖尾，无网格），图标在最上；按钮位置保持左下角不动。

- 2026-12-29：大招按钮位置也还原到预览图时期：右下角 `uiCamera.width-32, toolbar.top()-SignalOrbBar.HEIGHT-34`（此前左移撤回）。

- 2026-12-29：大招按钮左移避让右侧提示标签（Attack/Loot/Action/Resume 24px 宽，x=width-24）：`GameScene` 改为 `uiCamera.width-64, toolbar.top()-SignalOrbBar.HEIGHT-34`，按钮右缘 width-34、光环右缘约 width-30，与标签留约 6px 间隙不被遮挡。

- 2026-12-29：大招按钮以右侧「敌怪按钮」（AttackIndicator，宽 24，左缘 tagLeft=width-24）为边界：`GameScene.layoutTags()` 中设 `rightLimit = tagLeft - 2`，x = rightLimit - 19.6（光环半径） - 15（按钮半宽）；整个按钮+光环都在敌怪按钮左侧不被遮挡。flipTags 开启时保持右边距。
