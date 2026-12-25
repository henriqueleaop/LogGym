package com.loggym.data.backup

import android.content.ContentResolver
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest

/** O modo precisa truncar: sem isso, sobraria no fim um pedaço do arquivo anterior quando o novo for menor. */
internal fun ContentResolver.openForReplacement(uri: Uri): ParcelFileDescriptor =
    (try { openFileDescriptor(uri, "wt") }
    catch (_: IllegalArgumentException) { openFileDescriptor(uri, "rwt") }
    catch (_: UnsupportedOperationException) { openFileDescriptor(uri, "rwt") })
        ?: throw IOException("O destino não abriu o arquivo")

internal fun InputStream.sha256(): String {
    val digest = MessageDigest.getInstance("SHA-256")
    val buffer = ByteArray(8192)
    while (true) { val n = read(buffer); if (n < 0) break; digest.update(buffer, 0, n) }
    return digest.digest().joinToString("") { "%02x".format(it) }
}
