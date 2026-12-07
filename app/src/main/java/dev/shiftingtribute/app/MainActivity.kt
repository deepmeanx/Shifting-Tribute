package dev.shiftingtribute.app

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.topjohnwu.superuser.Shell

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var rootStatus: TextView
    private lateinit var log: TextView
    private lateinit var prefs: android.content.SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("profile_backup", MODE_PRIVATE)
        buildUi()
        refreshRootStatus()
    }

    private fun buildUi() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 36, 28, 28)
            setBackgroundColor(Color.rgb(17, 19, 24))
        }
        fun text(value: String, size: Float, color: Int = Color.WHITE, bold: Boolean = false) =
            TextView(this).apply {
                text = value
                textSize = size
                setTextColor(color)
                if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(0, 8, 0, 8)
            }

        page.addView(text("SHIFTING TRIBUTE", 23f, 0xFFA5A5FF.toInt(), true))
        page.addView(text("ROOT-BASED MINIMAL MODE", 11f, 0xFF9A9CAA.toInt()))
        rootStatus = text("Checking root…", 14f, 0xFF86D9A5.toInt())
        page.addView(rootStatus)
        status = text("Profile: NORMAL", 20f, Color.WHITE, true)
        page.addView(status)
        page.addView(text("MVP currently changes only Android animation scales. It does not disable sensors, radio services, packages, or VPN.", 14f, 0xFFB7BAC6.toInt()))

        page.addView(actionButton("ACTIVATE MINIMAL MODE") { activateMinimal() })
        page.addView(actionButton("RESTORE ORIGINAL SETTINGS") { restore() })
        page.addView(actionButton("CHECK ROOT") { refreshRootStatus() })
        page.addView(text("Activity log", 16f, Color.WHITE, true))
        log = text("No operations yet.", 12f, 0xFFB7BAC6.toInt())
        page.addView(log)
        page.addView(text("Safety: backups are stored locally before changes. If a value cannot be read, it is not modified. Reboot does not require a boot script.", 12f, 0xFF777D8D.toInt()))

        val scroll = ScrollView(this).apply { addView(page) }
        setContentView(scroll)
    }

    private fun actionButton(label: String, action: () -> Unit): Button = Button(this).apply {
        text = label
        isAllCaps = false
        setOnClickListener { action() }
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 10; bottomMargin = 4 }
    }

    private fun refreshRootStatus() {
        Thread {
            val available = try { Shell.getShell().isRoot } catch (_: Exception) { false }
            runOnUiThread {
                rootStatus.text = if (available) "ROOT ACCESS: AVAILABLE" else "ROOT ACCESS: NOT AVAILABLE"
                rootStatus.setTextColor(if (available) 0xFF86D9A5.toInt() else 0xFFFF9B9B.toInt())
            }
        }.start()
    }

    private fun activateMinimal() {
        runRootOperation("Activate Minimal") {
            val keys = listOf("window_animation_scale", "transition_animation_scale", "animator_duration_scale")
            val oldValues = mutableMapOf<String, String>()
            for (key in keys) {
                val result = Shell.cmd("settings get global $key").exec()
                if (!result.isSuccess || result.out.isEmpty()) throw IllegalStateException("Cannot read $key")
                val value = result.out.first().trim()
                if (value.isBlank() || value == "null") throw IllegalStateException("Unknown original value for $key")
                oldValues[key] = value
            }
            // Persist the complete snapshot before applying any modification.
            val editor = prefs.edit().putBoolean("backup_valid", true)
            oldValues.forEach { (key, value) -> editor.putString(key, value) }
            editor.apply()

            for (key in keys) {
                val result = Shell.cmd("settings put global $key 0").exec()
                if (!result.isSuccess) throw IllegalStateException("Failed to change $key")
            }
            "Animation scales set to 0. Original values backed up."
        }
    }

    private fun restore() {
        runRootOperation("Restore") {
            if (!prefs.getBoolean("backup_valid", false)) {
                throw IllegalStateException("No valid backup found; nothing was changed by this app.")
            }
            val keys = listOf("window_animation_scale", "transition_animation_scale", "animator_duration_scale")
            for (key in keys) {
                val value = prefs.getString(key, null)
                    ?: throw IllegalStateException("Backup missing $key; refusing partial restore")
                // Values originate from settings get and are restricted to a numeric format.
                if (!value.matches(Regex("[0-9]+(\\.[0-9]+)?"))) {
                    throw IllegalStateException("Unexpected backup value for $key")
                }
            }
            for (key in keys) {
                val value = prefs.getString(key, "1")!!
                val result = Shell.cmd("settings put global $key $value").exec()
                if (!result.isSuccess) throw IllegalStateException("Failed to restore $key")
            }
            prefs.edit().putBoolean("backup_valid", false).apply()
            "Original animation scales restored."
        }
    }

    private fun runRootOperation(name: String, operation: () -> String) {
        Thread {
            try {
                if (!Shell.getShell().isRoot) throw IllegalStateException("Root permission was not granted")
                val message = operation()
                runOnUiThread {
                    status.text = if (name == "Restore") "Profile: NORMAL" else "Profile: MINIMAL"
                    log.text = "$name: SUCCESS\n$message"
                    Toast.makeText(this, "Operation completed", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    log.text = "$name: FAILED\n${e.message ?: "Unknown error"}"
                    Toast.makeText(this, "Operation failed", Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }
}
