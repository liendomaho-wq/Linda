package com.linda.assistant.core

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.camera2.CameraManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.provider.AlarmClock
import com.linda.assistant.data.LindaMemoryDb
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DeviceActions(
    private val context: Context,
    private val memoryDb: LindaMemoryDb
) {
    fun execute(name: String, args: JSONObject): String {
        return when (name) {
            "open_app" -> openApp(args.optString("app_name"))
            "set_alarm" -> setAlarm(
                args.optInt("hour", 7),
                args.optInt("minute", 0),
                args.optString("label", "Alarma de Linda")
            )
            "set_timer" -> setTimer(
                args.optInt("seconds", 60),
                args.optString("label", "Temporizador")
            )
            "toggle_flashlight" -> toggleFlashlight(args.optBoolean("enabled", true))
            "get_device_status" -> getDeviceStatus()
            "save_memory" -> {
                val cat = args.optString("category", "perfil")
                val key = args.optString("key", "dato")
                val value = args.optString("value", "")
                memoryDb.saveMemory(cat, key, value)
                "Guardado en memoria ($cat): $key = $value"
            }
            "recall_memory" -> {
                val query = args.optString("query", "")
                val cat = args.optString("category", "").ifBlank { null }
                memoryDb.recallMemory(query, cat)
            }
            "create_note" -> {
                val title = args.optString("title", "Nota")
                val content = args.optString("content", "")
                memoryDb.createNote(title, content)
                "Nota '$title' guardada correctamente."
            }
            else -> "Acción '$name' aún no implementada en V1."
        }
    }

    private fun openApp(appName: String): String {
        val pm = context.packageManager
        val directIntent = pm.getLaunchIntentForPackage(appName)
        if (directIntent != null) {
            directIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(directIntent)
            return "Abriendo $appName."
        }

        val query = appName.lowercase(Locale.ROOT)
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.queryIntentActivities(launcherIntent, 0)
        val match = apps.firstOrNull {
            it.loadLabel(pm).toString().lowercase(Locale.ROOT).contains(query) ||
                it.activityInfo.packageName.lowercase(Locale.ROOT).contains(query)
        }
        return if (match != null) {
            val intent = pm.getLaunchIntentForPackage(match.activityInfo.packageName)
            intent?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (intent != null) {
                context.startActivity(intent)
                "Abriendo ${match.loadLabel(pm)}."
            } else {
                "No pude iniciar ${match.loadLabel(pm)}."
            }
        } else {
            "No encontré la aplicación '$appName' instalada."
        }
    }

    private fun setAlarm(hour: Int, minute: Int, label: String): String {
        return try {
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
                putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
                putExtra(AlarmClock.EXTRA_MESSAGE, label)
                putExtra(AlarmClock.EXTRA_SKIP_UI, true)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            String.format(Locale.ROOT, "Alarma programada para las %02d:%02d (%s).", hour, minute, label)
        } catch (e: Exception) {
            "No pude programar la alarma: ${e.message}"
        }
    }

    private fun setTimer(seconds: Int, label: String): String {
        return try {
            val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
                putExtra(AlarmClock.EXTRA_LENGTH, seconds.coerceAtLeast(1))
                putExtra(AlarmClock.EXTRA_MESSAGE, label)
                putExtra(AlarmClock.EXTRA_SKIP_UI, true)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            "Temporizador iniciado por $seconds segundos ($label)."
        } catch (e: Exception) {
            "No pude iniciar el temporizador: ${e.message}"
        }
    }

    private fun toggleFlashlight(enabled: Boolean): String {
        return try {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = cm.cameraIdList.firstOrNull() ?: return "Este dispositivo no reporta flash disponible."
            cm.setTorchMode(cameraId, enabled)
            if (enabled) "Linterna encendida." else "Linterna apagada."
        } catch (e: Exception) {
            "No pude controlar la linterna. Revisa el permiso de cámara."
        }
    }

    private fun getDeviceStatus(): String {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) (level * 100 / scale) else -1
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val net = cm.activeNetwork
        val caps = cm.getNetworkCapabilities(net)
        val networkLabel = when {
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true -> "Wi-Fi"
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true -> "Datos móviles"
            else -> "Sin conexión"
        }

        val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        return "Hora: $time | Batería: ${batteryPct}% (${if (charging) "cargando" else "descargando"}) | Red: $networkLabel"
    }
}
