package com.aistudio.peelwall.rkvtzp.widgets

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Bundle
import com.aistudio.peelwall.rkvtzp.data.AppWidgetProviderItem
import com.aistudio.peelwall.rkvtzp.data.InstalledAppItem

class WidgetHostBridge(private val context: Context) {

    companion object {
        const val HOST_ID = 1042
    }

    private val appContext = context.applicationContext
    val appWidgetManager: AppWidgetManager? = runCatching {
        AppWidgetManager.getInstance(appContext)
    }.getOrNull()

    val appWidgetHost: AppWidgetHost = AppWidgetHost(appContext, HOST_ID)

    fun startListening() {
        runCatching { appWidgetHost.startListening() }
    }

    fun stopListening() {
        runCatching { appWidgetHost.stopListening() }
    }

    fun allocateId(): Int? = runCatching { appWidgetHost.allocateAppWidgetId() }.getOrNull()

    fun deleteId(appWidgetId: Int) {
        runCatching { appWidgetHost.deleteAppWidgetId(appWidgetId) }
    }

    fun queryInstalledProviders(): List<AppWidgetProviderItem> {
        val manager = appWidgetManager ?: return emptyList()
        val pm = appContext.packageManager
        val density = appContext.resources.displayMetrics.density.coerceAtLeast(1f)
        return runCatching {
            manager.installedProviders
                .mapNotNull { info ->
                    val component = info.provider ?: return@mapNotNull null
                    val widgetLabel = runCatching { info.loadLabel(pm) }.getOrNull()?.toString()
                        ?.takeIf { it.isNotBlank() } ?: component.shortClassName
                    val appLabel = runCatching {
                        val appInfo = pm.getApplicationInfo(
                            component.packageName,
                            PackageManager.ApplicationInfoFlags.of(0)
                        )
                        pm.getApplicationLabel(appInfo).toString()
                    }.getOrDefault(component.packageName)
                    AppWidgetProviderItem(
                        providerComponent = component.flattenToString(),
                        label = widgetLabel,
                        appName = appLabel,
                        minWidthDp = (info.minWidth / density).toInt().coerceIn(130, 300),
                        minHeightDp = (info.minHeight / density).toInt().coerceIn(90, 240),
                        packageName = component.packageName,
                        className = component.className
                    )
                }
                .sortedWith(compareBy({ it.appName.lowercase() }, { it.label.lowercase() }))
        }.getOrDefault(emptyList())
    }

    fun queryLaunchableApps(): List<InstalledAppItem> {
        val pm = appContext.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        return runCatching {
            pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0))
                .mapNotNull { resolve ->
                    val pkg = resolve.activityInfo?.packageName ?: return@mapNotNull null
                    if (pkg == appContext.packageName) return@mapNotNull null
                    val label = resolve.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: pkg
                    InstalledAppItem(packageName = pkg, label = label)
                }
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase() }
        }.getOrDefault(emptyList())
    }

    fun loadAppIcon(packageName: String): Drawable? {
        return runCatching {
            appContext.packageManager.getApplicationIcon(packageName)
        }.getOrNull()
    }

    fun launchApp(packageName: String): Boolean {
        val launchIntent = appContext.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            appContext.startActivity(launchIntent)
            true
        }.getOrDefault(false)
    }

    fun getBoundProviderInfo(appWidgetId: Int): AppWidgetProviderInfo? {
        return runCatching { appWidgetManager?.getAppWidgetInfo(appWidgetId) }.getOrNull()
    }

    fun tryBindSilently(appWidgetId: Int, provider: ComponentName): Boolean {
        val manager = appWidgetManager ?: return false
        return runCatching {
            manager.bindAppWidgetIdIfAllowed(appWidgetId, provider)
        }.getOrDefault(false)
    }

    fun createBindIntent(appWidgetId: Int, provider: ComponentName): Intent {
        return Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider)
        }
    }

    fun createConfigureIntent(appWidgetId: Int, providerInfo: AppWidgetProviderInfo): Intent? {
        val configure = providerInfo.configure ?: return null
        return Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
            component = configure
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
    }

    fun createHostView(appWidgetId: Int, widthDp: Int, heightDp: Int): AppWidgetHostView? {
        val info = getBoundProviderInfo(appWidgetId) ?: return null
        return runCatching {
            appWidgetHost.createView(context, appWidgetId, info).apply {
                setAppWidget(appWidgetId, info)
                updateAppWidgetSize(
                    Bundle(),
                    widthDp.coerceAtLeast(80),
                    heightDp.coerceAtLeast(60),
                    widthDp.coerceAtLeast(80),
                    heightDp.coerceAtLeast(60)
                )
            }
        }.getOrNull()
    }

    fun systemWidgetCornerRadiusDp(): Float {
        return runCatching {
            val px = appContext.resources.getDimension(android.R.dimen.system_app_widget_background_radius)
            val density = appContext.resources.displayMetrics.density.coerceAtLeast(1f)
            (px / density).coerceIn(14f, 32f)
        }.getOrDefault(24f)
    }
}
