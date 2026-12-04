package uz.ishora.control

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import kotlin.math.hypot

class GestureClassifier {
    private var lastPinchDist: Float? = null

    data class DetectionResult(
        val gesture: GestureType?,
        val pinchDelta: Float = 0f
    )

    fun classify(landmarks: List<NormalizedLandmark>): DetectionResult {
        if (landmarks.size < 21) return DetectionResult(null)

        val thumbTip = landmarks[4]
        val thumbIp = landmarks[3]
        val indexTip = landmarks[8]
        val indexPip = landmarks[6]
        val middleTip = landmarks[12]
        val middlePip = landmarks[10]
        val ringTip = landmarks[16]
        val ringPip = landmarks[14]
        val pinkyTip = landmarks[20]
        val pinkyPip = landmarks[18]
        val wrist = landmarks[0]

        val indexOpen = dist(indexTip, wrist) > dist(indexPip, wrist) * 1.12f
        val middleOpen = dist(middleTip, wrist) > dist(middlePip, wrist) * 1.12f
        val ringOpen = dist(ringTip, wrist) > dist(ringPip, wrist) * 1.12f
        val pinkyOpen = dist(pinkyTip, wrist) > dist(pinkyPip, wrist) * 1.12f
        val thumbOpen = dist(thumbTip, landmarks[17]) > dist(thumbIp, landmarks[17]) * 1.10f

        val pinchDist = dist(thumbTip, indexTip)
        var pinchGesture: GestureType? = null
        var delta = 0f

        if (!middleOpen && !ringOpen && !pinkyOpen && (indexOpen || thumbOpen)) {
            val prev = lastPinchDist
            if (prev != null) {
                delta = pinchDist - prev
                if (delta > 0.045f) {
                    pinchGesture = GestureType.PINCH_OUT
                    lastPinchDist = pinchDist
                } else if (delta < -0.045f) {
                    pinchGesture = GestureType.PINCH_IN
                    lastPinchDist = pinchDist
                }
            } else {
                lastPinchDist = pinchDist
            }
            if (pinchGesture != null) {
                return DetectionResult(pinchGesture, delta)
            }
        } else {
            lastPinchDist = null
        }

        val gesture = when {
            indexOpen && middleOpen && ringOpen && pinkyOpen && thumbOpen -> GestureType.OPEN_PALM
            indexOpen && middleOpen && !ringOpen && !pinkyOpen -> GestureType.VICTORY
            indexOpen && middleOpen && ringOpen && !pinkyOpen -> GestureType.THREE_FINGERS
            thumbOpen && !indexOpen && !middleOpen && !ringOpen && !pinkyOpen -> GestureType.THUMB_UP
            !indexOpen && !middleOpen && !ringOpen && !pinkyOpen && !thumbOpen -> GestureType.FIST
            else -> null
        }

        return DetectionResult(gesture, delta)
    }

    private fun dist(a: NormalizedLandmark, b: NormalizedLandmark): Float {
        return hypot(a.x() - b.x(), a.y() - b.y())
    }
}
