package uz.ishora.control

import android.graphics.Bitmap
import android.graphics.Matrix
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import java.util.concurrent.Executors

class GalleryZoomActivity : AppCompatActivity() {

    private lateinit var imageView: ImageView
    private lateinit var infoText: TextView
    private var currentScale = 1.0f

    private val cameraExecutor = Executors.newSingleThreadExecutor()
    private var handLandmarker: HandLandmarker? = null
    private val classifier = GestureClassifier()

    private val pickImage = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            currentScale = 1.0f
            imageView.scaleX = 1.0f
            imageView.scaleY = 1.0f
            imageView.setImageURI(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 36, 24, 24)
        }

        val pickBtn = Button(this).apply {
            text = "Galereyadan rasm tanlash"
            setOnClickListener { pickImage.launch("image/*") }
        }

        infoText = TextView(this).apply {
            text = "Bosh va ko'rsatkich barmoqni ochib-yopib rasmni kattalashtiring"
            setPadding(0, 12, 0, 12)
        }

        imageView = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
            scaleType = ImageView.ScaleType.FIT_CENTER
            setImageResource(android.R.drawable.ic_menu_gallery)
        }

        root.addView(pickBtn)
        root.addView(infoText)
        root.addView(imageView)
        setContentView(root)

        setupHandLandmarker()
        startCamera()
    }

    private fun setupHandLandmarker() {
        val baseOptions = BaseOptions.builder()
            .setModelAssetPath("hand_landmarker.task")
            .build()
        val options = HandLandmarker.HandLandmarkerOptions.builder()
            .setBaseOptions(baseOptions)
            .setRunningMode(RunningMode.IMAGE)
            .setNumHands(1)
            .build()
        handLandmarker = HandLandmarker.createFromOptions(this, options)
    }

    private fun startCamera() {
        val providerFuture = ProcessCameraProvider.getInstance(this)
        providerFuture.addListener({
            val cameraProvider = providerFuture.get()
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
            analysis.setAnalyzer(cameraExecutor) { proxy ->
                analyzeFrame(proxy)
            }
            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(
                this,
                CameraSelector.DEFAULT_FRONT_CAMERA,
                analysis
            )
        }, ContextCompat.getMainExecutor(this))
    }

    private fun analyzeFrame(proxy: ImageProxy) {
        try {
            val landmarker = handLandmarker ?: return
            val bmp = proxy.toBitmap()
            val rotated = rotateBitmap(bmp, proxy.imageInfo.rotationDegrees.toFloat())
            val mpImage = BitmapImageBuilder(rotated).build()
            val result = landmarker.detect(mpImage)
            val landmarks = result.landmarks().firstOrNull() ?: return

            val res = classifier.classify(landmarks)
            if (res.gesture == GestureType.PINCH_OUT || res.gesture == GestureType.PINCH_IN) {
                val factor = if (res.gesture == GestureType.PINCH_OUT) 1.15f else 0.87f
                runOnUiThread {
                    currentScale = (currentScale * factor).coerceIn(0.5f, 4.0f)
                    imageView.scaleX = currentScale
                    imageView.scaleY = currentScale
                    infoText.text = "Masshtab: ${"%.1f".format(currentScale)}x"
                }
            }
        } catch (_: Exception) {
        } finally {
            proxy.close()
        }
    }

    private fun rotateBitmap(bmp: Bitmap, deg: Float): Bitmap {
        if (deg == 0f) return bmp
        val m = Matrix().apply { postRotate(deg) }
        return Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
    }

    override fun onDestroy() {
        super.onDestroy()
        handLandmarker?.close()
        cameraExecutor.shutdown()
    }
}
