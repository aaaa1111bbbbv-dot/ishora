package uz.ishora.control

enum class GestureType(val titleUz: String, val emoji: String) {
    VICTORY("Ikki barmoq (V-belgisi)", "✌️"),
    OPEN_PALM("Ochiq kaft (5 barmoq)", "✋"),
    FIST("Musht tugish", "✊"),
    THUMB_UP("Bosh barmoq yuqoriga", "👍"),
    THREE_FINGERS("Uch barmoq", "🤟"),
    PINCH_IN("Barmoqlarni yaqinlashtirish (Kichraytirish)", "🤏"),
    PINCH_OUT("Barmoqlarni ochish (Kattalashtirish)", "🖐️")
}

enum class ActionType(val titleUz: String) {
    NONE("Hech narsa qilmaslik"),
    OPEN_APP("Ilovani ochish"),
    OPEN_GALLERY("Galereyani ochish"),
    OPEN_IN_APP_ZOOM("Ilova ichidagi Zoom Galereya"),
    ZOOM_IN("Ekranni kattalashtirish (Zoom In)"),
    ZOOM_OUT("Ekranni kichraytirish (Zoom Out)"),
    GO_BACK("Orqaga qaytish (Back)"),
    GO_HOME("Bosh ekranga chiqish (Home)"),
    SWIPE_NEXT("Keyingi rasm / sahifaga surish")
}

data class GestureAction(
    val actionType: ActionType,
    val packageName: String = "",
    val appLabel: String = ""
) {
    fun displayLabel(): String {
        return if (actionType == ActionType.OPEN_APP && appLabel.isNotBlank()) {
            "Ilova: $appLabel"
        } else {
            actionType.titleUz
        }
    }
}
