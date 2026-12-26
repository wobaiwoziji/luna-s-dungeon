# Blue Signal Orb Boost Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Consuming blue signal orbs enters a 5-turn enhanced state; tier 1/2/3 = orbs consumed this click, tier 3 also grants 2x speed; enhanced melee hits deal two extra hits of tier damage.

**Architecture:** New `SignalBoost` FlavourBuff stores tier and applies extra damage after landed melee hits. `SignalOrbs.consumeAt` returns the number of orbs removed and lets a click on ungrouped blue orbs remove all ungrouped blue orbs (1 or 2). `SignalOrbBar` activates the buff when blue orbs are consumed. `Hero.onAttackComplete` calls `SignalBoost.onMeleeHit`.

**Tech Stack:** Java 8, libGDX/Satori Pixel Dungeon (Gradle 5.6.4, Android + desktop modules)

**Spec:** `docs/superpowers/specs/2026-12-27-blue-orb-boost-design.md`

## Global Constraints

- Enhanced state lasts 5 turns; Adrenaline 2x speed also 5 turns.
- Extra damage: two hits of 1/2/3 (tier = blue orbs consumed this click), melee only, landed hits only.
- Red/yellow orb behavior unchanged.
- Re-consuming blue refreshes the 5-turn duration and replaces tier with the new count.
- Build APK, restart desktop, commit, push (retry loop) after changes.

## Review Focus

- Clicking a blue orb outside a triple when 2 ungrouped blue orbs exist removes both (tier 2), not one.
- Blue triples still remove exactly the 3 orbs in the clicked group.
- Extra hits stop when the target dies mid-loop; thrown attacks never trigger them.
- Buff tier survives save/load (bundle store/restore).
- Repeated blue clicks refresh duration to 5 turns without stacking.

---

### Task 1: SignalBoost buff + messages

**Files:**
- Create: `core/src/main/java/studio/baka/satoripixeldungeon/actors/buffs/SignalBoost.java`
- Modify: `core/src/main/resources/studio/baka/satoripixeldungeon/messages/actors/actors.properties`
- Modify: `core/src/main/resources/studio/baka/satoripixeldungeon/messages/actors/actors_zh.properties`

**Interfaces:**
- Produces: `SignalBoost.DURATION = 5f`; `static void activate(Hero hero, int consumed)`; `static void onMeleeHit(Hero hero, Char enemy)`; `int tier()`; `void set(int tier)`.

- [ ] Create `SignalBoost extends FlavourBuff` with `type = buffType.POSITIVE`, `announced = true`, field `int tier = 1`, bundle key `"tier"`, icon `BuffIndicator.FURY`, blue tint, `Messages.get(this, "name")` / `Messages.get(this, "desc", tier, dispTurns())`.
- [ ] `activate`: `Buff.prolong(hero, SignalBoost.class, DURATION)`, `boost.set(consumed)`, and when `consumed >= 3` `Buff.prolong(hero, Adrenaline.class, DURATION)`.
- [ ] `onMeleeHit`: if hero has buff, loop twice while `enemy.isAlive()` calling `enemy.damage(boost.tier, hero)`.
- [ ] Add `actors.buffs.signalboost.name` / `.desc` keys to both properties files (English in `actors.properties`, Chinese in `actors_zh.properties`).

### Task 2: Blue orb consumption rule + click effect

**Files:**
- Modify: `core/src/main/java/studio/baka/satoripixeldungeon/actors/hero/SignalOrbs.java`
- Modify: `core/src/main/java/studio/baka/satoripixeldungeon/ui/SignalOrbBar.java`

**Interfaces:**
- Consumes: `SignalBoost.activate(Hero, int)`
- Produces: `SignalOrbs.consumeAt(int index)` now returns `int` removed count (0 on invalid index).

- [ ] In `consumeAt` capture color before removal. Grouped click removes group (returns 3). Ungrouped blue click removes all ungrouped (`group[k] == -1`) blue orbs (returns 1 or 2). Other clicks remove single orb (returns 1).
- [ ] In `SignalOrbBar.OrbButton.onClick` capture `color = SignalOrbs.colorAt(orbIndex)`, call `int consumed = SignalOrbs.consumeAt(orbIndex)`, if `color == SignalOrbs.BLUE` call `SignalBoost.activate(Dungeon.hero, consumed)`, then `refresh()`.

### Task 3: Melee-only extra damage hook

**Files:**
- Modify: `core/src/main/java/studio/baka/satoripixeldungeon/actors/hero/Hero.java`

**Interfaces:**
- Consumes: `SignalBoost.onMeleeHit(Hero, Char)`

- [ ] In `onAttackComplete`, inside `if (hit && enemy != null)` after existing hit feedback, call `SignalBoost.onMeleeHit(this, enemy);`.
- [ ] Do not add any hook to `shoot`.

### Task 4: Verify, build, commit, push

- [ ] Compile desktop + build APK with: `JAVA_HOME=D:\Tools\jdk8`, `GRADLE_USER_HOME=D:\caches\gradle`, `ANDROID_HOME=D:\Android\sdk`, `ANDROID_SDK_ROOT=D:\Android\sdk`, `gradle.bat :android:assembleDebug --console=plain --no-daemon`.
- [ ] Restart desktop runDebug in background, check log for exceptions.
- [ ] Commit changes and push with retry loop (`GIT_TERMINAL_PROMPT=0`, 12 attempts, 5s interval).
