package com.gathin.tvhome

import android.view.View
import android.graphics.*
import android.graphics.drawable.BitmapDrawable
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.android.resources.ScreenOrientation
import com.android.resources.UiMode
import org.junit.Rule
import org.junit.Test
import java.util.Date

class ShortcutSnapshots {
    @get:Rule val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            screenWidth = 1920, screenHeight = 1080, density = Density.XHIGH,
            uiMode = UiMode.TELEVISION, xdpi = 320, ydpi = 320,
            orientation = ScreenOrientation.LANDSCAPE, softButtons = false,
        ),
        theme = "Theme.TvHome",
        renderingMode = com.android.ide.common.rendering.api.SessionParams.RenderingMode.NORMAL,
    )

    private fun render(look:String,mode:Int,position:Int,stars:Boolean=false, tint:Boolean=false, light:Boolean=false){
        val labels=listOf("Cinema","Pulse","Reel+","Play","Live","Orbit","Sports","Vista","Travel","Gallery","News","Studio")
        val colors=listOf(0xffed1531,0xff8e36f4,0xff00cfa1,0xffff802d,0xff2083ff,0xff7733ed,0xff00be99,0xffff5932)
        val deck=HomeDeck(paparazzi.context,DeckStyle(look,DeckStyle.colors(look)[0]),"en",false,object:HomeDeck.Host{
            override fun count()=32
            override fun shortcuts()=ShortcutStyle(12,mode,stars,true,tint,light)
            override fun studio()=true
            override fun pinned(index:Int)=index<12
            override fun label(index:Int)=labels[index%12]
            override fun art(index:Int):BitmapDrawable {
                val wide=mode==ShortcutStyle.BANNERS
                val w=if(wide)320 else 180
                val b=Bitmap.createBitmap(w,180,Bitmap.Config.ARGB_8888)
                val c=Canvas(b)
                val p=Paint(Paint.ANTI_ALIAS_FLAG)
                val tone=colors[index%colors.size].toInt()
                p.shader=LinearGradient(0f,0f,w.toFloat(),180f,tone,0xff080c25.toInt(),Shader.TileMode.CLAMP)
                c.drawRoundRect(0f,0f,w.toFloat(),180f,22f,22f,p)
                p.shader=null
                p.textAlign=Paint.Align.CENTER
                p.color=Color.WHITE
                p.typeface=Typeface.create("sans-serif-black",Typeface.BOLD_ITALIC)
                p.textSize=if(wide)58f else 106f
                c.drawText(if(wide) labels[index%12] else labels[index%12].take(1),w/2f,if(wide)110f else 128f,p)
                return BitmapDrawable(paparazzi.context.resources,b)
            }
            override fun open(index:Int,source:View){}
            override fun pin(index:Int){}
            override fun settings(){}
            override fun tools(){}
        })
        deck.restore(position.toString())
        check(deck.focusedKey()==position.toString())
        check(!deck.back())
        deck.openLibrary(15)
        check(deck.focusedKey()=="15")
        check(deck.back())
        deck.restore(position.toString())
        deck.update(Date(1778613480000L),"","")
        paparazzi.snapshot(deck)
    }

    @Test fun adaptive()=render("angkasa",1,0,true,true)
    @Test fun starIcons()=render("petak",2,4,true)
    @Test fun lightMode()=render("kaca",1,0,true,true,true)
    @Test fun banners()=render("kaca",1,0)
    @Test fun dockSecond()=render("angkasa",1,4)
    @Test fun iconDock()=render("senyap",2,0)
    @Test fun thirdPage()=render("warisan",1,8,true)
    @Test fun listBanners()=render("lautan",1,0)
}
