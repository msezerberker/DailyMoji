package com.dailemoji
import android.content.Context
import org.json.JSONObject
import org.json.JSONArray
object Collections {
    fun read(c:Context):Map<String,Set<String>> {
        val raw=Preferences.prefs(c).getString("collections","{}")?:"{}"
        return try{val o=JSONObject(raw);o.keys().asSequence().associateWith{k->val a=o.getJSONArray(k);(0 until a.length()).map{a.getString(it)}.toSet()}}catch(_:Exception){emptyMap()}
    }
    private fun write(c:Context,m:Map<String,Set<String>>){val o=JSONObject();m.forEach{(k,v)->o.put(k,JSONArray(v.toList()))};val p=Preferences.prefs(c);val editor=p.edit().putString("collections",o.toString());p.all.forEach{(k,v)->if((k=="category"||(k.startsWith("widget:")&&k.endsWith(":category")))&&v is String&&EmojiSource.isCollection(v)&&m[EmojiSource.name(v)].isNullOrEmpty()) editor.remove(k)};editor.apply()}
    fun create(c:Context,name:String){val n=name.trim();if(n.isNotEmpty()&&n.length<=60){val m=read(c);if(n !in m && m.size<100)write(c,m+(n to emptySet()))}}
    fun toggle(c:Context,name:String,symbol:String){val m=read(c);val s=m[name]?.toMutableSet()?:return;if(!s.add(symbol))s.remove(symbol);write(c,m+(name to s))}
    fun delete(c:Context,name:String)=write(c,read(c)-name)
    fun discovered(c:Context)=Preferences.prefs(c).getStringSet("discovered",emptySet())?.toSet().orEmpty()+Preferences.history(c).values
    fun discover(c:Context,symbol:String){val s=discovered(c)+symbol;Preferences.prefs(c).edit().putStringSet("discovered",s.toSet()).apply()}
    fun streak(days:Set<String>,today:java.time.LocalDate):Int{
        var d=if(today.toString() in days)today else today.minusDays(1);var n=0
        while(d.toString() in days){n++;d=d.minusDays(1)}
        return n
    }
}
