package uz.ishora.control

import android.content.Context

object GesturePrefs {
    private const val PREFS_NAME = "ishora_prefs"

    fun getAction(context: Context, gesture: GestureType): GestureAction {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = gesture.name
        val typeName = prefs.getString("${key}_type", null)
        if (typeName == null) {
            return defaultAction(gesture)
        }
        val actionType = runCatching { ActionType.valueOf(typeName) }.getOrDefault(ActionType.NONE)
        val pkg = prefs.getString("${key}_pkg", "") ?: ""
        val label = prefs.getString("${key}_label", "") ?: ""
        return GestureAction(actionType, pkg, label)
    }

    fun setAction(context: Context, gesture: GestureType, action: GestureAction) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = gesture.name
        prefs.edit()
            .putString("${key}_type", action.actionType.name)
            .putString("${key}_pkg", action.packageName)
            .putString("${key}_label", action.appLabel)
            .apply()
    }

    private fun defaultAction(gesture: GestureType): GestureAction {
        return when (gesture) {
            GestureType.VICTORY -> GestureAction(
                ActionType.OPEN_APP,
                "org.telegram.messenger",
                "Telegram"
            )
            GestureType.OPEN_PALM -> GestureAction(ActionType.OPEN_GALLERY)
            GestureType.FIST -> GestureAction(ActionType.GO_BACK)
            GestureType.THUMB_UP -> GestureAction(ActionType.SWIPE_NEXT)
            GestureType.THREE_FINGERS -> GestureAction(ActionType.OPEN_IN_APP_ZOOM)
            GestureType.PINCH_OUT -> GestureAction(ActionType.ZOOM_IN)
            GestureType.PINCH_IN -> GestureAction(ActionType.ZOOM_OUT)
        }
    }
}
