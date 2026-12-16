package com.dailemoji

import android.content.*
import android.graphics.*
import android.view.*
import android.os.*
import android.app.KeyguardManager
import android.hardware.input.InputManager
import android.provider.Settings
import kotlin.random.Random
import kotlin.math.*

object EmojiRainOverlay {
    private val handler=Handler(Looper.getMainLooper())
    private var window:WindowManager?=null
    private var rain:RainView?=null
    private var context:Context?=null
    private val timeout=Runnable { hide() }
    private val screenOff=object:BroadcastReceiver(){override fun onReceive(c:Context?,i:Intent?){hide()}}
    fun show(c:Context,symbol:String) {
        hide()
        if(!Settings.canDrawOverlays(c) || c.getSystemService(KeyguardManager::class.java).isKeyguardLocked || !c.getSystemService(PowerManager::class.java).isInteractive) return
        val config=RainConfig.read(c)
        val manager=c.getSystemService(WindowManager::class.java)
        val view=RainView(c,symbol,config){handler.post { if(rain===it) hide() }}
        val opacity=if(Build.VERSION.SDK_INT>=31) c.getSystemService(InputManager::class.java).maximumObscuringOpacityForTouch.coerceAtMost(.75f) else .75f
        val params=WindowManager.LayoutParams(-1,-1,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT).apply { gravity=Gravity.TOP or Gravity.START;alpha=opacity }
        manager.addView(view,params)
        window=manager;rain=view
        try {
            val filter=IntentFilter(Intent.ACTION_SCREEN_OFF)
            if(Build.VERSION.SDK_INT>=33)c.registerReceiver(screenOff,filter,Context.RECEIVER_NOT_EXPORTED) else c.registerReceiver(screenOff,filter)
            context=c
            view.start()
            handler.postDelayed(timeout,(config.seconds+7)*1000L)
            if(config.vibration) {
                val vibrator=if(Build.VERSION.SDK_INT>=31)c.getSystemService(VibratorManager::class.java).defaultVibrator else c.getSystemService(Vibrator::class.java)
                if(vibrator.hasVibrator())vibrator.vibrate(VibrationEffect.createOneShot(25,70))
            }
        } catch(e:Exception){hide();throw e}
    }
    fun hide() {
        handler.removeCallbacks(timeout)
        context?.let{try{it.unregisterReceiver(screenOff)}catch(_:IllegalArgumentException){}}
        context=null
        val view=rain;rain=null;view?.stop()
        if(view!=null)try{window?.removeViewImmediate(view)}catch(_:IllegalArgumentException){}
        window=null
    }
}
internal class RainView(c:Context,private val symbol:String,private val config:RainConfig,private val finished:(RainView)->Unit):View(c){
    private data class P(var x:Float,var y:Float,var vx:Float,var vy:Float,val size:Float,var life:Float,val total:Float,val phase:Float)
    private val particles=ArrayList<P>(100)
    private val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply{textAlign=Paint.Align.CENTER}
    private val d=resources.displayMetrics.density
    private val random=Random.Default
    private var running=false
    private var last=0L
    private var elapsed=0f
    private var acc=0f
    fun start(){running=true;last=0L;elapsed=0f;acc=1f;invalidate()}
    fun stop(){running=false;particles.clear()}
    override fun onDetachedFromWindow(){stop();super.onDetachedFromWindow()}
    private fun spawn(){
        if(particles.size>=100||width==0||height==0)return
        val s=config.size*d*(.65f+random.nextFloat()*.7f)
        val speed=(95f+random.nextFloat()*100f)*d*config.speed/100f
        val life=3f+random.nextFloat()*3f
        val angle=random.nextFloat()*2f*PI.toFloat()
        val drift=(random.nextFloat()-.5f)*speed*.7f
        val edge=when(config.direction){"down"->0;"up"->1;"right"->2;"left"->3;else->random.nextInt(4)}
        val p=when(config.effect){
            "burst"->P(width*.5f,height*.5f,cos(angle)*speed*2,sin(angle)*speed*2,s,life,life,angle)
            "confetti"->P(random.nextFloat()*width,-s,drift,speed*.6f,s*.7f,life,life,angle)
            "spiral"->P(width*.5f,height*.5f,cos(angle)*speed,sin(angle)*speed,s,life,life,angle)
            "bubble"->P(random.nextFloat()*width,height+s,drift,-speed*.65f,s,life,life,angle)
            "gravity"->P(s+random.nextFloat()*(width-2*s).coerceAtLeast(0f),s+random.nextFloat()*height*.15f,drift*.5f,-speed*.25f,s,life,life,angle)
            else->when(edge){0->P(random.nextFloat()*width,-s,drift,speed,s,life,life,angle);1->P(random.nextFloat()*width,height+s,drift,-speed,s,life,life,angle);2->P(-s,random.nextFloat()*height,speed,drift,s,life,life,angle);else->P(width+s,random.nextFloat()*height,-speed,drift,s,life,life,angle)}
        }
        particles.add(p)
    }
    override fun onDraw(canvas:Canvas){
        super.onDraw(canvas)
        if(!running)return
        val now=SystemClock.uptimeMillis()
        val dt=if(last==0L).016f else ((now-last)/1000f).coerceIn(0f,.05f)
        last=now;elapsed+=dt
        if(elapsed<config.seconds){acc+=dt*config.density;while(acc>=1){spawn();acc--}}
        val iter=particles.iterator()
        while(iter.hasNext()){
            val p=iter.next();p.life-=dt
            when(config.effect){
                "gravity"->p.vy+=380f*d*(config.speed/100f)*dt
                "spiral"->{val x=p.vx;val a=2f*dt;p.vx=x*cos(a)-p.vy*sin(a);p.vy=x*sin(a)+p.vy*cos(a)}
                "bubble","confetti"->p.vx+=sin(elapsed*3+p.phase)*25*d*dt
            }
            p.x+=p.vx*dt;p.y+=p.vy*dt
            if(config.effect=="gravity") {
                val floor=(height-p.size*.6f).coerceAtLeast(0f)
                if(p.y>floor && p.vy>0f){p.y=floor;p.vy=if(p.vy>35*d)-p.vy*.48f else 0f;p.vx*=.8f}
                val left=p.size*.5f;val right=(width-left).coerceAtLeast(left)
                if(p.x<left){p.x=left;p.vx=abs(p.vx)*.6f}else if(p.x>right){p.x=right;p.vx=-abs(p.vx)*.6f}
            }
            if(p.life<=0||p.x< -p.size*2||p.x>width+p.size*2||p.y< -p.size*2||p.y>height+p.size*2){iter.remove();continue}
            paint.textSize=p.size;paint.alpha=(255*(p.life/.6f).coerceIn(0f,1f)).toInt()
            canvas.save()
            if(config.effect=="confetti")canvas.rotate((p.total-p.life)*120f,p.x,p.y)
            canvas.drawText(symbol,p.x,p.y-(paint.ascent()+paint.descent())/2,paint)
            canvas.restore()
        }
        if(elapsed<config.seconds||particles.isNotEmpty())postInvalidateOnAnimation() else {running=false;finished(this)}
    }
}
