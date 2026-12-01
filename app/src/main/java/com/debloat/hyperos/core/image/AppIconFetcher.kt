package com.debloat.hyperos.core.image

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import coil.ImageLoader
import coil.decode.DataSource
import coil.fetch.DrawableResult
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.key.Keyer
import coil.request.Options
import coil.size.pxOrElse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AppIconRequest(
    val packageName: String,
    val versionCode: Long = 0L
)

class AppIconKeyer : Keyer<AppIconRequest> {
    override fun key(data: AppIconRequest, options: Options): String {
        return "app_icon:${data.packageName}:${data.versionCode}"
    }
}

class AppIconFetcher(
    private val context: Context,
    private val data: AppIconRequest,
    private val options: Options
) : Fetcher {

    override suspend fun fetch(): FetchResult = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val drawable: Drawable = try {
            pm.getApplicationIcon(data.packageName)
        } catch (e: PackageManager.NameNotFoundException) {
            throw e
        }

        val targetWidth = options.size.width.pxOrElse { DEFAULT_ICON_SIZE_PX }.coerceAtLeast(1)
        val targetHeight = options.size.height.pxOrElse { DEFAULT_ICON_SIZE_PX }.coerceAtLeast(1)

        val bitmap = drawableToScaledBitmap(drawable, targetWidth, targetHeight)
        DrawableResult(
            drawable = BitmapDrawable(context.resources, bitmap),
            isSampled = true,
            dataSource = DataSource.DISK
        )
    }

    private fun drawableToScaledBitmap(drawable: Drawable, width: Int, height: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val src = drawable.bitmap
            if (src.width <= width && src.height <= height) {
                return src
            }
            return Bitmap.createScaledBitmap(src, width, height, true)
        }

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    class Factory(private val context: Context) : Fetcher.Factory<AppIconRequest> {
        override fun create(
            data: AppIconRequest,
            options: Options,
            imageLoader: ImageLoader
        ): Fetcher = AppIconFetcher(context.applicationContext, data, options)
    }

    companion object {
        private const val DEFAULT_ICON_SIZE_PX = 128
    }
}
