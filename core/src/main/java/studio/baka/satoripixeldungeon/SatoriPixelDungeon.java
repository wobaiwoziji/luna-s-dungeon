package studio.baka.satoripixeldungeon;

import studio.baka.satoripixeldungeon.scenes.PixelScene;
import studio.baka.satoripixeldungeon.scenes.WelcomeScene;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.FileUtils;
import com.watabou.utils.PlatformSupport;
import studio.baka.satoripixeldungeon.journal.Journal;

public class SatoriPixelDungeon extends Game {
	
	//variable constants for specific older versions of shattered, used for data conversion
	//versions older than v0.6.5c are no longer supported, and data from them is ignored
	public static final int v0_6_5c = 264;
	
	public static final int v0_7_0c = 311;
	public static final int v0_7_1d = 323;
	public static final int v0_7_2d = 340;
	public static final int v0_7_3b = 349;
	public static final int v0_7_4c = 362;
	public static final int v0_7_5  = 371;
	
	public SatoriPixelDungeon( PlatformSupport platform ) {
		super( sceneClass == null ? WelcomeScene.class : sceneClass, platform );
		
		//v0.7.0
		com.watabou.utils.Bundle.addAlias(
				studio.baka.satoripixeldungeon.items.bombs.Bomb.class,
				"studio.baka.satoripixeldungeon.items.Bomb" );
		com.watabou.utils.Bundle.addAlias(
				studio.baka.satoripixeldungeon.items.scrolls.ScrollOfRetribution.class,
				"studio.baka.satoripixeldungeon.items.scrolls.ScrollOfPsionicBlast" );
		com.watabou.utils.Bundle.addAlias(
				studio.baka.satoripixeldungeon.items.potions.elixirs.ElixirOfMight.class,
				"studio.baka.satoripixeldungeon.items.potions.PotionOfMight" );
		com.watabou.utils.Bundle.addAlias(
				studio.baka.satoripixeldungeon.items.spells.MagicalInfusion.class,
				"studio.baka.satoripixeldungeon.items.scrolls.ScrollOfMagicalInfusion" );
		
		//v0.7.1
		com.watabou.utils.Bundle.addAlias(
				studio.baka.satoripixeldungeon.items.weapon.SpiritBow.class,
				"studio.baka.satoripixeldungeon.items.weapon.missiles.Boomerang" );
		
		com.watabou.utils.Bundle.addAlias(
				studio.baka.satoripixeldungeon.items.weapon.melee.Gloves.class,
				"studio.baka.satoripixeldungeon.items.weapon.melee.Knuckles" );
		
		//v0.7.2
		com.watabou.utils.Bundle.addAlias(
				studio.baka.satoripixeldungeon.items.stones.StoneOfDisarming.class,
				"studio.baka.satoripixeldungeon.items.stones.StoneOfDetectCurse" );
		
		com.watabou.utils.Bundle.addAlias(
				studio.baka.satoripixeldungeon.items.weapon.enchantments.Elastic.class,
				"studio.baka.satoripixeldungeon.items.weapon.curses.Elastic" );
		com.watabou.utils.Bundle.addAlias(
				studio.baka.satoripixeldungeon.items.weapon.enchantments.Elastic.class,
				"studio.baka.satoripixeldungeon.items.weapon.enchantments.Dazzling" );
		com.watabou.utils.Bundle.addAlias(
				studio.baka.satoripixeldungeon.items.weapon.enchantments.Elastic.class,
				"studio.baka.satoripixeldungeon.items.weapon.enchantments.Eldritch" );
		com.watabou.utils.Bundle.addAlias(
				studio.baka.satoripixeldungeon.items.weapon.enchantments.Grim.class,
				"studio.baka.satoripixeldungeon.items.weapon.enchantments.Stunning" );
		com.watabou.utils.Bundle.addAlias(
				studio.baka.satoripixeldungeon.items.weapon.enchantments.Chilling.class,
				"studio.baka.satoripixeldungeon.items.weapon.enchantments.Venomous" );
		com.watabou.utils.Bundle.addAlias(
				studio.baka.satoripixeldungeon.items.weapon.enchantments.Kinetic.class,
				"studio.baka.satoripixeldungeon.items.weapon.enchantments.Vorpal" );
		
		//v0.7.3
		com.watabou.utils.Bundle.addAlias(
				studio.baka.satoripixeldungeon.items.weapon.enchantments.Kinetic.class,
				"studio.baka.satoripixeldungeon.items.weapon.enchantments.Precise" );
		com.watabou.utils.Bundle.addAlias(
				studio.baka.satoripixeldungeon.items.weapon.enchantments.Kinetic.class,
				"studio.baka.satoripixeldungeon.items.weapon.enchantments.Swift" );
		
		//v0.7.5
		com.watabou.utils.Bundle.addAlias(
				studio.baka.satoripixeldungeon.levels.rooms.sewerboss.SewerBossEntranceRoom.class,
				"studio.baka.satoripixeldungeon.levels.rooms.standard.SewerBossEntranceRoom" );
		com.watabou.utils.Bundle.addAlias(
				studio.baka.satoripixeldungeon.levels.OldPrisonBossLevel.class,
				"studio.baka.satoripixeldungeon.levels.PrisonBossLevel" );
		com.watabou.utils.Bundle.addAlias(
				studio.baka.satoripixeldungeon.actors.mobs.OldTengu.class,
				"studio.baka.satoripixeldungeon.actors.mobs.Tengu" );
	}
	
