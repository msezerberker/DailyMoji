package com.dailemoji
import android.content.Context
data class RainConfig(val effect:String="rain",val seconds:Int=3,val density:Int=16,val size:Int=40,val speed:Int=100,val direction:String="random",val vibration:Boolean=false) {
    companion object {
        val effects=listOf("rain","burst","confetti","spiral","bubble","gravity")
        val directions=listOf("random","down","up","left","right")
        fun read(c:Context):RainConfig {
            val p=Preferences.prefs(c)
            return RainConfig(p.getString("rainEffect","rain")?.takeIf{it in effects}?:"rain",p.getInt("rainSeconds",3).coerceIn(1,10),p.getInt("rainDensity",16).coerceIn(5,35),p.getInt("rainSize",40).coerceIn(20,70),p.getInt("rainSpeed",100).coerceIn(50,200),p.getString("rainDirection","random")?.takeIf{it in directions}?:"random",p.getBoolean("rainVibration",false))
        }
    }
}
