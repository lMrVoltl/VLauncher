package com.voltage.vlauncher.desktop

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object VDesktopStorage {
    private const val FILE_NAME = "vlauncher_desktop_v1.json"

    fun loadInstalledApps(context: Context): List<InstalledApp> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        return pm.queryIntentActivities(intent, 0)
            .map { info ->
                InstalledApp(
                    packageName = info.activityInfo.packageName,
                    activityName = info.activityInfo.name,
                    label = info.loadLabel(pm)?.toString() ?: info.activityInfo.packageName
                )
            }
            .distinctBy { "${it.packageName}/${it.activityName}" }
            .sortedBy { it.label.lowercase() }
    }

    fun loadAppIcon(context: Context, packageName: String): ImageBitmap? {
        return runCatching {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            val width = drawable.intrinsicWidth.coerceIn(96, 192)
            val height = drawable.intrinsicHeight.coerceIn(96, 192)
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bitmap.asImageBitmap()
        }.getOrNull()
    }

    fun launchApp(context: Context, packageName: String, activityName: String) {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            setClassName(packageName, activityName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }.onFailure {
            val fallback = context.packageManager.getLaunchIntentForPackage(packageName)
            if (fallback != null) {
                fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(fallback)
            }
        }
    }

    fun loadOrInit(context: Context, installedApps: List<InstalledApp>): DesktopState {
        val file = File(context.filesDir, FILE_NAME)
        if (file.exists()) {
            runCatching {
                val root = JSONObject(file.readText())
                val pageCount = root.optInt("pageCount", 2).coerceAtLeast(1)
                val arr = root.optJSONArray("items") ?: JSONArray()
                val items = mutableListOf<DesktopItem>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    when (obj.optString("type")) {
                        "app" -> items.add(
                            DesktopItem.AppItem(
                                id = obj.getString("id"),
                                page = obj.getInt("page"),
                                subX = obj.getInt("subX"),
                                subY = obj.getInt("subY"),
                                packageName = obj.getString("packageName"),
                                activityName = obj.getString("activityName"),
                                label = obj.getString("label")
                            )
                        )
                        "folder" -> {
                            val appsArr = obj.getJSONArray("apps")
                            val apps = mutableListOf<InstalledApp>()
                            for (j in 0 until appsArr.length()) {
                                val a = appsArr.getJSONObject(j)
                                apps.add(
                                    InstalledApp(
                                        packageName = a.getString("packageName"),
                                        activityName = a.getString("activityName"),
                                        label = a.getString("label")
                                    )
                                )
                            }
                            val size = runCatching {
                                FolderSize.valueOf(obj.optString("size", FolderSize.LARGE_2X2.name))
                            }.getOrDefault(FolderSize.LARGE_2X2)
                            items.add(
                                DesktopItem.FolderItem(
                                    id = obj.getString("id"),
                                    page = obj.getInt("page"),
                                    subX = obj.getInt("subX"),
                                    subY = obj.getInt("subY"),
                                    title = obj.optString("title", "Папка"),
                                    size = size,
                                    apps = apps
                                )
                            )
                        }
                    }
                }
                return DesktopState(pageCount = pageCount, items = items)
            }
        }

        // Первичное заполнение рабочего стола
        val initialItems = mutableListOf<DesktopItem>()
        if (installedApps.size >= 4) {
            initialItems.add(
                DesktopItem.FolderItem(
                    page = 0,
                    subX = 0,
                    subY = 0,
                    title = "Основное",
                    size = FolderSize.LARGE_2X2,
                    apps = installedApps.take(5)
                )
            )
            val rest = installedApps.drop(5).take(8)
            var idx = 0
            // Размещаем справа от папки 2x2 и ниже
            val slots = listOf(
                4 to 0, 6 to 0,
                4 to 2, 6 to 2,
                0 to 4, 2 to 4, 4 to 4, 6 to 4
            )
            for (app in rest) {
                if (idx >= slots.size) break
                val (sx, sy) = slots[idx++]
                initialItems.add(
                    DesktopItem.AppItem(
                        page = 0,
                        subX = sx,
                        subY = sy,
                        packageName = app.packageName,
                        activityName = app.activityName,
                        label = app.label
                    )
                )
            }
        } else {
            installedApps.forEachIndexed { idx, app ->
                initialItems.add(
                    DesktopItem.AppItem(
                        page = 0,
                        subX = (idx % 4) * 2,
                        subY = (idx / 4) * 2,
                        packageName = app.packageName,
                        activityName = app.activityName,
                        label = app.label
                    )
                )
            }
        }
        val state = DesktopState(pageCount = 2, items = initialItems)
        save(context, state)
        return state
    }

    fun save(context: Context, state: DesktopState) {
        runCatching {
            val root = JSONObject()
            root.put("pageCount", state.pageCount)
            val arr = JSONArray()
            for (item in state.items) {
                val obj = JSONObject()
                obj.put("id", item.id)
                obj.put("page", item.page)
                obj.put("subX", item.subX)
                obj.put("subY", item.subY)
                when (item) {
                    is DesktopItem.AppItem -> {
                        obj.put("type", "app")
                        obj.put("packageName", item.packageName)
                        obj.put("activityName", item.activityName)
                        obj.put("label", item.label)
                    }
                    is DesktopItem.FolderItem -> {
                        obj.put("type", "folder")
                        obj.put("title", item.title)
                        obj.put("size", item.size.name)
                        val appsArr = JSONArray()
                        for (a in item.apps) {
                            appsArr.put(
                                JSONObject()
                                    .put("packageName", a.packageName)
                                    .put("activityName", a.activityName)
                                    .put("label", a.label)
                            )
                        }
                        obj.put("apps", appsArr)
                    }
                }
                arr.put(obj)
            }
            root.put("items", arr)
            File(context.filesDir, FILE_NAME).writeText(root.toString())
        }
    }
}
