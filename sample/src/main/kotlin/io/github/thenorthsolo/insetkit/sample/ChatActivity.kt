package io.github.thenorthsolo.insetkit.sample

import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import io.github.thenorthsolo.insetkit.InsetKit
import io.github.thenorthsolo.insetkit.Sides
import io.github.thenorthsolo.insetkit.applyInsets

/**
 * A chat screen drawn edge-to-edge: the toolbar sits under the status bar, the messages scroll behind the
 * navigation bar, and the message box stays above the keyboard while it opens and closes.
 */
class ChatActivity : AppCompatActivity() {

    private val messages = MutableList(30) { "Message ${it + 1}" }
    private var overlayShown = false

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chat)
        InsetKit.installCompatDispatch(window.decorView)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        val list = findViewById<RecyclerView>(R.id.messages)
        val composer = findViewById<ViewGroup>(R.id.composer)
        val input = findViewById<EditText>(R.id.input)

        toolbar.applyInsets {
            padding(statusBars + displayCutout, Sides.TOP + Sides.HORIZONTAL)
        }
        list.applyInsets {
            padding(displayCutout + navigationBars, Sides.HORIZONTAL)
        }
        composer.applyInsets {
            padding(systemBars + displayCutout, Sides.HORIZONTAL)
            padding(navigationBars + ime, Sides.BOTTOM)
        }

        setSupportActionBar(toolbar)
        val adapter = MessageAdapter(messages)
        list.layoutManager = LinearLayoutManager(this).apply { stackFromEnd = true }
        list.adapter = adapter

        findViewById<android.view.View>(R.id.send).setOnClickListener {
            val text = input.text.toString().trim()
            if (text.isEmpty()) return@setOnClickListener
            messages += text
            adapter.notifyItemInserted(messages.lastIndex)
            list.scrollToPosition(messages.lastIndex)
            input.text.clear()
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menu.add(Menu.NONE, MENU_OVERLAY, Menu.NONE, "Show insets").setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId != MENU_OVERLAY) return super.onOptionsItemSelected(item)
        overlayShown = !overlayShown
        if (overlayShown) InsetKit.showDebugOverlay(this) else InsetKit.hideDebugOverlay(this)
        item.title = if (overlayShown) "Hide insets" else "Show insets"
        return true
    }

    private class MessageAdapter(private val items: List<String>) : RecyclerView.Adapter<MessageAdapter.Holder>() {
        class Holder(val text: TextView) : RecyclerView.ViewHolder(text)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val density = parent.resources.displayMetrics.density
            val view = TextView(parent.context).apply {
                textSize = 16f
                setPadding((16 * density).toInt(), (12 * density).toInt(), (16 * density).toInt(), (12 * density).toInt())
            }
            return Holder(view)
        }

        override fun onBindViewHolder(holder: Holder, position: Int) {
            holder.text.text = items[position]
        }

        override fun getItemCount(): Int = items.size
    }

    private companion object {
        const val MENU_OVERLAY = 1
    }
}
