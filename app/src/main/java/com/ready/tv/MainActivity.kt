package com.ready.tv

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import java.net.URL
import kotlin.concurrent.thread

data class Channel(val name: String, val url: String) { override fun toString() = name }

class MainActivity : AppCompatActivity() {
    // Replace with your own M3U/M3U8 playlist of channels you have the right to stream.
    private val playlistUrl = "https://iptv-org.github.io/iptv/index.m3u"
    private var player: ExoPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        val status = findViewById<TextView>(R.id.status)
        val list = findViewById<ListView>(R.id.channels)
        val view = findViewById<PlayerView>(R.id.player)
        player = ExoPlayer.Builder(this).build().also { view.player = it }

        thread {
            try {
                val channels = parse(URL(playlistUrl).readText())
                runOnUiThread {
                    status.text = "${channels.size} channels"
                    list.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, channels)
                    list.setOnItemClickListener { _, _, pos, _ ->
                        val c = channels[pos]
                        status.text = "Playing: ${c.name}"
                        player?.run { setMediaItem(MediaItem.fromUri(c.url)); prepare(); play() }
                    }
                }
            } catch (e: Exception) {
                runOnUiThread { status.text = "Failed to load playlist: ${e.message}" }
            }
        }
    }

    private fun parse(text: String): List<Channel> {
        val out = mutableListOf<Channel>()
        var name: String? = null
        for (line in text.lineSequence().map { it.trim() }) {
            if (line.startsWith("#EXTINF")) name = line.substringAfterLast(",").trim()
            else if (line.isNotEmpty() && !line.startsWith("#") && name != null) {
                out.add(Channel(name, line)); name = null
            }
        }
        return out
    }

    override fun onStop() { super.onStop(); player?.pause() }
    override fun onDestroy() { super.onDestroy(); player?.release(); player = null }
}
