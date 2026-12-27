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

private fun checkSize(paparazzi:Paparazzi,look:String,language:String){
    val names=listOf("Cinema","International Documentary Channel","Kids","Photos")
    val deck=HomeDeck(paparazzi.context,DeckStyle(look,DeckStyle.colors(look)[0]),language,false,object:HomeDeck.Host{
        override fun count()=101
        override fun shortcuts()=ShortcutStyle(8,1,true,true,true,false)
        override fun label(index:Int)=names[index%4]
        override fun pinned(index:Int)=index<8
        override fun art(index:Int)=LetterIcon(names[index%4],0xff218782.toInt())
        override fun open(index:Int,source:View){}
        override fun pin(index:Int){}
        override fun settings(){}
        override fun tools(){}
    })
    deck.restore("4")
    check(deck.focusedKey()=="4")
    deck.update(Date(1778613480000L),"28°   Putrajaya","Maghrib    7:23 PM")
    paparazzi.snapshot(deck)
}

class HdSnapshots {
    @get:Rule val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            screenWidth = 1280, screenHeight = 720, density = Density.TV,
            uiMode = UiMode.TELEVISION, xdpi = 213, ydpi = 213,
            orientation = ScreenOrientation.LANDSCAPE, softButtons = false,
        ),
        theme = "Theme.TvHome",
        renderingMode = com.android.ide.common.rendering.api.SessionParams.RenderingMode.NORMAL,
    )

    @Test fun hd()=checkSize(paparazzi,"angkasa","ms")
}
class UhdSnapshots {
    @get:Rule val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            screenWidth = 3840, screenHeight = 2160, density = Density.XXXHIGH,
            uiMode = UiMode.TELEVISION, xdpi = 640, ydpi = 640,
            orientation = ScreenOrientation.LANDSCAPE, softButtons = false,
        ),
        theme = "Theme.TvHome",
        renderingMode = com.android.ide.common.rendering.api.SessionParams.RenderingMode.NORMAL,
    )

    @Test fun uhd()=checkSize(paparazzi,"warisan","id")
}
