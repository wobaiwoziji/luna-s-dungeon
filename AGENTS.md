# Luna's Pixel Dungeon 仓库约定（新会话必读）

- 这是一个已进行中的战双帕弥什主题 mod，**不是从零开始的项目**。动任何机制前先读：
  - `docs/LUNA_MOD_DESIGN.md`（总设计/改动对照/构建命令）
  - `docs/superpowers/specs/2026-12-27-blue-orb-boost-design.md`（蓝球强化设计）
- **信号球系统已完成**（`actors/hero/SignalOrbs.java`、`ui/SignalOrbBar.java`、`actors/buffs/SignalBoost.java`），
  规则：命中随机得红/蓝/黄球；物品栏上方一排、**右对齐、固定 12 格**（整排靠屏幕右侧；**新球在左、
  老球在右**，`SignalOrbs` 新球 `add(0,...)`，球 10×10、格距 12）；**新球不顶掉老球**：最多存 20、
  屏幕只显示最老的 12 个，满 12 后新球在左侧隐藏不显示，消耗可见球后隐藏球从左往右滑动补位
  （新进场球从左侧 34px 滑入）；
  分组：**相邻连续的同色球**成组、**从右往左**判定（不相邻的同色球不算一组）：连续同色段从右端起每 3 个
  一组（三连组），段左端余 2 个相邻同色球为二连组，余 1 个为散球；只有同组内部无白点，其余相邻球
  之间都有白点（组|别的球、散球|散球都画，参考图 `[B][BBB][Y][RR][BBB] → B·BBB·Y·RR·BBB`）；
  点击消整组（3 或 2 个）或散球 1 个；
  三消蓝球后（`SignalOrbs.blueTripleReady`）角色身边持续**雾气 + 红色竖线火花粒子**特效 `effects.SignalReadyFx`（Group 跟随英雄：每 0.07s 白色雾团 `signal_mist_puff.png` + 每 0.09s `signal_red_spark_line.png` 红色竖线上升；持续到下一次任意三消触发剑意状态时 `SignalReadyFx.stop()` 解除；`SignalOrbBar.update` 自动恢复）。
  蓝球消耗进入强化状态 `SignalBoost` 5 回合（等级=消球数 1/2/3），三消同时给 `Adrenaline` 二倍速 5 回合；强化期间近战命中按消球数额外附加 2 次伤害，每次 4%/8%/12% 攻击伤害（`PCT_PER_TIER=0.04f`、`EXTRA_HITS=2`，`round(base*tier*0.04)`，base>0 最低 1）；强化状态下消除剑意球额外释放 2 段剑气，每段 8%/16%/24% 攻击伤害（`SwordIntent.EXTRA_QI_COUNT=2`、`EXTRA_QI_PCT_PER_ORB=0.08f`）；点击反馈：单球=球周围粒子+小白环+轻音效，成组=每颗被消球粒子+
  组中心放射粒子+大白环+较响音效（`SignalOrbBar.playClickFeedback`，光环 `orb_ring.png`）；
  三色点击音效均来自用户录屏并由 `SignalOrbBar.orbSfx(color)` 映射：红 `SND_RED_ORB=snd_red_orb.mp3`
  （0.56~1.90s，`make_red_orb_sfx.py`）、蓝 `SND_BLUE_ORB=snd_blue_orb.mp3`（0.68~1.90s，`make_blue_orb_sfx.py`）、
  黄 `SND_YELLOW_ORB=snd_yellow_orb.mp3`（0.82~1.78s，`make_yellow_orb_sfx.py`）；
  新音效必须在 `SatoriPixelDungeon` 的 Sample.load 列表注册。
  红球攻击范围 = **以自机为中心的 3 格（不含自机）**（`SignalRedSlashFx.ATTACK_RANGE=3`）：
  `SignalRedSlashFx.targetsInRange(hero)` = 所有存活、heroFOV 可见、`Dungeon.level.distance <= 3` 的 ENEMY；
  每个目标各结算一份伤害，`SignalRedSlashFx.show()` 在每个目标处各播一份斩击特效（无目标则播自机前方）。
  **不要**允许打不可见敌人（伤害数字会显示在隐藏精灵上，玩家以为没伤害）；`levels/features/Door.enter` 已改为
  开门后总是 `Dungeon.observe()`，修复“英雄在门后、敌人开门后敌人不显示”。
  特效（参考录屏 2026-12-28 125356.mp4 + 用户手绘图，**点击红球最主要的是画三角过程，整个特效白色、只伴一点点红色火花**）：
  先 `spawnTriangleThenSlash` 围绕目标画三角形——三边按 0→1、1→2、2→0 顺序用 `TriEdge`（`signal_red_tri_edge.png`
  64×14 白色渐尖笔画+末端箭头，frame 裁剪从起点画到终点，每笔 `TRI_EDGE_TIME=0.08s`，延迟 0/0.10/0.20s，头部白点
  `EdgeHead`）；**每笔 `TRI_HOLD=0.05s` 后 `TRI_FADE=0.14s` 淡出（画一笔就消失，三角形不完整）**，弹出 7 枚白色
  **画三角与交叉刀光同时进行**（不再等 TRI_TOTAL）：在目标身上依次插出**三笔交叉白色刀光**（参考图 9668da59…png + 视频帧 m_2.5.png：像刀光插到敌人身上；
  `\` 长斜线、`/` 长斜线、`—` 短横线，起点粗亮、向敌人方向渐细；**刀光必须被三角形包住**（斜线 28px / 横线 19px，纵向缩放 0.78，碎片 scale 0.85；2026-12-28 用户要求红球特效整体再放大点））
  脚本 `make_red_slash_line.py`），每笔 `SLASH_LINE_TIME=0.07s`、延迟 0/0.05/0.10s、保持 0.10s 后 0.22s 淡出；
  另加 14 颗火花（白/冰白为主 + 约 20% 红火花）。**旧的 beams/burst/arc 多光束星爆弧斩已全部删除（不要加回来）**；
  `weaponLayer`；素材脚本 `make_red_triangle_fx.py`（三角）与 `make_red_slash_line.py`（斩线）。
  伤害由 `actors/hero/RedOrbAttack.use(consumed)` 对每个目标结算：按消球数 25%/50%/75% 攻击伤害
  （= `hero.damageRoll()` 的 消耗数*25%；base>0 时最低 1 点，base==0 也调 damage(0) 显示“0”）；
  三消（**一次点击消耗 3 个同色红球**，点击三连组）对每个目标**先**沿自机→敌人方向击退 **1 格**
  （`KnockSlide` Visual 0.15s 滑动 + 落位更新 pos/occupyCell，落点越界/墙/不可通行/被占则不飞），**再**结算
  75% + 额外 75%（两次独立伤害）。
  点击蓝球还有额外世界特效 `effects.SignalCrackFx.show()`：自机周围地面裂痕（`signal_crack.png` 加在
  `shadowLayer`）+ 白色粒子（`weaponLayer`），约 1 秒后消失（散球/二连/三连都触发，与 SignalBoost 独立）。
  点击黄球有额外世界特效 `effects.SignalSlashFx.show()`：自机周围白色剑气（`signal_slash_ring.png` 扩散环、
  `signal_slash_wave.png` 月牙斩、`signal_slash_star.png` 前方星爆、`signal_slash_streak.png` 残留细弧、
  纯白色/冰白火花（特效只用白色，不要用黄色）；全部在 `weaponLayer`，约 1.1 秒后消失；素材脚本 `make_yellow_slash_fx.py`）。
  **用户 2026-12-28 最终决定：黄色信号球特效固定用这个最初版本，不要再改成月牙椭圆/细线光环等方案。**
  点击黄球还会调用 `effects.YellowOrbDash.use(consumed)`：向前突击穿过沿途敌人到目标身后（身后是墙/不可站立
  则与敌人交换位置），自机滑动 + 挥剑动画（`hero.sprite.attack(cell, callback)`）；滑到位/交换完成后对沿途
  所有可见 ENEMY 敌人各造成一次 **83.33%/166.67%/250%** 伤害（按消耗数 1/2/3；原 250/500/750 的三分之一：
  `PCT_PER_ORB=2.5f/3f`，`round(hero.damageRoll()*consumed*(2.5/3))`，base>0 最低 1），消耗 1 回合；
  黄球攻击范围 = **5 格**（`YellowOrbDash.ATTACK_RANGE=5`）：目标 = `SignalRedSlashFx.pickTarget(hero, 5)`
  （优先 `QuickSlotButton.lastTarget`，否则视野内最近且距离 ≤ 5 的 ENEMY）；5 格内没有可见敌人则只播特效
  不移动不伤害。
  **消耗信号球占用回合**：每次点击消耗（红/蓝/黄任意、1/2/3 个）都占 1 回合；`OrbButton.onClick` 要求
  `hero.ready`；红/蓝/黄无位移时先 `hero.busy()` + `TURN_SETTLE_DELAY=0.18s` 硬直（`SignalOrbBar.TurnDelay`
  Visual 加在 weaponLayer），到点再 `hero.spendAndNext(1f)`；黄球瞬身由 `YellowOrbDash.use()` 返回 boolean
  表示是否接管回合，滑到位后结算。不要改回“点击同一帧立即 spendAndNext”（下一帧就 ready，看起来没占回合）。
  **不要重新设计这套系统**，只做用户要求的定点修改；改之前先读代码顶部中文注释。
- **读注释 + 写注释是硬性要求**：每次改动前先读相关文件顶部中文注释和 `docs/LUNA_MOD_DESIGN.md` 对应章节；
  改动后同步更新受影响文件的注释（规则/数值/入口/怎么改）以及 `docs/LUNA_MOD_DESIGN.md`（行为或数值变化时），
  再 commit，确保下一轮会话能直接看懂、不重复设计。
- 受击反馈特效**只在真实命中时触发**（`Hero.onAttackComplete()` 命中后 → `HeroSprite.onAttackHit()`），
  敌人闪避不触发；不要在攻击动画 `showWeapon()` 里按格子是否有敌人生成命中特效。
- 美术/贴图生成脚本在 `D:\temp\luna-art\make_*.py`（不在仓库内），改贴图先改脚本再重新生成到
  `android/src/main/assets/`；所有产物放 D 盘。
- 信号球贴图 `signal_orbs.png` 是 42×10：红/蓝/黄/剑意球 10×10 四帧 + 白点 2×2 在第 4~5 行（frame 用 `(40,4,2,2)`，
  勿写成 y=0，否则白点透明不显示）。剑意球为白色月牙剑气（用户指定），帧索引 3。
- **核心被动·剑意状态**（用户需求）：先三消一次**蓝色**信号球（三连组 consumed==3）→ `SignalOrbs.blueTripleReady`；
  之后**任意一次三消**（任意颜色 consumed==3）→ `SwordIntent.backstep()` 后撤 1 格（0.18s；落点不合法则不后退）
  + `SignalOrbs.enterSwordState()`：现有全部球转化为剑意球（`SWORD=3`）+ 额外 2 个剑意球（上限 20）；
  剑意状态持续 **6 回合**（`actors/buffs/SwordState.java` 计时 Buff，`DURATION=6f`，到期 `detach()` 调 `SignalOrbs.exitSwordState()`：剩余剑意球还原为随机普通球、blueTripleReady 清零，需重新“蓝球三消 + 任意三消”），期间普通攻击获得的球（`gainRandom`/`gain`）也固定为剑意球；
  状态随存档保存（`sword_state`、`blue_triple_ready`）。点击剑意球 → `SwordIntent.attack(consumed)`：
  先播放挥剑动作（`hero.sprite.attack(cell, () -> hero.sprite.idle())`，朝目标格/面向方向，不触发普通攻击），再挂 **6 回合**霸体 `SwordArmor`（`DURATION=6f`，重复释放刷新回 6 回合；免疫攻击 = `Hero.damage` 直接 return；`Hero.add` 拦截 Paralysis/Vertigo，`WandOfBlastWave.throwChar` 跳过英雄），
  **类似投掷物品可选择攻击对象，攻击范围 20 格（`SwordQiFx.RANGE_TILES`/`SwordIntent.ATTACK_RANGE`）、不能穿墙**：优先 `QuickSlotButton.lastTarget`，否则视野内最近满足条件的敌人（存活 ENEMY、heroFOV、距离 ≤ 20、`Ballistica.MAGIC_BOLT` 路径无墙/角色阻挡）：发射**单个较小的白色月牙剑气**沿 `Ballistica.MAGIC_BOLT` 投掷路径飞向目标/撞墙前停（`effects/SwordQiFx.launchAt()`，素材 `signal_slash_wave.png`，缩放 0.28→0.36，380px/s 移动动画；无目标时朝面向方向直飞 6 格，`launchForward()`，撞墙前停；禁止再加红球那种多光束/弧斩）；**剑气可穿透敌人但不能穿墙（2026-12-29）**：沿 `Ballistica.STOP_TERRAIN` 路径到墙前/20 格射程，经过的每个存活 ENEMY 都受击反馈（`HeroSprite.onAttackHit(mob)`）+ 结算伤害并继续飞（同一敌人 `hitMobs` 去重），无敌人则飞到终点消失（终点兜底），每个被消耗的剑意球造成一次 **200%**
  （`DMG_PCT=2.0f`，base>0 最低 1；无目标只播自机前方特效），消耗 1 回合。入口在 `SignalOrbBar.onClick`。
- 改完必须：重编 APK → 重启桌面实测 → `git commit` → 后台重试 push → 回复给完整路径。
  细节见 `docs/LUNA_MOD_DESIGN.md` 第 6 节。

- **阿尔法专精（2026-12-29 改为「大招 / 核心被动」二选一）**：`HeroSubClass.ULTIMATE`「终式·渊裂」（大招「渊裂之术」总伤害 750%→900%，`AlphaUltimateFx.specDamageMult`×1.2）与 `HeroSubClass.CORE_PASSIVE`「赤渊-刀光意」（合并原星火/月华：蓝球强化 5→8 回合、Adrenaline 8 回合、附伤 4/8/12%→6/12/18%、额外剑气 8/16/24%→12/24/36%、剑意状态 6→9 回合、剑意伤害 200%→260%、霸体 6→9 回合）；`HeroClass.WARRIOR`、`TomeOfMastery`、`WndClass.MasteryTab`、`Badges` 已映射，旧存档 `SIGNAL_BOOST`/`SWORD_INTENT` 在 `HeroSubClass.restoreInBundle` 迁移为 CORE_PASSIVE；调试修改器有「专精·大招 / 专精·核心被动」。

- **阿尔法初始武器「红樱」（`items/weapon/WornShortsword.java`，2026-12-28）**：中文名红樱；只有阿尔法装备红樱时三消生效
  （`WornShortsword.isHeld(hero)`：不获得新球、已有球在 SignalOrbBar 变灰不可点、SignalReadyFx 雾气特效停止、点击被拦）；
  不支持强化卷轴（`isUpgradable=false`）；界面多「升阶」「强化」两按钮：强化只能喂近战武器 `MeleeWeapon`（每喂 1 把 +1 伤害），
  升阶只能喂另一把红樱（最多 2 阶，每阶 +3 伤害；1 阶：消球每颗 +1 层剑意上限 10 层每层伤害 +2%；2 阶：进入剑意状态额外 +1 剑意球，
  共 +3 个）；商店仅阿尔法游玩时固定上架一把红樱，售价固定 615 金币（WndTradeItem.price 特判红樱不乘深度倍率）（ShopRoom.generateItems + WornShortsword.price()）。

- **阿尔法攻击动画/受击反馈（2026-12-28）**：`HeroSprite.showWeapon` WARRIOR 分支只有 `WornShortsword.isHeld(hero)` 时才显示
  `weapon_warrior.png` 挥剑动画，否则不画武器（空手挥击动画）；`HeroSprite.onAttackHit` WARRIOR 的受击反馈统一为
  `HeroSlashFx.impactRedCrescent`（`slash_hit_red_crescent.png` 40×14 红色细小月牙，凸面朝攻击方向（angle=screenDeg+90°），0.24s 渐隐，脚本 `make_hit_crescent.py`）。

- **信号球位置（2026-12-28）**：`SignalOrbBar.refresh` 以背包按钮为边界（`Toolbar.inventoryRightX()/inventoryLeftX()/inventoryOnLeft()`）对齐信号球并夹在屏幕 [2, width-2] 内；可用宽度不足 BANK_W=142 时整排等比缩小（`scale=avail/BANK_W`），避免手机窄屏溢出；`SignalOrbBar.update` 监听锚点变化自动 refresh。

- **调试修改器（2026-12-28）**：`windows/WndDebugCheats.java`，默认隐藏：暂停菜单 `WndGame` 的「开发者模式」→ `WndDevPassword` 密码 `1145141919810` → `DebugCheats.enabled=true` 后 GameScene 左上角才出现齿轮按钮；每次新开游戏 `Dungeon.init` 调 `DebugCheats.resetForNewGame()` 清空 enabled/锁血/一击必杀，需重新输入；
  支持楼层跳转（InterlevelScene.Mode.JUMP / jumpDepth）、金币调整、锁血挂（DebugCheats.godMode，Hero.damage 直接回满并 return）、
  一击必杀（DebugCheats.oneHitKill，Char.damage 对 ENEMY 改为 HP+1000）、回满血、等级+1、力量+1、获得红樱/近战武器（匕首）、
  信号球四色各+1/随机10颗/清空（SignalOrbs.debugAdd/debugClear）。改楼层/调试后可配合 `D:\mywork\luna-s-dungeon\dist` 导出 APK。

- **意识卡槽 / 意识（2026-12-28）**：原第三只眼 `BrokenSeal` 改名**意识卡槽**（安装护甲/转移/升级/逆元护盾保留；随机移动 AC_TP 已删除）；
  装有它的护甲多一个 `AC_MEMORY`「搭配意识」按钮 → `WndMemorySlots`（**2 排 × 3 列共 6 格**；号位上排 1 2 3、下排 4 5 6）；
  空位必须镶嵌号位一致的 `items/Memory`「意识」，已搭配可卸下；每颗意识使 `Hero.drRoll` **防御 +1**。
- **意识套装「巴顿」**（`Memory.SET_PATTON`，6 张 1..6 号位，售价 110）：2 件套 攻击 +3% / 伤害 +7%；4 件套 额外伤害 +10%、
  攻击施加刺伤（`Puncture` 8 回合，伤害抗性 -7%，同目标 10 回合冷却 `PunctureCooldown`）、攻击刺伤目标爆炸 200%（同目标 6 回合冷却 `PunctureBoomCooldown`）。
  掉落：偶数层全图随机 1 张（`Level.create`）、宝箱 20%（`Heap.open`）、小怪 8%、Boss 必掉 1 张（`Mob.rollToDropLoot`）；
  商店 NPC 对话菜单「购买意识」→ `WndBuyMemories`（巴顿/达尔文/凯瑟琳/腓特烈四套各六张不同号位，每张 110 金币，直接扣 `Dungeon.gold`；每套 3 行×2 列按钮紧凑布局）。
  卡片像素画 16×16 由用户 3 张巴顿立绘按号位（1/4、2/5、3/6）裁切缩放（脚本 `D:\temp\luna-art\gen_patton_cards_from_refs.py`），
  写入 `items.png` 496..501（`ItemSpriteSheet.PATTON_MEMORY_1..6`，`Memory.updateImage()` 按号位切换）。
  高清大图：`android/src/main/assets/patton_art_1..3.png`（1/4、2/5、3/6 分组，`Memory.artAsset()`）；
  在 `WndItem` / `WndInfoItem` 单击卡片上方信息区打开 `WndMemoryArt`（最大 144×104 等比缩放，点任意处关闭）。
- **意识套装「达尔文」**（`Memory.SET_DARWIN`，6 张 1..6 号位，售价 110，与巴顿/凯瑟琳/腓特烈同池掉落/商店购买/调试全套；旧存档 `"darwin"` 保持原样，不映射不改名）：
  - 2 件套：每消除 1 个信号球，额外伤害加成 +3%，持续 4 回合，最多叠加 5 层（+15%），重复触发刷新持续时间。
    `actors/buffs/DarwinBoost.java`（`DURATION=4f`、`BONUS_PER_STACK=0.03f`、`MAX_STACKS=5`；`Hero.damageRoll()` 乘算 `1+0.03*stacks`）；
    入口 `SignalOrbBar.onClick` 消球后 `DarwinSet.onOrbConsumed(hero, consumed, color)`，一次消 N 球叠 N 层。
  - 4 件套：消除红/蓝/黄信号球时记录该颜色标记（`actors/buffs/DarwinMarks.java`，3 位掩码 RED=1/BLUE=2/YELLOW=4，剑意球不计）；
    三色集齐后以角色为中心释放直径 10 格（半径 5 格）冲击波，对范围内**可见**敌人造成 200% `hero.damageRoll()` 伤害并清空标记，
    视觉 `effects/DarwinShockwaveFx.java`（`signal_slash_ring.png` 双环金白扩散 + 火花）；逻辑 `actors/hero/DarwinSet.java`。
  - 卡片像素画 16×16 来自用户 3 张达尔文立绘（从左往右 1/4、2/5、3/6），写入 `items.png` 502..507
    （`ItemSpriteSheet.DARWIN_MEMORY_1..6 = xy(7,32)`），脚本 `D:\temp\luna-art\gen_darwin_cards_from_refs.py`（从 `items_before_darwin.png` 重建）；
    高清大图 `android/src/main/assets/darwin_art_1..3.png`，`Memory.artAsset()` 按套装+号位分组返回（1/4→1、2/5→2、3/6→3）。
- **意识套装「凯瑟琳」**（`Memory.SET_CATHERINE`，用户 2026-12-28 新增第三套，6 张 1..6 号位，售价 110，与巴顿/达尔文/腓特烈同池掉落/商店购买/调试全套）：
  - 2 件套：3 消技能使目标防御降低 20%（受到的伤害 ×1.2），持续 8 回合，10 回合冷却。
    实现：`actors/buffs/CatherineDefenseDown.java`（`MULT=1.2f`，`Char.damage` 在巴顿刺伤 ×1.07 之后乘算）、
    `actors/buffs/CatherineDefenseCooldown.java`（英雄全局冷却）；入口 `actors/hero/CatherineSet.java`：红球 `RedOrbAttack.use`、
    黄球 `YellowOrbDash.damageVictims`、剑意 `SwordIntent.attack` 在三消（consumed==3）伤害结算前对命中目标调 `tryDefenseDown`；
    蓝球三消由 `SignalOrbBar.onClick` 调 `CatherineSet.onBlueTriple(hero)`，取 5 格内最近可见敌人为目标。
  - 4 件套：受到伤害时获得 10 点生命护盾（`actors/buffs/CatherineShield.java`，继承 `ShieldBuff`）并使自身伤害 +15% 持续 5 回合
    （`actors/buffs/CatherinePower.java`，`Hero.damageRoll()` 在达尔文之后乘算），8 回合冷却（`actors/buffs/CatherineRageCooldown.java`）；
    入口 `Hero.damage` 在 `super.damage` 后（`dmg>0`、仍存活、排除 `Hunger` 与 `Viscosity.DeferedDamage`）调 `CatherineSet.onHeroDamaged(this)`。
  - 卡片像素画 16×16 来自用户 2026-12-28 第二轮消息的 3 张黑发红玫瑰哥特少女参考图（落盘 `D:\temp\luna-art\catherine_ref\catherine_ref_1..3.png`，
    从左往右 1/4、2/5、3/6），写入 `items.png` 512..517（`ItemSpriteSheet.CATHERINE_MEMORY_1..6 = xy(1,33)`）；
    `items.png` 扩高到 256×528（新增 row 33），脚本 `D:\temp\luna-art\gen_catherine_cards_from_refs.py` 从
    `D:\temp\luna-art\items_before_catherine_third.png` 恢复后只写 512..517，不改巴顿 496..501 / 达尔文 502..507 像素；
    高清大图 `android/src/main/assets/catherine_art_1..3.png`，`Memory.artAsset()` 返回 `catherine_art_*`。
- **意识套装「腓特烈」**（`Memory.SET_FREDERICK`，用户 2026-12-28 第三轮新增第四套，6 张 1..6 号位，售价 110，
  与巴顿/达尔文/凯瑟琳同池掉落/商店购买/调试全套）：
  - 2 件套：每次闪避获得 5% 额外伤害加成，持续 5 回合，最多叠加 3 层，重复触发刷新持续时间；另有 15% 概率获得二倍速 5 回合。
    实现：`actors/buffs/FrederickBoost.java`（`BONUS_PER_STACK=0.05f`、`MAX_STACKS=3`、`DURATION=5f`；`Hero.damageRoll()` 乘算）；
    二倍速沿用 `Adrenaline`（`Char.speed()` ×2，5 回合）。
  - 4 件套：闪避时使全场存活敌人速度减半（复用 `Slow`，`Char.spend` timeScale ×0.5，持续 4 回合），并使自身对来自敌人的伤害减免 15%
    （`actors/buffs/FrederickGuard.java`，`DAMAGE_REDUCTION=0.15f`，`Hero.damage` 对 `src instanceof Char && alignment == ENEMY` 乘算），
    持续 4 回合，8 回合全局冷却（`actors/buffs/FrederickGuardCooldown.java`）。
    入口 `actors/hero/FrederickSet.java` 的 `onHeroDodged(hero)`：`Char.hit` 判定未命中且 defender 为英雄、攻击者为 ENEMY 时调用。
  - 卡片像素画 16×16 来自用户 2026-12-28 第三轮消息的 3 张银发粉黑裙少女参考图（落盘 `D:\temp\luna-art\frederick_ref\frederick_ref_1..3.png`，
    从左往右 1/4、2/5、3/6），写入 `items.png` 528..533（`ItemSpriteSheet.FREDERICK_MEMORY_1..6 = xy(1,34)`）；
    `items.png` 扩高到 256×544（新增 row 34），脚本 `D:\temp\luna-art\gen_frederick_cards_from_refs.py` 从
    `D:\temp\luna-art\items_before_frederick_fourth.png` 恢复后只写 528..533；高清大图 `android/src/main/assets/frederick_art_1..3.png`，
    `Memory.artAsset()` 返回 `frederick_art_*`。

- **阿尔法大招「次元斩」动作/特效（2026-12-28，2026-12-29 修订，方案 A/B 预览）**：`effects/AlphaUltimateFx.java`（`playA()` / `playB()` / `isPlaying()`，仅 `HeroClass.WARRIOR`），调试修改器有「大招A·场内」「大招B·特写」按钮；当前只播动作/特效/音效，**不结算伤害/能量**（能量系统后续接入）。
  - 音效统一：`D:\temp\luna-art\make_alpha_ult_sfx.py` 从参考视频连续截 6 段 `snd_alpha_ult_{charge,dash_cutin,cg,combo,sweep,finish}.mp3`（0-6.60s 完整台词/打击音、不截断），均已注册 `Sample.load`；A/B 音频完全相同，A 不再截短（修复台词不全）。
  - A（6.70s 纯场内）：0.00-0.80 蓄势 → 0.80 一闪 → 1.00 黑洞球（0.80-2.05 保留完整台词段、不提前连斩）→ 2.05-4.30 七连次元斩（连斩 ×N）→ 4.30 横扫 → 5.40 三层粉白终斩光环 → 6.7 结束。
  - B（真实 6.70s）：**开局优先只亮 CG 2.05s**（全屏纯黑底幕 alpha 1.0 + 特写 CG 固定屏幕中心锚点（每帧 x/y 居中，不用 origin）+ cover 铺满：横屏用 `alpha_ult_cutin.png`（1280×720），竖屏/小窗（宽高比<0.95）改用 `alpha_ult_cutin_portrait.png`（720×1280 脸部+上半身特写，`D:\temp\luna-art\make_alpha_ult_cutin_portrait.py` 生成，铺满无黑边）；时间轴暂停、不生成任何其他特效、CG 上无斩线/闪屏；音效 `snd_alpha_ult_cg.mp3` 0-2.05 完整台词段）→ CG 消失后才播其他特效：2.09 一闪 / 2.20 连斩文字+黑洞球 / 2.30-4.10 七连 / 4.30 横扫 / 5.40 终斩 / 6.7 结束。
  - **图层**：`GameScene.ultimateLayer`（在 fog 未知区域之上、HUD 之下的世界特效层）与 `GameScene.ultimateUiLayer`（全部 HUD 之上、uiCamera 的全屏演出层）；大招特效不要加到会被 fog 遮挡的 weaponLayer，也不要直接 `Game.scene().addToFront`。
  - 素材脚本 `D:\temp\luna-art\make_alpha_ultimate_fx.py`（贴图 + 预览）；方案 B CG 取自参考视频 1.8s 帧裁掉 HUD。
  - 大招图标（用户提供）：`android/src/main/assets/alpha_ult_icon.png`（70×66 白色线稿居中到 72×72 透明底，`Assets.ALPHA_ULT_ICON`），留给后续能量槽/大招按钮 UI 使用。设计文档 `docs/superpowers/specs/2026-12-28-alpha-ultimate-fx-design.md`。

- **阿尔法大招能量（2026-12-29）**：`Hero.energy`（0..`MAX_ENERGY`=60，`ULT_ENERGY`=45 激活/释放；存档 `energy`，旧存档默认 0）。积攒：阿尔法近战普攻命中 +1（`Hero.onAttackComplete` 的 `hit && enemy!=null`）、每消除 1 个信号球 +1（`SignalOrbBar.OrbButton.onClick` 按 `consumed`）。顶部 `StatusPane` 在生命条/蓝条下面（y=9,x=30）加 2px 能量条（`energy_bar_bg.png` 底槽含 x=37 的 45/60 金刻度 + `energy_bar.png` 按 energy/60 缩放，≥45 呼吸闪烁；脚本 `D:\temp\luna-art\make_energy_bar.py`）；角色属性 `WndHero` 新增「能量 energy/60」（`windows.wndhero$statstab.energy`；`windows.properties` 是 GBK，`windows_zh.properties` 是 UTF-8）。大招按钮 `ui/AlphaUltimateButton.java` 仅阿尔法 energy≥45 时显示（右下角信号球条上方；`alpha_ult_orb.png`+脉冲`alpha_ult_ring.png`+用户图标 `alpha_ult_icon.png`），`GameScene.update` 统一维护 visible/active（ready 且非演出中）。点击：扣 45 能量 → `hero.busy()` 锁输入 → `AlphaUltimateFx.playB(onFinished)` 播放方案 B（开场优先只亮 CG 2.05s，CG 消失后才放其他特效）→ 结束回调 `hero.spendAndNext(1f)` 结算 1 回合。调试修改器新增「能量 +15」「能量 = 60」。

- **阿尔法大招「渊裂之术」名称与伤害（2026-12-29）**：`AlphaUltimateFx.ULT_NAME="渊裂之术"`、`TOTAL_DAMAGE_PCT=7.50f`。目标 `pickNearestTarget(hero,6)`：任意方向最近可见存活 ENEMY（特效落点）；**群攻 + 必中**：release 瞬间锁定**以自机为半径 6 格**（`Dungeon.level.distance`）内 360° 全部可见存活敌人为 victims（无方向限制），伤害直接 `mob.damage` 不走 `Char.hit` 命中/闪避判定，每段必中。伤害 750% 分段：七连每段 50%（7 次=350%）+ 横扫 200% + 终斩 200%；`dealUltDamage(pct)` 用 `Math.round(base* pct + carry)` 对仍存活 victims 调 `m.damage(dmg, hero)`，`base=hero.damageRoll()` 释放瞬间抓取、0 则 0 伤害。名称在释放时屏幕上方居中显示约 1.3s（B 在 CG 消失后）；`WndHero` 属性页加「能量」和「大招」两行（HEIGHT 120→170；`windows.wndhero$statstab.ult` 中/GBK 文案已加）。

- **小屏 UI/作弊菜单（2026-12-29）**：手机竖屏逻辑宽约 135，窗口不要写死 > 屏宽；`WndBuyMemories` / `WndDebugCheats` 宽度改 `min(原宽, PixelScene.uiCamera.width - 6)`，文本块 `maxWidth(contentWidth - 4)`。两窗口内容都放入 `ScrollPane`（高度 `min(contentH, uiH-30/34)`，底部关闭按钮固定）。注意 `ScrollPane` 的 `PointerController`（后注册、stackMode 优先）会拦截按钮点击，必须覆盖 `ScrollPane.onClick(x,y)`（content 相机坐标）用按钮 `inside(x,y)` 转发调用动作（`WndDebugCheats` 用 `CheatButton.perform`，`WndBuyMemories` 直接 `buy(s,slot)`）。

- **意识机制检查（2026-12-29）**：四套触发链已在代码中确认接入。修复巴顿 +7%/+10% 伤害加成只走 `Hero.attackProc` 导致信号球技能/大招/达尔文冲击波吃不到的问题：统一在 `Hero.damageRoll()` 乘算（+3% 攻击 → +7% 伤害 / 4 件套再 +10%）；`attackProc` 只保留 4 件套刺伤/爆炸；爆炸伤害改 `damageRoll()*2`。验证要点：必须把意识镶嵌在「已装备的护甲」的意识卡槽里，`Memory.count()` 只统计 `belongings.armor.checkSeal().memories`；`WndMemorySlots` 顶部会显示各套件数与生效状态。

- **第五套意识「库莉珂」（2026-12-29，用户新需求）**：`Memory.SET_KURIKO="kuriko"`，参考图 `D:\temp\luna-art\kuriko_ref\kuriko_ref_1..3.png`（1/4、2/5、3/6）；卡片 `items.png` 544..549（`KURIKO_MEMORY_1..6 = xy(1,35)`，图集 256×560），高清 `kuriko_art_1..3.png`，脚本 `D:\temp\luna-art\gen_kuriko_cards_from_refs.py`（从 `items_before_kuriko_fifth.png` 256×544 恢复并断言前 544 行不变）；商店/调试全套/随机五套各 1/5；属性文案 `name_kuriko/desc_kuriko` 独立行。2 件套：消球额外 +20% 能量（`Hero.addOrbEnergy(consumed)`：每球 1.2；`Hero.energy` 为 float，旧整数存档用 `Bundle.getFloat` 兼容），大招所需能量 -20%（`Hero.ultEnergyCost()`：45→36，`ultReady/spendUltEnergy`、大招按钮显示、能量条动态金色门槛线均用动态门槛；显示用 `Hero.energyText()`）。4 件套：释放大招时 `AlphaUltimateButton → KurikoSet.onUltReleased` 触发 `KurikoPower`（伤害+15%，10 回合，`Hero.damageRoll`）、`KurikoStance`（霸体=免疫麻痹/眩晕/击退但**不免疫伤害**，5 回合，`Hero.add` + `WandOfBlastWave` 检查）与 `KurikoGuard`（受到伤害 -20%，5 回合，`Hero.damage`），重复触发 `Buff.prolong` 刷新。

- **发布清理与开发者入口（2026-12-29）**：`DeviceCompat.isDebug()` 固定 false（原来 Android debug 包 `-INDEV` 触发 `HeroClass.initCommon` 给所有角色塞测试装备、`isLocked()` 全角色解锁、`Badges.DEV_MODE=true` 启动 `unlockAll()`）；`Badges.DEV_MODE=false`，android `build.gradle` debug 去掉 `versionNameSuffix '-INDEV'`。`SatoriPixelDungeon.create()` 首次运行按 `SPDSettings` 键 `clean_reset_20261229` 一次性删除 `game0..4`、`badges.dat`、`journal.dat`、`rankings.dat`、`bones.dat` 并清 `GamesInProgress` 缓存。密码：关于页左下「开发者入口」→ `WndDevPassword.MENU_PASSWORD="114514"` → `Badges.unlockCharacters()` 解锁全角色；游戏内暂停菜单「开发者模式」→ `WndDevPassword.GAME_PASSWORD="1919810"` → `DebugCheats.enabled=true`。`WndDevPassword` 有 `(title,password,onSuccess)` 通用构造。设置→用户界面「大招 CG」`SPDSettings.alphaUltCg()`（默认开）：开=大招用方案 B（`playB`，开场 CG），关=用方案 A（`playA`，纯场内 6.7s）；`WndSettings.HEIGHT 138→162`。

- **小屏 UI 适配工具（2026-12-29）**：`ui/WindowFit`（`uiWidth/uiHeight/maxWidth/maxHeight/width()/height()` 按 `PixelScene.uiCamera` 逻辑尺寸夹取，竖屏最小逻辑宽 135、横屏最小逻辑高 160）。文本溢出自动滚动：`WndMessage`/`WndTitledMessage`/`WndInfoItem`/`WndItem`（正文 ScrollPane、按钮固定）/`WndChooseWay`/`WndOptions`/`WndStory`/`WndClass` Tab；选人主界面：`WndStartGame`（宽 150→夹取、头像/立绘缩放）、`StartScene`（存档槽自适应）、`WndGameInProgress`（高度按属性行）、`WndHero`（高度夹取+小屏压缩行距）、`WndChallenges`（行高自适应）、`WndDevPassword`/`WndMemoryArt` 宽度夹取。新增窗口请复用 `WindowFit`。
