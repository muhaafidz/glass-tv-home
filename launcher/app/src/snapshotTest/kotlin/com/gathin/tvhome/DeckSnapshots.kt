package com.gathin.tvhome

import android.view.View
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.android.resources.ScreenOrientation
import com.android.resources.UiMode
import org.junit.Rule
import org.junit.Test
import java.util.Date

class DeckSnapshots {
    @get:Rule val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            screenWidth = 1920, screenHeight = 1080, density = Density.XHIGH,
            uiMode = UiMode.TELEVISION, xdpi = 320, ydpi = 320,
            orientation = ScreenOrientation.LANDSCAPE, softButtons = false,
        ),
        theme = "Theme.TvHome",
        renderingMode = com.android.ide.common.rendering.api.SessionParams.RenderingMode.NORMAL,
    )

    private fun render(sea: Boolean, palette: String, studio: Boolean = false, look: String = if (sea) "lautan" else "petak") {
        val labels = listOf("Cinema", "Music", "Live TV", "Photos")
        val icons = listOf(R.drawable.ic_play, R.drawable.ic_music, R.drawable.ic_livetv, R.drawable.ic_appearance)
        val deck = HomeDeck(paparazzi.context, DeckStyle(look, palette), "en", false, object : HomeDeck.Host {
            override fun count() = labels.size
            override fun label(index:Int) = labels[index]
            override fun art(index:Int) = paparazzi.context.getDrawable(icons[index])!!.mutate().apply {
                setTint(if (look=="ufuk" || look=="rimba") { if(index==0) 0xff102235.toInt() else -1 } else if (sea && index==0) 0xff041544.toInt() else if (sea || index==0 || palette=="ink") -1 else 0xff285949.toInt())
            }
            override fun open(index:Int, source: View) {}
            override fun pin(index:Int) {}
            override fun settings() {}
            override fun tools() {}
        })
        deck.focusCurrent()
        deck.update(Date(1778613480000L), "28°   Putrajaya", "Maghrib    7:23 PM")
        if (studio) {
            deck.update(Date(1778613480000L), "", "Hold OK to pin")
            val root = android.widget.FrameLayout(paparazzi.context)
            root.addView(deck)
            root.addView(View(paparazzi.context).apply { setBackgroundColor(0x94000000.toInt()) })
            val panel=DeckMenu(paparazzi.context, "Glass TV Studio", arrayOf(
                "Layout    /    petak", "Colour    /    ink", "Reduce motion    /    Off",
                "Default home", "Run setup again", "Licences"), -1) {}
            val params=android.widget.FrameLayout.LayoutParams(780,-2,android.view.Gravity.END or android.view.Gravity.CENTER_VERTICAL)
            root.addView(panel, params)
            paparazzi.snapshot(root)
        } else paparazzi.snapshot(deck)
    }

    @Test fun ufuk() = render(false, "aprikot", look="ufuk")
    @Test fun rimba() = render(false, "lumut", look="rimba")
    @Test fun lautan() = render(true, "biru")
    @Test fun petak() = render(false, "paper")
    @Test fun ink() = render(false, "ink")
    @Test fun studioSettings() = render(false, "ink", true)
    @Test fun setup() {
        val page = Welcome(paparazzi.context, false, "en", "lautan", false, {_,_,_,_ -> }, {})
        page.render(1)
        paparazzi.snapshot(page)
    }
}
