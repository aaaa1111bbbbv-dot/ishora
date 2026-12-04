package uz.ishora.control

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private lateinit var previewView: PreviewView
    private lateinit var statusText: TextView
    private lateinit var bgButton: Button
    private lateinit var accessText: TextView

    private val cameraExecutor = Executors.newSingleThreadExecutor()
    private var handLandmarker: HandLandmarker? = null
    private val classifier = GestureClassifier()
    private var lastActionTime = 0L

    private val permLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants[Manifest.permission.CAMERA] == true) {
            startPreviewCamera()
        } else {
            Toast.makeText(this, "Kamera ruxsati kerak", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 48, 36, 36)
        }

        val title = TextView(this).apply {
            text = "Ishora Control"
            textSize = 24f
            setPadding(0, 0, 0, 12)
        }

        statusText = TextView(this).apply {
            text = "Kameraga qo'l ishorasini ko'rsating..."
            textSize = 15f
            setPadding(0, 0, 0, 16)
        }

        previewView = PreviewView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                620
            )
        }

        bgButton = Button(this).apply {
            text = "Fon rejimini yoqish (Boshqa ilovalar ustida)"
            setOnClickListener { toggleBackgroundService() }
        }

        val accessBtn = Button(this).apply {
            text = "Maxsus imkoniyatlar (Accessibility) sozlash"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        accessText = TextView(this).apply {
            textSize = 13f
            setPadding(0, 6, 0, 14)
        }

        val settingsBtn = Button(this).apply {
            text = "Ishoralar va amallarni sozlash"
            setOnClickListener {
                startActivity(Intent(this@MainActivity, SettingsActivity::class.java))
            }
        }

        val galleryBtn = Button(this).apply {
            text = "Ilova ichidagi Zoom Galereyani ochish"
            setOnClickListener {
                startActivity(Intent(this@MainActivity, GalleryZoomActivity::class.java))
            }
        }

        root.addView(title)
        root.addView(statusText)
        root.addView(previewView)
        root.addView(bgButton)
        root.addView(accessBtn)
        root.addView(accessText)
        root.addView(settingsBtn)
        root.addView(galleryBtn)

        setContentView(root)
        setupHandLandmarker()
        requestPermissionsIfNeeded()
    }

    override fun onResume() {
        super.onResume()
        updateStatusLabels()
        if (!GestureForegroundService.isRunning &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        ) {
            startPreviewCamera()
        }
    }

    private fun updateStatusLabels() {
        val accActive = GestureAccessibilityService.instance != null
        accessText.text = if (accActive) {
            "Accessibility holati: YOQILGAN (Zoom/Orqaga/Surish ishlaydi)"
        } else {
            "Accessibility holati: O'CHIQ (Boshqa ilovalarda zoom uchun yoqing)"
        }
        bgButton.text = if (GestureForegroundService.isRunning) {
            "Fon rejimini to'xtatish"
        } else {
            "Fon rejimini yoqish (Boshqa ilovalar ustida)"
        }
    }

    private fun toggleBackgroundService() {
        if (GestureForegroundService.isRunning) {
            stopService(Intent(this, GestureForegroundService::class.java))
            bgButton.postDelayed({
                updateStatusLabels()
                startPreviewCamera()
            }, 300)
            return
        }

        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Suzuvchi oyna ruxsatini bering", Toast.LENGTH_LONG).show()
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
            return
        }

        ProcessCameraProvider.getInstance(this).get().unbindAll()
        val svcIntent = Intent(this, GestureForegroundService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(svcIntent)
        } else {
            startService(svcIntent)
        }
        bgButton.postDelayed({ updateStatusLabels() }, 300)
    }

    private fun requestPermissionsIfNeeded() {
        val needed = mutableListOf(Manifest.permission.CAMERA)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            needed.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        val missing = needed.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) {
            startPreviewCamera()
        } else {
            permLauncher.launch(missing.toTypedArray())
        }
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

    private fun startPreviewCamera() {
        if (GestureForegroundService.isRunning) return
        val providerFuture = ProcessCameraProvider.getInstance(this)
        providerFuture.addListener({
            val cameraProvider = providerFuture.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }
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
                preview,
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

            val detected = classifier.classify(landmarks).gesture ?: return
            val action = GesturePrefs.getAction(this, detected)

            val now = System.currentTimeMillis()
            if (now - lastActionTime < 1800L) return
            lastActionTime = now

            runOnUiThread {
                statusText.text = "${detected.emoji} ${detected.titleUz} -> ${action.displayLabel()}"
                ActionExecutor.execute(this, action)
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