	/** 一次性数据清理标记（旧版本 debug 包留下的存档/解锁/图鉴清空后写入，之后不再重复清）。 */
	private static final String CLEAN_RESET_KEY = "clean_reset_20261229";

	private static void resetOldDataOnce() {
		if (SPDSettings.contains(CLEAN_RESET_KEY)) return;
		for (int i = 0; i <= GamesInProgress.MAX_SLOTS; i++) {
			FileUtils.deleteDir(GamesInProgress.gameFolder(i));
			GamesInProgress.setUnknown(i);
		}
		FileUtils.deleteFile(Badges.BADGES_FILE);
		FileUtils.deleteFile(Journal.JOURNAL_FILE);
		FileUtils.deleteFile(Rankings.RANKINGS_FILE);
		FileUtils.deleteFile("bones.dat");
		SPDSettings.put(CLEAN_RESET_KEY, true);
	}

	@Override
	public void create() {
		super.create();

		updateSystemUI();

		// 2026-12-29：首次运行本版本时做一次性初始化——清掉旧存档/旧解锁/旧图鉴/排行榜，
		// 避免之前 debug 包留下的测试装备、通关物品、全角色解锁继续存在。
		resetOldDataOnce();
		
		Music.INSTANCE.enable( SPDSettings.music() );
		Music.INSTANCE.volume( SPDSettings.musicVol()/10f );
		Sample.INSTANCE.enable( SPDSettings.soundFx() );
		Sample.INSTANCE.volume( SPDSettings.SFXVol()/10f );

		Sample.INSTANCE.load(
				Assets.SND_CLICK,
				Assets.SND_BADGE,
				Assets.SND_GOLD,

				Assets.SND_STEP,
				Assets.SND_WATER,
				Assets.SND_OPEN,
				Assets.SND_UNLOCK,
				Assets.SND_ITEM,
				Assets.SND_DEWDROP,
				Assets.SND_HIT,
				Assets.SND_MISS,
				Assets.SND_PHONE,
				Assets.SND_BLUE_ORB,
				Assets.SND_YELLOW_ORB,
				Assets.SND_RED_ORB,
				Assets.SND_ALPHA_ULT_CHARGE,
				Assets.SND_ALPHA_ULT_DASH_CUTIN,
				Assets.SND_ALPHA_ULT_CG,
				Assets.SND_ALPHA_ULT_COMBO,
				Assets.SND_ALPHA_ULT_SWEEP,
				Assets.SND_ALPHA_ULT_FINISH,

				Assets.SND_DESCEND,
				Assets.SND_EAT,
				Assets.SND_READ,
				Assets.SND_LULLABY,
				Assets.SND_DRINK,
				Assets.SND_SHATTER,
				Assets.SND_ZAP,
				Assets.SND_LIGHTNING,
				Assets.SND_LEVELUP,
				Assets.SND_DEATH,
				Assets.SND_CHALLENGE,
				Assets.SND_CURSED,
				Assets.SND_EVOKE,
				Assets.SND_TRAP,
				Assets.SND_TOMB,
				Assets.SND_ALERT,
				Assets.SND_MELD,
				Assets.SND_BOSS,
				Assets.SND_BLAST,
				Assets.SND_PLANT,
				Assets.SND_RAY,
				Assets.SND_BEACON,
				Assets.SND_TELEPORT,
				Assets.SND_CHARMS,
				Assets.SND_MASTERY,
				Assets.SND_PUFF,
				Assets.SND_ROCKS,
				Assets.SND_BURNING,
				Assets.SND_FALLING,
				Assets.SND_GHOST,
				Assets.SND_SECRET,
				Assets.SND_BONES,
				Assets.SND_BEE,
				Assets.SND_DEGRADE,
				Assets.SND_MIMIC );

		
	}

	public static void switchNoFade(Class<? extends PixelScene> c){
		switchNoFade(c, null);
	}

	public static void switchNoFade(Class<? extends PixelScene> c, SceneChangeCallback callback) {
		PixelScene.noFade = true;
		switchScene( c, callback );
	}
	
	public static void seamlessResetScene(SceneChangeCallback callback) {
		if (scene() instanceof PixelScene){
			((PixelScene) scene()).saveWindows();
			//noinspection unchecked
			switchNoFade((Class<? extends PixelScene>) sceneClass, callback );
		} else {
			resetScene();
		}
	}
	
	public static void seamlessResetScene(){
		seamlessResetScene(null);
	}
	
	@Override
	protected void switchScene() {
		super.switchScene();
		if (scene instanceof PixelScene){
			((PixelScene) scene).restoreWindows();
		}
	}
	
	@Override
	public void resize( int width, int height ) {
		
		if (scene instanceof PixelScene &&
				(height != Game.height || width != Game.width)) {
			((PixelScene) scene).saveWindows();
		}

		super.resize( width, height );

		updateDisplaySize();

	}

	public void updateDisplaySize(){
		platform.updateDisplaySize();
	}

	public static void updateSystemUI() {
		platform.updateSystemUI();
	}
}