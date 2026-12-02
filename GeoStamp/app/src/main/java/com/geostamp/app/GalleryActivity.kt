package com.geostamp.app

import android.content.ContentUris
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.util.Size
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.util.concurrent.Executors

class GalleryActivity : AppCompatActivity() {

    private val io = Executors.newFixedThreadPool(3)
    private lateinit var grid: RecyclerView
    private lateinit var empty: TextView
    private val adapter = PhotoAdapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_gallery)
        grid = findViewById(R.id.grid)
        empty = findViewById(R.id.empty)
        grid.layoutManager = GridLayoutManager(this, 3)
        grid.adapter = adapter
    }

    override fun onResume() {
        super.onResume()
        io.execute {
            val items = mutableListOf<Uri>()
            val projection = arrayOf(MediaStore.Images.Media._ID)
            contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                "${MediaStore.Images.Media.RELATIVE_PATH} LIKE ?",
                arrayOf("Pictures/GeoStamp%"),
                "${MediaStore.Images.Media.DATE_ADDED} DESC"
            )?.use { c ->
                val col = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                while (c.moveToNext()) {
                    items += ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, c.getLong(col))
                }
            }
            runOnUiThread {
                adapter.items = items
                adapter.notifyDataSetChanged()
                empty.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        io.shutdown()
    }

    private inner class PhotoAdapter : RecyclerView.Adapter<PhotoAdapter.VH>() {
        var items: List<Uri> = emptyList()

        inner class VH(val image: SquareImageView) : RecyclerView.ViewHolder(image)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val iv = SquareImageView(parent.context).apply {
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                scaleType = ImageView.ScaleType.CENTER_CROP
                setPadding(1, 1, 1, 1)
            }
            return VH(iv)
        }

        override fun getItemCount() = items.size

        override fun onBindViewHolder(holder: VH, position: Int) {
            val uri = items[position]
            holder.image.tag = uri
            holder.image.setImageBitmap(null)
            holder.image.setOnClickListener {
                startActivity(Intent(this@GalleryActivity, ViewerActivity::class.java).setData(uri))
            }
            io.execute {
                try {
                    val bmp: Bitmap = contentResolver.loadThumbnail(uri, Size(320, 320), null)
                    holder.image.post { if (holder.image.tag == uri) holder.image.setImageBitmap(bmp) }
                } catch (_: Exception) {
                }
            }
        }
    }
}
