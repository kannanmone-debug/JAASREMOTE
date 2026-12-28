package com.example.jaasremote.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.example.jaasremote.domain.model.WidgetType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

abstract class BaseJaasWidgetProvider(
    private val widgetType: WidgetType,
) : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope.launch {
            try {
                appWidgetIds.forEach { id ->
                    JaasWidgetHelper.updateSingleWidget(context, appWidgetManager, id, widgetType, javaClass)
                }
            } finally {
                pending.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                JaasWidgetHelper.updateSingleWidget(context, appWidgetManager, appWidgetId, widgetType, javaClass)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            JaasWidgetHelper.ACTION_SEND_COMMAND -> {
                if (!isActiveWidgetInstance(context, intent)) return
                val pending = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        JaasWidgetHelper.handleCommandBroadcast(context, intent)
                    } finally {
                        pending.finish()
                    }
                }
            }
            JaasWidgetHelper.ACTION_LAUNCH_APP -> {
                if (!isActiveWidgetInstance(context, intent)) return
                val pending = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        JaasWidgetHelper.handleLaunchAppBroadcast(context, intent)
                    } finally {
                        pending.finish()
                    }
                }
            }
            JaasWidgetHelper.ACTION_CONNECT -> {
                if (!isActiveWidgetInstance(context, intent)) return
                val pending = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        JaasWidgetHelper.handleConnectBroadcast(context, intent)
                    } finally {
                        pending.finish()
                    }
                }
            }
            JaasWidgetHelper.ACTION_TRIGGER_MACRO -> {
                if (!isActiveWidgetInstance(context, intent)) return
                val pending = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        JaasWidgetHelper.handleMacroBroadcast(context, intent)
                    } finally {
                        pending.finish()
                    }
                }
            }
            JaasWidgetHelper.ACTION_OPEN_ROUTE -> {
                val target = intent.getStringExtra(JaasWidgetHelper.EXTRA_OPEN_TARGET)
                JaasWidgetHelper.openMainAppForReconnect(context, target)
            }
            else -> super.onReceive(context, intent)
        }
    }

    private fun isActiveWidgetInstance(context: Context, intent: Intent): Boolean {
        val widgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        )
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return false
        val activeIds = AppWidgetManager.getInstance(context)
            .getAppWidgetIds(ComponentName(context, javaClass))
        return widgetId in activeIds
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val repo = JaasWidgetHelper.entryPoint(context).customizationRepository()
                appWidgetIds.forEach { id ->
                    repo.deleteWidgetConfig(id)
                    WidgetLayoutPrefs.remove(context, id)
                }
            } finally {
                pending.finish()
            }
        }
    }
}

class MiniRemoteWidgetProvider : BaseJaasWidgetProvider(WidgetType.MINI_REMOTE)
class MediaRemoteWidgetProvider : BaseJaasWidgetProvider(WidgetType.MEDIA_REMOTE)
class FavoriteAppsWidgetProvider : BaseJaasWidgetProvider(WidgetType.FAVORITE_APPS)
class QuickControlWidgetProvider : BaseJaasWidgetProvider(WidgetType.QUICK_CONTROL)
