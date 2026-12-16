package com.dailemoji

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PixelFormat
import android.view.View
import android.view.MotionEvent
import android.view.WindowManager
import android.view.Gravity
import android.os.Handler
import android.os.Looper
import android.hardware.input.InputManager
import kotlin.random.Random

// A short-lived, non-interactive window. Never requests keyboard or touch focus.
object EmojiRainOverlay {
    private val handler=Handler(Looper.getMainLooper())
    private var window:WindowManager?=null
    private var rain:RainView?=null
    private val timeout=Runnable { hide() }
    fun show(c:Context,symbol:String) {
        hide()
        val manager=c.getSystemService(WindowManager::class.java)
        val view=RainView(c,symbol) { hide() }
        val opacity=if(android.os.Build.VERSION.SDK_INT>=31)
            c.getSystemService(InputManager::class.java).maximumObscuringOpacityForTouch.coerceAtMost(0.75f)
            else 0.75f
        val params=WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity=Gravity.TOP or Gravity.START; alpha=opacity }
        manager.addView(view,params)
        window=manager
        rain=view
        view.resumeRain()
        handler.postDelayed(timeout,10000L)
    }
    fun hide() {
        handler.removeCallbacks(timeout)
        val view=rain
        rain=null
        view?.stopRain()
        if(view!=null) try { window?.removeViewImmediate(view) } catch(_:IllegalArgumentException) {}
        window=null
    }
}

internal class RainView(context: Context, private val symbol:String, private val onFinished: () -> Unit): View(context) {
        private data class Particle(var x:Float,var y:Float,val vx:Float,val vy:Float,val size:Float,var life:Float,val duration:Float)
        private val particles=ArrayList<Particle>(100)
        private val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign=Paint.Align.CENTER }
        private val density=resources.displayMetrics.density
        private val random=Random.Default
        private var running=false
        private var held=false
        private var last=0L
        private var burst=0f
        private var accumulator=0f
        fun resumeRain() { running=true; last=0L; burst=3f; invalidate() }
        fun stopRain() { running=false; held=false; particles.clear(); last=0L; accumulator=0f }
        private fun spawn() {
            if(particles.size>=100 || width==0 || height==0) return
            val speed=(65+random.nextFloat()*150)*density
            val size=(24+random.nextFloat()*38)*density
            val sideways=(random.nextFloat()-.5f)*speed*.7f
            val duration=3f+random.nextFloat()*3f
            val p=when(random.nextInt(4)) {
                0 -> Particle(random.nextFloat()*width,-size,sideways,speed,size,duration,duration)
                1 -> Particle(random.nextFloat()*width,height+size,sideways,-speed,size,duration,duration)
                2 -> Particle(-size,random.nextFloat()*height,speed,sideways,size,duration,duration)
                else -> Particle(width+size,random.nextFloat()*height,-speed,sideways,size,duration,duration)
            }
            particles.add(p)
        }
        override fun onDraw(canvas:Canvas) {
            super.onDraw(canvas)
            if(!running) return
            val now=android.os.SystemClock.uptimeMillis()
            val dt=if(last==0L) 0.016f else ((now-last)/1000f).coerceIn(0f,.05f)
            last=now
            if(held || burst>0f) {
                accumulator+=dt*(if(held) 24f else 16f)
                while(accumulator>=1f) { spawn(); accumulator-=1f }
                burst=(burst-dt).coerceAtLeast(0f)
            }
            val iterator=particles.iterator()
            while(iterator.hasNext()) {
                val p=iterator.next()
                p.life-=dt; p.x+=p.vx*dt; p.y+=p.vy*dt
                if(p.life<=0f || p.x < -p.size*2 || p.x > width+p.size*2 || p.y < -p.size*2 || p.y > height+p.size*2) { iterator.remove(); continue }
                paint.textSize=p.size
                paint.alpha=(255*(p.life/.6f).coerceIn(0f,1f)).toInt()
                canvas.drawText(symbol,p.x,p.y-(paint.ascent()+paint.descent())/2,paint)
            }
            if(held || burst>0f || particles.isNotEmpty()) postInvalidateOnAnimation() else { last=0L; onFinished() }
        }
        override fun onTouchEvent(event:MotionEvent):Boolean {
            when(event.actionMasked) {
                MotionEvent.ACTION_DOWN -> { held=true; burst=0f; last=0L; invalidate(); return true }
                MotionEvent.ACTION_UP -> { held=false; performClick(); invalidate(); return true }
                MotionEvent.ACTION_CANCEL -> { held=false; invalidate(); return true }
            }
            return true
        }
        override fun performClick():Boolean { super.performClick(); return true }
    }