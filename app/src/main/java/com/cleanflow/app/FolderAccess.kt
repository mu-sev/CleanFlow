package com.cleanflow.app

import android.content.Context
import android.content.Intent
import android.net.Uri

private const val PREFS = "cleanflow_folder_access"
private const val KEY_TREE_URI = "selected_tree_uri"

fun persistSelectedTreeUri(context: Context, uri: Uri): Boolean {
    val resolver = context.contentResolver
    val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    val previous = prefs.getString(KEY_TREE_URI, null)?.let { runCatching { Uri.parse(it) }.getOrNull() }
    var grant = resolver.persistedUriPermissions.firstOrNull { it.uri == uri }
    if (grant?.isReadPermission != true) {
        try {
            resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        } catch (_: SecurityException) {
            try { resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            catch (_: SecurityException) { return false }
        }
        grant = resolver.persistedUriPermissions.firstOrNull { it.uri == uri }
    } else if (grant.isWritePermission != true) {
        // Ask for write access as well when the picker grant allows it; read-only remains supported.
        try { resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_WRITE_URI_PERMISSION) }
        catch (_: SecurityException) { }
        grant = resolver.persistedUriPermissions.firstOrNull { it.uri == uri }
    }
    if (grant?.isReadPermission != true) return false
    prefs.edit().putString(KEY_TREE_URI, uri.toString()).apply()
    if (previous != null && previous != uri) {
        val old = resolver.persistedUriPermissions.firstOrNull { it.uri == previous }
        if (old != null) {
            var flags = 0
            if (old.isReadPermission) flags = flags or Intent.FLAG_GRANT_READ_URI_PERMISSION
            if (old.isWritePermission) flags = flags or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            if (flags != 0) runCatching { resolver.releasePersistableUriPermission(previous, flags) }
        }
    }
    return true
}

fun restorePersistedTreeUri(context: Context): Uri? {
    val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    val saved = prefs.getString(KEY_TREE_URI, null)?.let { runCatching { Uri.parse(it) }.getOrNull() } ?: return null
    val valid = context.contentResolver.persistedUriPermissions.any { it.uri == saved && it.isReadPermission }
    if (valid) return saved
    prefs.edit().remove(KEY_TREE_URI).apply()
    return null
}
