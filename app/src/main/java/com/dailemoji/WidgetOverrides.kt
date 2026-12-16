package com.dailemoji
import android.content.Context
data class WidgetConfig(val theme:String,val english:Boolean,val category:String)
data class WidgetLook(val font:Int,val opacity:Int,val meaning:Boolean,val example:Boolean,val secondary:Boolean,val radius:Int,val background:String,val ink:String,val border:Boolean,val layout:String)
object WidgetOverrides {
    private fun key(id:Int,k:String)=if(id==0) "look:$k" else "widget:$id:$k"
    fun get(c:Context,id:Int):WidgetConfig {
        val p=Preferences.prefs(c)
        return WidgetConfig(p.getString(key(id,"theme"),null)?:Preferences.theme(c),p.getBoolean(key(id,"english"),Preferences.english(c)),p.getString(key(id,"category"),null)?:Preferences.category(c))
    }
    fun set(c:Context,id:Int,config:WidgetConfig) {
        Preferences.prefs(c).edit().putString(key(id,"theme"),config.theme).putBoolean(key(id,"english"),config.english).putString(key(id,"category"),config.category).apply()
    }
    fun look(c:Context,id:Int):WidgetLook {
        val p=Preferences.prefs(c)
        fun n(k:String,d:Int)=p.getInt(key(id,k),p.getInt(key(0,k),d))
        fun f(k:String,d:Boolean)=p.getBoolean(key(id,k),p.getBoolean(key(0,k),d))
        fun s(k:String,d:String)=p.getString(key(id,k),p.getString(key(0,k),d))?:d
        return WidgetLook(n("font",Preferences.fontPercent(c)).coerceIn(85,125),n("opacity",Preferences.opacity(c)).coerceIn(0,100),f("meaning",Preferences.showMeaning(c)),f("example",Preferences.showExample(c)),f("secondary",Preferences.showSecondary(c)),n("radius",24).coerceIn(0,32),s("background",""),s("ink",""),f("border",false),s("layout","auto"))
    }
    fun put(c:Context,id:Int,k:String,v:Any){
        val e=Preferences.prefs(c).edit()
        when(v){is Int->e.putInt(key(id,k),v);is Boolean->e.putBoolean(key(id,k),v);is String->e.putString(key(id,k),v)}
        e.apply()
    }
    fun colors(theme:String,look:WidgetLook):Palette {
        val p=palette(theme)
        fun color(s:String,fallback:Long)=try{android.graphics.Color.parseColor(s).toLong() and 0xffffffffL}catch(_:Exception){fallback}
        return p.copy(bg=color(look.background,p.bg),ink=color(look.ink,p.ink),muted=color(look.ink,p.muted))
    }
    fun reset(c:Context,id:Int) {
        val p=Preferences.prefs(c);val editor=p.edit()
        p.all.keys.filter{it.startsWith(if(id==0)"look:" else "widget:$id:")}.forEach{editor.remove(it)}
        editor.apply()
    }
}
