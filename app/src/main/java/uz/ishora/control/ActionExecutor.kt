package uz.ishora.control

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

object ActionExecutor {
    fun execute(
        context: Context,
        action: GestureAction,
        onInAppZoom: ((Float) -> Unit)? = null
    ) {
        when (action.actionType) {
            ActionType.NONE -> Unit

            ActionType.OPEN_APP -> {
                if (action.packageName.isNotBlank()) {
                    val launchIntent = context.packageManager.getLaunchIntentForPackage(action.packageName)
                    if (launchIntent != null) {
                        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(launchIntent)
                    } else {
                        Toast.makeText(
                            context,
                            "${action.appLabel.ifBlank { action.packageName }} topilmadi",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }

            ActionType.OPEN_GALLERY -> {
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(Uri.parse("content://media/internal/images/media"), "image/*")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                val fallback = Intent(Intent.ACTION_PICK).apply {
                    type = "image/*"
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                try {
                    context.startActivity(intent)
                } catch (_: Exception) {
                    runCatching { context.startActivity(fallback) }
                }
            }

            ActionType.OPEN_IN_APP_ZOOM -> {
                val intent = Intent(context, GalleryZoomActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }

            ActionType.ZOOM_IN -> {
                if (onInAppZoom != null) {
                    onInAppZoom(1.20f)
                } else {
                    GestureAccessibilityService.instance?.performPinch(zoomIn = true)
                }
            }

            ActionType.ZOOM_OUT -> {
                if (onInAppZoom != null) {
                    onInAppZoom(0.83f)
                } else {
                    GestureAccessibilityService.instance?.performPinch(zoomIn = false)
                }
            }

            ActionType.GO_BACK -> {
                GestureAccessibilityService.instance?.performBack()
            }

            ActionType.GO_HOME -> {
                GestureAccessibilityService.instance?.performHome()
            }

            ActionType.SWIPE_NEXT -> {
                GestureAccessibilityService.instance?.performSwipeLeft()
            }
        }
    }
}
