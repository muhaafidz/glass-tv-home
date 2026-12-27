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

    private fun render(sea: Boolean, palette: String, studio: Boolean = false, plain:Boolean=false, look: String = if (sea) "lautan" else "petak", size:Int=4, at:Int=-1) {
        val samples = listOf("Cinema", "Music", "Live TV", "Photos", "Sports", "Books", "Podcasts",
            "Radio", "Travel", "Concerts", "Weather", "Art", "Fitness", "Audio", "News", "Gallery")
        val labels = List(size) {
            if(it==73) "International Documentary Channel"
            else samples[it % samples.size] + if(it>=samples.size) " "+(it+1) else ""
        }
        val icons = listOf(R.drawable.ic_play, R.drawable.ic_music, R.drawable.ic_livetv, R.drawable.ic_appearance)
        val deck = HomeDeck(paparazzi.context, DeckStyle(look, palette), "en", false, object : HomeDeck.Host {
            override fun count() = labels.size
            override fun studio() = studio
            override fun pinned(index:Int) = index==0
            override fun label(index:Int) = labels[index]
            override fun art(index:Int) = paparazzi.context.getDrawable(icons[index % icons.size])!!.mutate().apply {
                val focused=index==maxOf(0,at)
                setTint(if (look=="ufuk" || look=="rimba" || (DeckStyle.signature(look) && look!="kaca")) { if(focused) 0xff102235.toInt() else -1 } else if (sea && focused) 0xff041544.toInt() else if (sea || focused || palette=="ink") -1 else 0xff285949.toInt())
            }
            override fun open(index:Int, source: View) {}
            override fun pin(index:Int) {}
            override fun settings() {}
            override fun tools() {}
        })
        if(at>=0) deck.openLibrary(at) else deck.focusCurrent()
        deck.update(Date(1778613480000L), "28°   Putrajaya", "Maghrib    7:23 PM")
        if (studio) {
            deck.update(Date(1778613480000L), "", "")
            if(plain){paparazzi.snapshot(deck);return}
            val root = android.widget.FrameLayout(paparazzi.context)
            root.addView(deck)
            root.addView(View(paparazzi.context).apply { setBackgroundColor(0x94000000.toInt()) })
            val panel=ControlPanel(paparazzi.context,"Glass TV Studio",arrayOf(
                "Layout","Colour","Reduce motion  ·  Off","Features","My apps","Hidden apps  ·  0",
                "Default home","Run setup again","Licences"),4,
                {view,_ -> view.preview(look,palette,null,"Petak   /   Ink","Hold OK on an app to pin, move or hide it.") },{})
            val params=android.widget.FrameLayout.LayoutParams(1692,912,android.view.Gravity.CENTER)
            root.addView(panel, params)
            paparazzi.snapshot(root)
        } else paparazzi.snapshot(deck)
    }

    @Test fun shortcutSettings(){
        val root=android.widget.FrameLayout(paparazzi.context)
        root.setBackgroundColor(0xff080f19.toInt())
        val rows=arrayOf("Favourites   ·   12","Artwork   ·   Banners","Pin stars   ·   On","Focus glow   ·   On",
            "Graphics   ·   Standard","Adaptive tint   ·   On")
        val panel=ControlPanel(paparazzi.context,"Home shortcuts",rows,1,
            {view,i -> view.shortcuts(ShortcutStyle(12,1,true,true,true,false),rows[i],
                "TV banners use icons when artwork is missing. Initials take priority.") },{})
        root.addView(panel,android.widget.FrameLayout.LayoutParams(1692,912,android.view.Gravity.CENTER))
        paparazzi.snapshot(root)
    }
    @Test fun largeHome() = render(false,"ais",true,true,"kaca",101)
    @Test fun largeGrid() = render(false,"ais",true,true,"kaca",101,48)
    @Test fun largeDock() = render(false,"orbit",true,true,"angkasa",101,72)
    @Test fun largeColumns() = render(false,"zamrud",true,true,"warisan",101,100)
    @Test fun largeList() = render(true,"biru",true,true,"lautan",101,6)

    @Test fun catalogChanges() {
        val ids=MutableList(1000) { "app"+it }
        var requests=0
        val deck=HomeDeck(paparazzi.context, DeckStyle("petak","paper"), "en", false, object : HomeDeck.Host {
            override fun count()=ids.size
            override fun key(index:Int)=ids[index]
            override fun label(index:Int)=key(index)
            override fun art(index:Int):android.graphics.drawable.Drawable? {
                requests++
                return paparazzi.context.getDrawable(R.drawable.ic_play)
            }
            override fun open(index:Int,source:View){}
            override fun pin(index:Int){}
            override fun settings(){}
            override fun tools(){}
        })
        check(requests==4)
        deck.openLibrary(999)
        check(requests==8 && deck.focusedKey()=="app999")
        val key=deck.focusedKey()
        ids.addAll(0,List(5) { "new"+it })
        deck.restore(key)
        check(deck.focusedKey()==key)
        ids.removeAt(ids.lastIndex)
        deck.restore(key)
        check(deck.focusedKey()=="app998")
        ids.clear()
        deck.restore(deck.focusedKey())
        check(deck.focusedKey()==null)
        ids.add("returning")
        deck.restore(null)
        check(deck.focusedKey()=="returning")
        deck.openLibrary(0)
        check(deck.back() && deck.focusedKey()==null)
        deck.update(Date(1778613480000L),"","")
        paparazzi.snapshot(deck)
    }

    @Test fun kaca() = render(false,"ais",true,true,"kaca")
    @Test fun senyap() = render(false,"kapur",true,true,"senyap")
    @Test fun angkasa() = render(false,"orbit",true,true,"angkasa")
    @Test fun warisan() = render(false,"zamrud",true,true,"warisan")
    @Test fun ufuk() = render(false, "aprikot", look="ufuk")
    @Test fun rimba() = render(false, "lumut", look="rimba")
    @Test fun lautan() = render(true, "biru")
    @Test fun petak() = render(false, "paper")
    @Test fun ink() = render(false, "ink")
    @Test fun studioLautan() = render(true,"biru",true,true)
    @Test fun studioPetak() = render(false,"paper",true,true)
    @Test fun studioUfuk() = render(false,"aprikot",true,true,"ufuk")
    @Test fun studioRimba() = render(false,"lumut",true,true,"rimba")
    @Test fun studioSettings() = render(false, "ink", true)
    @Test fun features(){
        val root=android.widget.FrameLayout(paparazzi.context)
        root.setBackgroundColor(0xff080f19.toInt())
        val rows=arrayOf("Minimal mode   ·   Off","Folders   ·   On","App icons   ·   Original","Startup app   ·   Off","Reset features","Forget missing app","Home shortcuts")
        val panel=ControlPanel(paparazzi.context,"Features",rows,1,
            {view,i -> view.feature(i,rows[i],"Open folders above All apps or on the top bar. Turning this off keeps your groups.",true,0) },{})
        root.addView(panel,android.widget.FrameLayout.LayoutParams(1692,912,android.view.Gravity.CENTER))
        paparazzi.snapshot(root)
    }
    @Test fun colourPicker(){
        val root=android.widget.FrameLayout(paparazzi.context)
        root.setBackgroundColor(0xff080f19.toInt())
        val panel=ControlPanel(paparazzi.context,"Colour",ControlPanel.names(DeckStyle.SUNSET,"nila"),0,
            {view,i -> view.preview("ufuk",DeckStyle.SUNSET[i],null,"Ufuk   /   "+ControlPanel.name(DeckStyle.SUNSET[i]),"Browse colours. Press OK to apply or Back to cancel.") },{})
        root.addView(panel,android.widget.FrameLayout.LayoutParams(1692,912,android.view.Gravity.CENTER))
        paparazzi.snapshot(root)
    }
    @Test fun appActions(){
        val root=android.widget.FrameLayout(paparazzi.context)
        root.setBackgroundColor(0xff080f19.toInt())
        root.addView(DeckMenu(paparazzi.context,"Cinema",arrayOf("Pin to favourites","Move","Hide from Home","App info","Cancel"),-1) {},
            android.widget.FrameLayout.LayoutParams(780,-2,android.view.Gravity.CENTER))
        paparazzi.snapshot(root)
    }
    @Test fun privacy(){
        val page=Welcome(paparazzi.context,false,"en","rimba",false,{_,_,_,_,_ -> },{})
        page.render(2)
        paparazzi.snapshot(page)
    }
    @Test fun senyapSetup() {
        val page = Welcome(paparazzi.context, true, "en", "senyap", false, {_,_,_,_,_ -> }, {})
        page.render(1)
        paparazzi.snapshot(page)
    }
    @Test fun setup() {
        val page = Welcome(paparazzi.context, false, "en", "lautan", false, {_,_,_,_,_ -> }, {})
        page.render(1)
        paparazzi.snapshot(page)
    }
}
