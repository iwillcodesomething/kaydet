package io.github.iwillcodesomething.kaydet

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import android.os.Build

/**
 * Paylaşım menüsünün en üstünde "İndirilenler'e kaydet" kısayolunu yayımlar.
 * Android bu satırı kullanım sıklığına göre sıralar; her kaydetmede kullanım bildirilir.
 */
object DirectShare {
    const val SHORTCUT_ID = "save_to_downloads"
    private const val CATEGORY = "io.github.iwillcodesomething.kaydet.category.SAVE_TARGET"

    fun publish(context: Context) {
        try {
            val sm = context.getSystemService(ShortcutManager::class.java) ?: return
            val shortcut = ShortcutInfo.Builder(context, SHORTCUT_ID)
                .setShortLabel(context.getString(R.string.direct_share_short))
                .setLongLabel(context.getString(R.string.direct_share_long))
                .setIcon(Icon.createWithResource(context, R.mipmap.ic_launcher))
                .setCategories(setOf(CATEGORY))
                .setLongLived(true)
                .setRank(0)
                // Kısayola doğrudan dokunulursa (ana ekranda) uygulama ekranı açılsın.
                .setIntent(Intent(Intent.ACTION_MAIN, null, context, MainActivity::class.java))
                .build()
            if (Build.VERSION.SDK_INT >= 30) {
                // Hem ekler/günceller hem de kullanım sinyali verir.
                sm.pushDynamicShortcut(shortcut)
            } else {
                if (sm.dynamicShortcuts.none { it.id == SHORTCUT_ID }) {
                    sm.addDynamicShortcuts(listOf(shortcut))
                }
                sm.reportShortcutUsed(SHORTCUT_ID)
            }
        } catch (_: Exception) {
            // Kısayol yayımlanamasa da kaydetme çalışmaya devam eder.
        }
    }
}
