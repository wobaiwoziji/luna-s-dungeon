package com.watabou.utils;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.watabou.noosa.Game;

//TODO migrate to platformSupport class
public class DeviceCompat {
	
	public static boolean supportsFullScreen(){
        if (Gdx.app.getType() == Application.ApplicationType.Android) {//Android 4.4 KitKat and later, this is for immersive mode
            return Gdx.app.getVersion() >= 19;
        }//TODO implement functionality for other platforms here
        return false;
    }
	
	public static boolean legacyDevice(){
        if (Gdx.app.getType() == Application.ApplicationType.Android) {//Devices prior to Android 4.1 Jelly Bean
            return Gdx.app.getVersion() < 16;
        }//TODO implement functionality for other platforms here
        return false;
    }
	
	public static boolean isDebug(){
		// 2026-12-29：发布用 APK 不再启用开发调试行为（否则所有角色会解锁、每个角色初始背包被塞测试装备）
		return false;
	}
	
	public static void openURI( String URI ){
		Gdx.net.openURI( URI );
	}
	
	public static void log( String tag, String message ){
		Gdx.app.log( tag, message );
	}

}
