package com.dosayim.app.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ImageUtils {

    // The system picker grants access to one URI. The original remains in the gallery.
    fun copyPickedPhoto(context: Context, uri: Uri): String {
        val temp = File.createTempFile("TEMP_PICK_", ".jpg", context.cacheDir)
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                temp.outputStream().use { output -> input.copyTo(output) }
            } ?: throw IOException("Fotoğraf açılamadı")
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(temp.path, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw IOException("Geçersiz fotoğraf")
            return temp.absolutePath
        } catch (e: Exception) {
            temp.delete()
            throw e
        }
    }

    private const val IMAGE_QUALITY = 40 // Çok düşük JPEG kalitesi - maksimum sıkıştırma
    private const val MAX_IMAGE_WIDTH = 480 // iPhone Small genişlik
    private const val MAX_IMAGE_HEIGHT = 480 // iPhone Small yükseklik

    /**
     * Uygulama için resim dizinini oluşturur
     */
    fun getImageDirectory(context: Context): File {
        val imageDir = File(context.filesDir, "item_images")
        if (!imageDir.exists()) {
            imageDir.mkdirs()
        }
        return imageDir
    }

    /**
     * Geçici fotoğraf dosyası oluşturur (kamera için)
     */
    fun createTempImageFile(context: Context): File {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val storageDir = getImageDirectory(context)
        return File.createTempFile("TEMP_${timeStamp}_", ".jpg", storageDir)
    }

    /**
     * Geçici dosya için URI oluşturur
     */
    fun getTempImageUri(context: Context, file: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.provider",
            file
        )
    }

    /**
     * Resmi barkod numarası ile yeniden adlandırır ve kaydeder
     * @param tempFilePath Geçici dosya yolu
     * @param barkod Barkod numarası
     * @param urunAdi Ürün adı (opsiyonel)
     * @return Yeni dosya yolu veya null
     */
    fun saveImageWithBarcode(context: Context, tempFilePath: String, barkod: String, urunAdi: String = ""): String? {
        if (barkod.isBlank()) return null

        try {
            val tempFile = File(tempFilePath)
            if (!tempFile.exists()) return null

            // Resmi yükle ve boyutlandır
            val bitmap = loadAndResizeBitmap(tempFilePath)

            // Yeni dosya adı: BARKOD_URUNADI.jpg
            val safeUrunAdi = urunAdi.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val newFileName = if (safeUrunAdi.isNotBlank()) {
                "${barkod}_${safeUrunAdi}.jpg"
            } else {
                "${barkod}.jpg"
            }

            val imageDir = getImageDirectory(context)
            val newFile = File(imageDir, newFileName)

            // Eğer aynı isimde dosya varsa, eski dosyayı sil
            if (newFile.exists()) {
                newFile.delete()
            }

            // Resmi kaydet
            FileOutputStream(newFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, IMAGE_QUALITY, out)
            }

            // Geçici dosyayı sil (Eğer orijinal dosya değilse)
            // Not: Kopyalama işlemi için orijinal dosyayı silmemeliyiz
            // Bu fonksiyonu sadece yeni kayıt için kullanıyorsak silebiliriz
            // Ancak kopyalama için kullanıyorsak silmemeliyiz.
            // Şimdilik sadece temp dosyaları siliyoruz (TEMP_ ile başlayanlar)
            if (tempFile.name.startsWith("TEMP_")) {
                tempFile.delete()
            }

            // Bitmap'i temizle
            bitmap.recycle()

            return newFile.absolutePath

        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }

    /**
     * Katalog/numune için çekilen fotoğrafı boyutlandırıp kalıcı olarak kaydeder.
     * Dosya adı benzersiz zaman damgası ile oluşturulur.
     * @return Yeni dosya yolu veya null
     */
    fun saveCatalogImage(context: Context, tempFilePath: String): String? {
        if (tempFilePath.isBlank()) return null

        try {
            val tempFile = File(tempFilePath)
            if (!tempFile.exists()) return null

            val bitmap = loadAndResizeBitmap(tempFilePath)

            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
            val newFile = File(getImageDirectory(context), "CATALOG_${timeStamp}.jpg")

            FileOutputStream(newFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, IMAGE_QUALITY, out)
            }

            if (tempFile.name.startsWith("TEMP_")) {
                tempFile.delete()
            }

            bitmap.recycle()

            return newFile.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }

    /**
     * Mevcut bir resmi kopyalar ve yeni isimle kaydeder
     */
    fun copyImage(context: Context, sourcePath: String, newBarkod: String, urunAdi: String = ""): String? {
        if (sourcePath.isBlank() || newBarkod.isBlank() || newBarkod == "0") return null

        try {
            val sourceFile = File(sourcePath)
            if (!sourceFile.exists()) return null

            // Yeni dosya adı: BARKOD_URUNADI.jpg
            val safeUrunAdi = urunAdi.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val newFileName = if (safeUrunAdi.isNotBlank()) {
                "${newBarkod}_${safeUrunAdi}.jpg"
            } else {
                "${newBarkod}.jpg"
            }

            val imageDir = getImageDirectory(context)
            val newFile = File(imageDir, newFileName)

            // Dosyayı kopyala
            sourceFile.copyTo(newFile, overwrite = true)

            return newFile.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }

    /**
     * Resmi yükler ve boyutlandırır
     */
    private fun loadAndResizeBitmap(filePath: String): Bitmap {
        // Önce boyutları öğren
        val options = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeFile(filePath, options)

        // Ölçekleme faktörünü hesapla
        val scaleFactor = calculateInSampleSize(
            options.outWidth,
            options.outHeight,
            MAX_IMAGE_WIDTH,
            MAX_IMAGE_HEIGHT
        )

        // Resmi yükle
        val loadOptions = BitmapFactory.Options().apply {
            inSampleSize = scaleFactor
            inJustDecodeBounds = false
        }

        val decoded = BitmapFactory.decodeFile(filePath, loadOptions) ?: throw IOException("Fotoğraf okunamadı")
        // Fotoğrafı çekildiği gibi (dik) saklamak için EXIF yönünü uygula.
        // CameraX dikey fotoğrafı sensör yönünde kaydedip yönü EXIF'e yazar;
        // EXIF yok sayılırsa dikey görüntü 90° dönmüş görünür.
        val rotated = applyExifRotation(filePath, decoded)
        if (rotated !== decoded) decoded.recycle()
        return rotated
    }

    /**
     * Yapay zeka (Gemini Vision) analizi için geçici fotoğrafı okuyup,
     * en uzun kenarı [maxDim] pikseli geçmeyecek şekilde ölçekler, EXIF yönünü
     * düzeltir ve JPEG ([quality]) olarak byte dizisine kodlar.
     *
     * Not: Bu görsel yalnızca AI'ya gönderilmek içindir; diske KAYDEDİLMEZ.
     * Saklanan küçük küçük resimler (thumbnail) bu işlemden etkilenmez.
     *
     * @return JPEG byte dizisi veya hata durumunda null
     */
    fun encodeForAi(filePath: String, maxDim: Int = 768, quality: Int = 75): ByteArray? {
        if (filePath.isBlank()) return null
        val file = File(filePath)
        if (!file.exists()) return null

        var bitmap: Bitmap? = null
        var scaled: Bitmap? = null
        var rotated: Bitmap? = null
        try {
            // Hedef boyuta yakın örnekleme ile belleği koru
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(filePath, bounds)
            val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim, maxDim)
            val loadOptions = BitmapFactory.Options().apply { inSampleSize = sample }

            bitmap = BitmapFactory.decodeFile(filePath, loadOptions) ?: return null

            // En uzun kenarı maxDim ile sınırla
            val w = bitmap.width
            val h = bitmap.height
            val longest = maxOf(w, h)
            scaled = if (longest > maxDim) {
                val ratio = maxDim.toFloat() / longest
                Bitmap.createScaledBitmap(bitmap, (w * ratio).toInt(), (h * ratio).toInt(), true)
            } else {
                bitmap
            }

            // EXIF yönünü düzelt (etiket/model yazısının doğru yönde okunması için)
            rotated = applyExifRotation(filePath, scaled)

            val output = java.io.ByteArrayOutputStream()
            rotated.compress(Bitmap.CompressFormat.JPEG, quality, output)
            return output.toByteArray()
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        } finally {
            // Üretilen ara bitmap'leri temizle (orijinal 'bitmap' ile aynı olanları iki kez recycle etme)
            if (rotated != null && rotated != scaled && rotated != bitmap) rotated.recycle()
            if (scaled != null && scaled != bitmap) scaled.recycle()
            bitmap?.recycle()
        }
    }

    /**
     * EXIF yön bilgisine göre bitmap'i döndürür. Yön yoksa aynı bitmap döner.
     */
    private fun applyExifRotation(filePath: String, source: Bitmap): Bitmap {
        return try {
            val exif = android.media.ExifInterface(filePath)
            val orientation = exif.getAttributeInt(
                android.media.ExifInterface.TAG_ORIENTATION,
                android.media.ExifInterface.ORIENTATION_NORMAL
            )
            val degrees = when (orientation) {
                android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
            if (degrees == 0f) {
                source
            } else {
                val matrix = android.graphics.Matrix().apply { postRotate(degrees) }
                Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
            }
        } catch (e: Exception) {
            source
        }
    }

    /**
     * Ölçekleme faktörünü hesaplar
     */
    private fun calculateInSampleSize(
        width: Int,
        height: Int,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        var inSampleSize = 1

        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2

            while ((halfHeight / inSampleSize) >= reqHeight ||
                (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }

        return inSampleSize
    }

    /**
     * Dosyadan Bitmap yükler (önizleme için)
     */
    fun loadBitmapFromFile(filePath: String): Bitmap? {
        return try {
            if (File(filePath).exists()) {
                BitmapFactory.decodeFile(filePath)
            } else {
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Resim dosyasını siler
     */
    fun deleteImage(filePath: String): Boolean {
        return try {
            val file = File(filePath)
            if (file.exists()) {
                file.delete()
            } else {
                false
            }
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * Tüm kullanılmayan geçici dosyaları temizler
     */
    fun cleanupTempFiles(context: Context) {
        try {
            val imageDir = getImageDirectory(context)
            imageDir.listFiles()?.forEach { file ->
                if (file.name.startsWith("TEMP_")) {
                    file.delete()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
