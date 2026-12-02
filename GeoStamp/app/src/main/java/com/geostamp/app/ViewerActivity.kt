package com.geostamp.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Size
import android.widget.ImageView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import java.util.concurrent.Executors

class ViewerActivity : AppCompatActivity() {

    private lateinit var uri: Uri

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_viewer)
        val data = intent.data
        if (data == null) {
            finish()
            return
        }
        uri = data
        val image = findViewById<ImageView>(R.id.image)

        Executors.newSingleThreadExecutor().execute {
            try {
                val bmp = contentResolver.loadThumbnail(uri, Size(2048, 2048), null)
                runOnUiThread { image.setImageBitmap(bmp) }
            } catch (_: Exception) {
                runOnUiThread { image.setImageURI(uri) }
            }
        }

        findViewById<android.view.View>(R.id.btnShare).setOnClickListener {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(send, getString(R.string.share)))
        }
        findViewById<android.view.View>(R.id.btnDelete).setOnClickListener {
            AlertDialog.Builder(this)
                .setMessage(R.string.delete_confirm)
                .setPositiveButton(R.string.delete) { _, _ ->
                    try {
                        contentResolver.delete(uri, null, null)
                    } catch (_: Exception) {
                    }
                    finish()
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }
    }
}
