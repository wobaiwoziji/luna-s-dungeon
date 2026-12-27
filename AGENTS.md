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
  蓝球 1/2/3 个触发 SignalBoost（保留）；点击反馈：单球=球周围粒子+小白环+轻音效，成组=每颗被消球粒子+
  组中心放射粒子+大白环+较响音效（`SignalOrbBar.playClickFeedback`，光环 `orb_ring.png`）；
  三色点击音效均来自用户录屏并由 `SignalOrbBar.orbSfx(color)` 映射：红 `SND_RED_ORB=snd_red_orb.mp3`
  （0.56~1.90s，`make_red_orb_sfx.py`）、蓝 `SND_BLUE_ORB=snd_blue_orb.mp3`（0.68~1.90s，`make_blue_orb_sfx.py`）、
  黄 `SND_YELLOW_ORB=snd_yellow_orb.mp3`（0.82~1.78s，`make_yellow_orb_sfx.py`）；
  新音效必须在 `SatoriPixelDungeon` 的 Sample.load 列表注册。
  点击红球有额外世界特效 `effects.SignalRedSlashFx.show()`：在目标敌人处（无可见敌人则自机前方 20px）
  多段斩击 —— 白色斩击光束 `signal_red_beam.png`（淡紫蓝辉光）+ 白/紫星爆 `signal_red_burst.png` +
  猩红弧斩 `signal_red_arc.png` + 白/淡粉/猩红/暗红火花；加在 `weaponLayer`，约 1 秒后消失；
  目标选择 `SignalRedSlashFx.pickTarget(hero)`：只选 **heroFOV 内可见**的存活 ENEMY（优先 lastTarget，否则最近）；
  黄球瞬身也复用同一 pickTarget。**不要**再允许打不可见的门后敌人（那样伤害数字显示在隐藏精灵上，玩家会以为
  没伤害）。`levels/features/Door.enter` 已改为开门后总是 `Dungeon.observe()`（刷新 FOV + `afterObserve` 更新
  mob 可见性），修复“英雄在门后、敌人开门后敌人不显示”（信号球点击不占回合，`Hero.act` 不跑时 FOV 不自动刷新）。
  特效为纯视觉；伤害机制由 `actors/hero/RedOrbAttack.use(consumed)` 结算：按消球数 25%/50%/75% 攻击伤害
  （= `hero.damageRoll()` 的 消耗数*25%；base>0 时最低 1 点，避免 25% 舍成 0；base==0 也调 damage(0) 显示“0”）；
  三消（**一次点击消耗 3 个同色红球**，点击三连组）**先**沿自机→敌人
  方向击退目标 **1 格**（`KnockSlide` Visual 0.15s 滑动 + 落位更新 pos/occupyCell，落点越界/墙/不可通行/被占
  则不飞；不走 WandOfBlastWave/Pushing），**再**结算 75% + 额外 75%（两次独立伤害）；素材脚本 `make_red_slash_fx.py`。
  点击蓝球还有额外世界特效 `effects.SignalCrackFx.show()`：自机周围地面裂痕（`signal_crack.png` 加在
  `shadowLayer`）+ 白色粒子（`weaponLayer`），约 1 秒后消失（散球/二连/三连都触发，与 SignalBoost 独立）。
  点击黄球有额外世界特效 `effects.SignalSlashFx.show()`：自机周围白色剑气（`signal_slash_ring.png` 扩散环、
  `signal_slash_wave.png` 月牙斩、`signal_slash_star.png` 前方白色星爆、`signal_slash_streak.png` 残留细弧、
  纯白色/冰白火花（特效只用白色，不要用黄色）；全部在 `weaponLayer`，约 1.1 秒后消失；素材脚本 `make_yellow_slash_fx.py`）。
  点击黄球还会调用 `effects.YellowOrbDash.use(consumed)`：向前突击穿过沿途敌人到目标身后（身后是墙/不可站立
  则与敌人交换位置），自机滑动 + 挥剑动画（`hero.sprite.attack(cell, callback)`）；滑到位/交换完成后对沿途
  所有可见 ENEMY 敌人各造成一次 **83.33%/166.67%/250%** 伤害（按消耗数 1/2/3；原 250/500/750 的三分之一：
  `PCT_PER_ORB=2.5f/3f`，`round(hero.damageRoll()*consumed*(2.5/3))`，base>0 最低 1），消耗 1 回合；目标优先 `QuickSlotButton.lastTarget`，
  否则视野内最近敌人；没有可见敌人则只播特效不移动不伤害。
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
- 信号球贴图 `signal_orbs.png` 是 32×10：红/蓝/黄 10×10 三帧 + 白点 2×2 在第 4~5 行（frame 用 `(30,4,2,2)`，
  勿写成 y=0，否则白点透明不显示）。
- 改完必须：重编 APK → 重启桌面实测 → `git commit` → 后台重试 push → 回复给完整路径。
  细节见 `docs/LUNA_MOD_DESIGN.md` 第 6 节。
