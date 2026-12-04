package uz.ishora.control

import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class SettingsActivity : AppCompatActivity() {

    private lateinit var container: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scroll = ScrollView(this)
        container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 48, 36, 36)
        }
        scroll.addView(container)
        setContentView(scroll)

        renderList()
    }

    private fun renderList() {
        container.removeAllViews()

        val title = TextView(this).apply {
            text = "Ishoralarni amallarga ulash"
            textSize = 22f
            setPadding(0, 0, 0, 24)
        }
        container.addView(title)

        GestureType.entries.forEach { gesture ->
            val current = GesturePrefs.getAction(this, gesture)
            val btn = Button(this).apply {
                text = "${gesture.emoji} ${gesture.titleUz}\nHozir: ${current.displayLabel()}"
                isAllCaps = false
                setOnClickListener { showActionPicker(gesture) }
            }
            container.addView(btn)
        }
    }

    private fun showActionPicker(gesture: GestureType) {
        val actions = ActionType.entries.toTypedArray()
        val labels = actions.map { it.titleUz }.toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("${gesture.emoji} ${gesture.titleUz}")
            .setItems(labels) { _, which ->
                val chosen = actions[which]
                if (chosen == ActionType.OPEN_APP) {
                    showInstalledAppsPicker(gesture)
                } else {
                    GesturePrefs.setAction(this, gesture, GestureAction(chosen))
                    renderList()
                }
            }
            .show()
    }

    private fun showInstalledAppsPicker(gesture: GestureType) {
        val pm = packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val apps = pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
            .map { info ->
                val label = info.loadLabel(pm).toString()
                val pkg = info.activityInfo.packageName
                label to pkg
            }
            .distinctBy { it.second }
            .sortedBy { it.first }

        val appNames = apps.map { it.first }.toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("Qaysi ilovani ochsin?")
            .setItems(appNames) { _, idx ->
                val (label, pkg) = apps[idx]
                GesturePrefs.setAction(
                    this,
                    gesture,
                    GestureAction(ActionType.OPEN_APP, pkg, label)
                )
                renderList()
            }
            .show()
    }
}
