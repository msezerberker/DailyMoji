package com.dailemoji

import android.app.Activity
import android.os.Bundle
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color
import android.view.View
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Button
import android.view.Gravity
import android.content.Context
import kotlin.random.Random

class EmojiRainActivity : Activity() {
    private lateinit var rain: RainView
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val symbol=intent.getStringExtra("symbol")?.takeIf { it.length in 1..64 } ?: EmojiRepository.today(this).symbol
        val english=intent.getBooleanExtra("english",Preferences.english(this))
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        window.statusBarColor=Color.BLACK
        window.navigationBarColor=Color.BLACK
        val root=FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        rain=RainView(this,symbol)
        root.addView(rain,FrameLayout.LayoutParams(-1,-1))
        val controls=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            gravity=Gravity.CENTER
            setPadding(16,12,16,24)
            setBackgroundColor(0xB0201D2B.toInt())
        }
        controls.addView(TextView(this).apply {
            text=if(english) "Hold the screen for more emoji rain" else "Daha fazla emoji için ekrana basılı tut"
            setTextColor(Color.WHITE); gravity=Gravity.CENTER; textSize=16f
        })
        controls.addView(Button(this).apply {
            text=if(english) "Close" else "Kapat"
            setOnClickListener { finish() }
        })
        root.addView(controls,FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM))
        root.setOnApplyWindowInsetsListener { v,insets ->
            @Suppress("DEPRECATION")
            v.setPadding(insets.systemWindowInsetLeft,insets.systemWindowInsetTop,insets.systemWindowInsetRight,insets.systemWindowInsetBottom)
            insets
        }
        setContentView(root)
        root.requestApplyInsets()
    }
    override fun onResume() { super.onResume(); rain.resumeRain() }
    override fun onPause() { rain.stopRain(); super.onPause() }

    private class RainView(context: Context, private val symbol:String): View(context) {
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
            if(held || burst>0f || particles.isNotEmpty()) postInvalidateOnAnimation() else last=0L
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
}
