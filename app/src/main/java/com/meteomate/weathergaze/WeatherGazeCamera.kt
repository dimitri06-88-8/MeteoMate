package com.meteomate.weathergaze

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.SystemClock
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

private const val MODEL_URL =
    "https://storage.googleapis.com/mediapipe-models/hand_landmarker/hand_landmarker/float16/1/hand_landmarker.task"

@Composable
internal fun WeatherGazeCamera(onGaze: (Offset?) -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FRONT)) return

    val currentOnGaze by rememberUpdatedState(onGaze)
    var enabled by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        enabled = granted
        message = if (granted) null else "Разреши доступ к камере, чтобы включить слежение."
    }

    TextButton(onClick = {
        message = null
        if (enabled) {
            enabled = false
        } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            enabled = true
        } else {
            permission.launch(Manifest.permission.CAMERA)
        }
    }) {
        Text(if (enabled) "Выключить камеру" else "Следить за пальцем через камеру")
    }
    message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }

    if (enabled) {
        DisposableEffect(context, owner) {
            val main = ContextCompat.getMainExecutor(context)
            val worker = Executors.newSingleThreadExecutor()
            val active = AtomicBoolean(true)
            var provider: ProcessCameraProvider? = null
            var analysis: ImageAnalysis? = null
            var detector: HandLandmarker? = null
            message = "Готовлю распознавание руки…"

            fun reportFailure(text: String) {
                main.execute {
                    if (active.get()) {
                        enabled = false
                        message = text
                    }
                }
            }

            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_STOP) {
                    enabled = false
                    message = null
                }
            }
            owner.lifecycle.addObserver(observer)

            worker.execute {
                try {
                    detector = createHandDetector(context.applicationContext)
                    val readyDetector = checkNotNull(detector)
                    if (active.get()) {
                        val future = ProcessCameraProvider.getInstance(context)
                        future.addListener({
                            if (active.get()) {
                                try {
                                    val cameraProvider = future.get()
                                    provider = cameraProvider
                                    val stream = ImageAnalysis.Builder()
                                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                        .setResolutionSelector(
                                            ResolutionSelector.Builder().setResolutionStrategy(
                                                ResolutionStrategy(
                                                    Size(640, 480),
                                                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                                                )
                                            ).build()
                                        )
                                        .build()
                                    analysis = stream
                                    var lastFrame = 0L
                                    stream.setAnalyzer(worker) { frame ->
                                        try {
                                            val now = SystemClock.uptimeMillis()
                                            if (active.get() && now - lastFrame >= 100L) {
                                                lastFrame = now
                                                val aim = readIndexTip(frame, readyDetector, now)
                                                main.execute {
                                                    if (active.get()) {
                                                        currentOnGaze(aim)
                                                        message = if (aim == null) {
                                                            "Покажи указательный палец в кадре"
                                                        } else {
                                                            "Палец в кадре"
                                                        }
                                                    }
                                                }
                                            }
                                        } catch (_: Exception) {
                                            reportFailure("Распознавание прервалось. Включи камеру ещё раз.")
                                        } finally {
                                            frame.close()
                                        }
                                    }
                                    cameraProvider.bindToLifecycle(owner, CameraSelector.DEFAULT_FRONT_CAMERA, stream)
                                } catch (_: Exception) {
                                    reportFailure("Фронтальная камера недоступна.")
                                }
                            }
                        }, main)
                    }
                } catch (_: Exception) {
                    reportFailure("Не удалось загрузить модель руки. Проверь интернет и попробуй снова.")
                }
            }

            onDispose {
                active.set(false)
                owner.lifecycle.removeObserver(observer)
                analysis?.let { stream ->
                    stream.clearAnalyzer()
                    provider?.unbind(stream)
                }
                currentOnGaze(null)
                worker.execute { detector?.close() }
                worker.shutdown()
            }
        }
    }
}

private fun createHandDetector(context: Context): HandLandmarker {
    val modelFile = File(context.cacheDir, "weather-hand-landmarker-v1.task")
    if (!modelFile.isFile) {
        val temp = File.createTempFile("weather-hand-", ".task", context.cacheDir)
        try {
            val connection = URL(MODEL_URL).openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = 12_000
                connection.readTimeout = 15_000
                connection.inputStream.use { input -> temp.outputStream().use { input.copyTo(it) } }
                check(temp.length() > 0)
                check(temp.renameTo(modelFile) || modelFile.isFile)
            } finally {
                connection.disconnect()
            }
        } finally {
            temp.delete()
        }
    }

    try {
        modelFile.inputStream().use { input ->
            val model = input.channel.map(java.nio.channels.FileChannel.MapMode.READ_ONLY, 0, modelFile.length())
            val base = BaseOptions.builder().setModelAssetBuffer(model).build()
            val options = HandLandmarker.HandLandmarkerOptions.builder()
                .setBaseOptions(base)
                .setRunningMode(RunningMode.VIDEO)
                .setNumHands(1)
                .build()
            return HandLandmarker.createFromOptions(context, options)
        }
    } catch (error: Exception) {
        modelFile.delete()
        throw error
    }
}

private fun readIndexTip(frame: ImageProxy, detector: HandLandmarker, now: Long): Offset? {
    val original = frame.toBitmap()
    try {
        val rotation = frame.imageInfo.rotationDegrees
        val upright = if (rotation == 0) original else Bitmap.createBitmap(
            original, 0, 0, original.width, original.height,
            Matrix().apply { postRotate(rotation.toFloat()) }, true
        )
        try {
            val image = BitmapImageBuilder(upright).build()
            try {
                val tip = detector.detectForVideo(image, now).landmarks().firstOrNull()
                    ?.getOrNull(8) ?: return null
                val delta = Offset((.5f - tip.x()) * 2f, (tip.y() - .5f) * 2f)
                return delta / maxOf(1f, delta.getDistance())
            } finally {
                image.close()
            }
        } finally {
            if (upright !== original) upright.recycle()
        }
    } finally {
        original.recycle()
    }
}
