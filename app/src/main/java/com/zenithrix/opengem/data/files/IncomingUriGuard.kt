package com.zenithrix.opengem.data.files

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import com.zenithrix.opengem.data.security.AppIntentKey
import com.zenithrix.opengem.i18n.L
import java.io.File

/**
 * URIs another app hands to OpenGem (share, "open with", install). OpenGem can open its own private files, so another
 * app could otherwise make it read them for it: `content://<pkg>.fileprovider/…/shared_prefs/…`,
 * `file:///data/data/<pkg>/files/home/.ssh/…`, and copy them into a mini app or open them where it can see them.
 *
 * Refused unless OpenGem itself sent the intent ([AppIntentKey.OPEN_OWN_URI]):
 *  - content:// of a provider that runs as OpenGem's user id (its own, and those of the apps that share it);
 *  - file:// anywhere but shared storage (apps targeting Android 7+ can't send file:// at all).
 */
object IncomingUriGuard {

    fun isOpenGemPrivate(context: Context, uri: Uri): Boolean = when (uri.scheme?.lowercase()) {
        "content" -> {
            val authority = uri.authority
            if (authority.isNullOrBlank()) true
            else {
                val info = runCatching {
                    @Suppress("DEPRECATION")
                    context.packageManager.resolveContentProvider(authority, PackageManager.GET_META_DATA)
                }.getOrNull()
                info != null && info.applicationInfo.uid == context.applicationInfo.uid
            }
        }
        "file" -> {
            val canon = runCatching { File(uri.path ?: "").canonicalPath }.getOrNull()
            // shared storage only, and not OpenGem's own folder there (Android/data/<pkg>, closed to other apps on 11+)
            val dirs: List<File?> = context.externalCacheDirs.orEmpty().toList() + context.getExternalFilesDirs(null).orEmpty().toList()
            val ownExternal = dirs.mapNotNull { d: File? -> runCatching { d?.parentFile?.canonicalPath }.getOrNull() }
            canon == null || SHARED.none { canon == it.trimEnd('/') || canon.startsWith(it) } ||
                ownExternal.any { canon == it || canon.startsWith("$it/") }
        }
        else -> false
    }

    private val SHARED = listOf("/storage/", "/sdcard/", "/mnt/media_rw/")

    /** Whether [uri] may be used for this [intent]: not a private one, or one OpenGem sent itself. */
    fun allowed(context: Context, intent: Intent?, uri: Uri): Boolean =
        !isOpenGemPrivate(context, uri) || AppIntentKey.isTrusted(context, intent, AppIntentKey.OPEN_OWN_URI)

    fun toastRefused(context: Context) {
        Toast.makeText(context, L.files.incomingUriGuard.antigemDoesNotOpenItsOwn, Toast.LENGTH_LONG).show()
    }

    /** Signs an explicit intent to one of OpenGem's own screens that carries one of its own files. */
    fun signOwn(context: Context, intent: Intent): Intent = AppIntentKey.sign(context, intent, AppIntentKey.OPEN_OWN_URI)

    /**
     * A chooser for OpenGem's own files without OpenGem's own screens in it: they would refuse the file (they can't
     * tell it came from OpenGem through a chooser).
     */
    fun chooser(context: Context, target: Intent, title: CharSequence?): Intent =
        Intent.createChooser(target, title).putExtra(
            Intent.EXTRA_EXCLUDE_COMPONENTS,
            arrayOf(
                ComponentName(context, "com.zenithrix.opengem.MainActivity"),
                ComponentName(context, "com.zenithrix.opengem.ui.miniapps.MiniAppShareActivity"),
                ComponentName(context, "com.zenithrix.opengem.ui.miniapps.MiniAppInstallActivity"),
            )
        )
}
