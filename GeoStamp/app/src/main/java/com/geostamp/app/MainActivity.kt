package com.geostamp.app

import android.Manifest
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.MediaStore
import android.view.View
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.exifinterface.media.ExifInterface
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs
    private lateinit var previewView: PreviewView
    private lateinit var overlay: TextView
    private lateinit var btnFlash: ImageButton
    private lateinit var shutter: View
    private lateinit var locationHelper: LocationHelper

    private var imageCapture: ImageCapture? = null
    private var lensFacing = CameraSelector.LENS_FACING_BACK
    private var flashMode = ImageCapture.FLASH_MODE_OFF

    private var address: String? = null
    private var lastGeo: Location? = null
    private var lastGeoAt = 0L
    private var geoBusy = false

    private val captureExecutor = Executors.newSingleThreadExecutor()
    private val geoExecutor = Executors.newSingleThreadExecutor()
    private val ticker = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            refreshOverlay()
            ticker.postDelayed(this, 1000)
        }
    }

    private val permLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { onPermissions() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        prefs = Prefs(this)
        previewView = findViewById(R.id.preview)
        overlay = findViewById(R.id.overlay)
        btnFlash = findViewById(R.id.btnFlash)
        shutter = findViewById(R.id.btnShutter)
        locationHelper = LocationHelper(this) { loc ->
            maybeGeocode(loc)
            refreshOverlay()
        }

        shutter.setOnClickListener { takePhoto() }
        findViewById<View>(R.id.btnGallery).setOnClickListener {
            startActivity(Intent(this, GalleryActivity::class.java))
        }
        findViewById<View>(R.id.btnSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        findViewById<View>(R.id.btnFlip).setOnClickListener {
            lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK)
                CameraSelector.LENS_FACING_FRONT else CameraSelector.LENS_FACING_BACK
            startCamera()
        }
        btnFlash.setOnClickListener {
            flashMode = if (flashMode == ImageCapture.FLASH_MODE_OFF)
                ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF
            imageCapture?.flashMode = flashMode
            btnFlash.setImageResource(
                if (flashMode == ImageCapture.FLASH_MODE_ON) R.drawable.ic_flash_on else R.drawable.ic_flash_off
            )
        }

        if (!granted(Manifest.permission.CAMERA)) {
            permLauncher.launch(
                arrayOf(
                    Manifest.permission.CAMERA,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        } else {
            startCamera()
            if (!granted(Manifest.permission.ACCESS_FINE_LOCATION)) {
                permLauncher.launch(
                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (granted(Manifest.permission.ACCESS_FINE_LOCATION) || granted(Manifest.permission.ACCESS_COARSE_LOCATION)) {
            locationHelper.start()
        }
        ticker.post(tick)
    }

    override fun onPause() {
        super.onPause()
        locationHelper.stop()
        ticker.removeCallbacks(tick)
    }

    override fun onDestroy() {
        super.onDestroy()
        captureExecutor.shutdown()
        geoExecutor.shutdown()
    }

    private fun granted(p: String) =
        ContextCompat.checkSelfPermission(this, p) == PackageManager.PERMISSION_GRANTED

    private fun onPermissions() {
        if (granted(Manifest.permission.CAMERA)) startCamera()
        else Toast.makeText(this, R.string.need_permissions, Toast.LENGTH_LONG).show()
        if (granted(Manifest.permission.ACCESS_FINE_LOCATION) || granted(Manifest.permission.ACCESS_COARSE_LOCATION)) {
            locationHelper.start()
        }
    }

    private fun startCamera() {
        val future = ProcessCameraProvider.getInstance(this)
        future.addListener({
            try {
                val provider = future.get()
                val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                val capture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .setFlashMode(flashMode)
                    .build()
                val selector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
                provider.unbindAll()
                provider.bindToLifecycle(this, selector, preview, capture)
                imageCapture = capture
            } catch (e: Exception) {
                Toast.makeText(this, "Camera error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun refreshOverlay() {
        val lines = StampText.lines(prefs, locationHelper.last, address)
        overlay.text = lines.joinToString("\n")
        overlay.visibility = if (lines.isEmpty()) View.GONE else View.VISIBLE
    }

    @Suppress("DEPRECATION")
    private fun maybeGeocode(l: Location) {
        if (!prefs.showAddress || !Geocoder.isPresent() || geoBusy) return
        val now = SystemClock.elapsedRealtime()
        val prev = lastGeo
        if (now - lastGeoAt < 15_000) return
        if (address != null && prev != null && l.distanceTo(prev) < 25f && now - lastGeoAt < 120_000) return
        geoBusy = true
        lastGeoAt = now
        geoExecutor.execute {
            val result: String? = try {
                val list: List<Address>? = Geocoder(this, Locale.getDefault()).getFromLocation(l.latitude, l.longitude, 1)
                list?.firstOrNull()?.let { a ->
                    (0..a.maxAddressLineIndex).mapNotNull { a.getAddressLine(it) }.joinToString(", ")
                }?.takeIf { it.isNotBlank() }
            } catch (_: Exception) {
                null
            }
            runOnUiThread {
                geoBusy = false
                if (result != null) {
                    address = result
                    lastGeo = l
                }
                refreshOverlay()
            }
        }
    }

    private fun takePhoto() {
        val capture = imageCapture ?: return
        shutter.isEnabled = false
        val loc = locationHelper.last
        val lines = StampText.lines(prefs, loc, address)

        capture.takePicture(captureExecutor, object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(image: ImageProxy) {
                var ok = false
                try {
                    val rotation = image.imageInfo.rotationDegrees
                    var bmp: Bitmap = image.toBitmap()
                    if (rotation != 0) {
                        val m = Matrix().apply { postRotate(rotation.toFloat()) }
                        bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
                    }
                    val stamped = Stamper.stamp(bmp, lines)
                    ok = save(stamped, loc)
                } catch (e: Throwable) {
                    ok = false
                } finally {
                    image.close()
                }
                runOnUiThread {
                    shutter.isEnabled = true
                    Toast.makeText(
                        this@MainActivity,
                        if (ok) R.string.saved else R.string.save_failed,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            override fun onError(exception: ImageCaptureException) {
                runOnUiThread {
                    shutter.isEnabled = true
                    Toast.makeText(this@MainActivity, R.string.save_failed, Toast.LENGTH_SHORT).show()
                }
            }
        })
    }

    private fun save(bmp: Bitmap, loc: Location?): Boolean {
        val name = "GeoStamp_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + ".jpg"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/GeoStamp")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
        return try {
            contentResolver.openOutputStream(uri)?.use { bmp.compress(Bitmap.CompressFormat.JPEG, 95, it) }
                ?: return false
            if (loc != null) {
                try {
                    contentResolver.openFileDescriptor(uri, "rw")?.use { pfd ->
                        val exif = ExifInterface(pfd.fileDescriptor)
                        exif.setGpsInfo(loc)
                        exif.saveAttributes()
                    }
                } catch (_: Exception) {
                    // GPS EXIF is a bonus; the stamped photo is already saved.
                }
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            contentResolver.update(uri, values, null, null)
            true
        } catch (e: Exception) {
            contentResolver.delete(uri, null, null)
            false
        }
    }
}
