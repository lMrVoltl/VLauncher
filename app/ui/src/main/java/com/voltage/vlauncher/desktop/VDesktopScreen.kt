package com.voltage.vlauncher.desktop

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlin.math.abs
import kotlin.math.roundToInt

private const val SUB_COLS = 8  // 4 визуальные клетки * 2 (шаг 0.5)
private const val SUB_ROWS = 12 // 6 визуальных клеток * 2 (шаг 0.5)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VDesktopScreen(
    modifier: Modifier = Modifier,
    insets: PaddingValues = PaddingValues(0.dp)
) {
    val context = LocalContext.current
    val installedApps = remember(context) { VDesktopStorage.loadInstalledApps(context) }
    var desktopState by remember(context) {
        mutableStateOf(VDesktopStorage.loadOrInit(context, installedApps))
    }
    val iconCache = remember { mutableStateMapOf<String, ImageBitmap?>() }

    fun getIcon(pkg: String): ImageBitmap? {
        return iconCache.getOrPut(pkg) { VDesktopStorage.loadAppIcon(context, pkg) }
    }

    fun updateState(newState: DesktopState) {
        desktopState = newState
        VDesktopStorage.save(context, newState)
    }

    var openedFolderId by remember { mutableStateOf<String?>(null) }
    var editingItem by remember { mutableStateOf<DesktopItem?>(null) }
    var showAddAppDialog by remember { mutableStateOf(false) }
    var isDraggingAny by remember { mutableStateOf(false) }

    val pagerState = rememberPagerState(pageCount = { desktopState.pageCount })

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(insets)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        // Компактная верхняя панель управления рабочим столом
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "VLauncher",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.35f),
                    modifier = Modifier.clickable { showAddAppDialog = true }
                ) {
                    Text(
                        text = "+ Приложение",
                        color = Color.White,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.35f),
                    modifier = Modifier.clickable {
                        updateState(desktopState.copy(pageCount = desktopState.pageCount + 1))
                    }
                ) {
                    Text(
                        text = "+ Стр.",
                        color = Color.White,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Страницы рабочего стола
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = !isDraggingAny,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { pageIndex ->
            val pageItems = desktopState.items.filter { it.page == pageIndex }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val density = LocalDensity.current
                val gridWidthPx = with(density) { maxWidth.toPx() }
                val gridHeightPx = with(density) { maxHeight.toPx() }
                val subCellW = gridWidthPx / SUB_COLS
                val subCellH = gridHeightPx / SUB_ROWS

                // Тонкая сетка-подсказка (видна только во время перетаскивания)
                if (isDraggingAny) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        for (gx in 0 until SUB_COLS step 2) {
                            for (gy in 0 until SUB_ROWS step 2) {
                                Box(
                                    modifier = Modifier
                                        .offset {
                                            IntOffset(
                                                (gx * subCellW).roundToInt(),
                                                (gy * subCellH).roundToInt()
                                            )
                                        }
                                        .size(
                                            width = with(density) { (subCellW * 2).toDp() },
                                            height = with(density) { (subCellH * 2).toDp() }
                                        )
                                        .padding(4.dp)
                                        .border(
                                            1.dp,
                                            Color.White.copy(alpha = 0.16f),
                                            RoundedCornerShape(16.dp)
                                        )
                                )
                            }
                        }
                    }
                }

                pageItems.forEach { item ->
                    var dragX by remember(item.id) { mutableFloatStateOf(0f) }
                    var dragY by remember(item.id) { mutableFloatStateOf(0f) }
                    var dragging by remember(item.id) { mutableStateOf(false) }

                    val itemWidthDp = with(density) { (item.subW * subCellW).toDp() }
                    val itemHeightDp = with(density) { (item.subH * subCellH).toDp() }
                    val baseX = item.subX * subCellW
                    val baseY = item.subY * subCellH

                    Box(
                        modifier = Modifier
                            .zIndex(if (dragging) 10f else 1f)
                            .offset {
                                IntOffset(
                                    (baseX + dragX).roundToInt(),
                                    (baseY + dragY).roundToInt()
                                )
                            }
                            .size(width = itemWidthDp, height = itemHeightDp)
                            .pointerInput(item.id, desktopState) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        dragging = true
                                        isDraggingAny = true
                                    },
                                    onDragCancel = {
                                        dragging = false
                                        isDraggingAny = false
                                        dragX = 0f
                                        dragY = 0f
                                    },
                                    onDragEnd = {
                                        val moved = abs(dragX) > 12f || abs(dragY) > 12f
                                        if (!moved) {
                                            // Долгое нажатие без перетаскивания -> меню редактирования
                                            editingItem = item
                                        } else {
                                            val maxX = (SUB_COLS - item.subW).coerceAtLeast(0)
                                            val maxY = (SUB_ROWS - item.subH).coerceAtLeast(0)
                                            val targetSubX = ((baseX + dragX) / subCellW)
                                                .roundToInt()
                                                .coerceIn(0, maxX)
                                            val targetSubY = ((baseY + dragY) / subCellH)
                                                .roundToInt()
                                                .coerceIn(0, maxY)

                                            // Проверяем наложение иконки на другую иконку или папку
                                            val dropTarget = if (item is DesktopItem.AppItem) {
                                                pageItems.firstOrNull { other ->
                                                    other.id != item.id &&
                                                        targetSubX >= other.subX &&
                                                        targetSubX < other.subX + other.subW &&
                                                        targetSubY >= other.subY &&
                                                        targetSubY < other.subY + other.subH
                                                }
                                            } else null

                                            val updatedList = when {
                                                item is DesktopItem.AppItem && dropTarget is DesktopItem.AppItem -> {
                                                    val newFolder = DesktopItem.FolderItem(
                                                        page = pageIndex,
                                                        subX = dropTarget.subX.coerceAtMost(SUB_COLS - 4),
                                                        subY = dropTarget.subY.coerceAtMost(SUB_ROWS - 4),
                                                        title = "Папка",
                                                        size = FolderSize.LARGE_2X2,
                                                        apps = listOf(
                                                            InstalledApp(dropTarget.packageName, dropTarget.activityName, dropTarget.label),
                                                            InstalledApp(item.packageName, item.activityName, item.label)
                                                        )
                                                    )
                                                    desktopState.items
                                                        .filterNot { it.id == item.id || it.id == dropTarget.id } + newFolder
                                                }
                                                item is DesktopItem.AppItem && dropTarget is DesktopItem.FolderItem -> {
                                                    val appObj = InstalledApp(item.packageName, item.activityName, item.label)
                                                    desktopState.items
                                                        .filterNot { it.id == item.id }
                                                        .map {
                                                            if (it.id == dropTarget.id && it is DesktopItem.FolderItem) {
                                                                it.copy(apps = (it.apps + appObj).distinctBy { a -> a.packageName })
                                                            } else it
                                                        }
                                                }
                                                else -> {
                                                    desktopState.items.map {
                                                        if (it.id == item.id) {
                                                            when (it) {
                                                                is DesktopItem.AppItem -> it.copy(subX = targetSubX, subY = targetSubY)
                                                                is DesktopItem.FolderItem -> it.copy(subX = targetSubX, subY = targetSubY)
                                                            }
                                                        } else it
                                                    }
                                                }
                                            }
                                            updateState(desktopState.copy(items = updatedList))
                                        }
                                        dragging = false
                                        isDraggingAny = false
                                        dragX = 0f
                                        dragY = 0f
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        dragX += dragAmount.x
                                        dragY += dragAmount.y
                                    }
                                )
                            }
                            .padding(4.dp)
                    ) {
                        when (item) {
                            is DesktopItem.AppItem -> {
                                DesktopAppTile(
                                    label = item.label,
                                    icon = getIcon(item.packageName),
                                    isDragging = dragging,
                                    onClick = {
                                        VDesktopStorage.launchApp(context, item.packageName, item.activityName)
                                    }
                                )
                            }
                            is DesktopItem.FolderItem -> {
                                HyperOSFolderTile(
                                    folder = item,
                                    isDragging = dragging,
                                    getIcon = ::getIcon,
                                    onLaunchApp = { app ->
                                        VDesktopStorage.launchApp(context, app.packageName, app.activityName)
                                    },
                                    onOpenFolder = { openedFolderId = item.id }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Индикатор страниц
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(desktopState.pageCount) { index ->
                val selected = pagerState.currentPage == index
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .height(6.dp)
                        .width(if (selected) 18.dp else 6.dp)
                        .clip(CircleShape)
                        .background(
                            if (selected) Color.White else Color.White.copy(alpha = 0.35f)
                        )
                )
            }
        }
    }

    // Диалог открытой папки
    val openedFolder = desktopState.items
        .filterIsInstance<DesktopItem.FolderItem>()
        .firstOrNull { it.id == openedFolderId }

    if (openedFolder != null) {
        AlertDialog(
            onDismissRequest = { openedFolderId = null },
            title = { Text(openedFolder.title, fontWeight = FontWeight.SemiBold) },
            text = {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.height(260.dp)
                ) {
                    items(openedFolder.apps) { app ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .combinedClickable(
                                    onClick = {
                                        openedFolderId = null
                                        VDesktopStorage.launchApp(context, app.packageName, app.activityName)
                                    },
                                    onLongClick = {
                                        val remaining = openedFolder.apps.filterNot { it.packageName == app.packageName }
                                        val updated = if (remaining.isEmpty()) {
                                            desktopState.items.filterNot { it.id == openedFolder.id }
                                        } else {
                                            desktopState.items.map {
                                                if (it.id == openedFolder.id && it is DesktopItem.FolderItem) {
                                                    it.copy(apps = remaining)
                                                } else it
                                            }
                                        }
                                        updateState(desktopState.copy(items = updated))
                                    }
                                )
                                .padding(4.dp)
                        ) {
                            val bmp = getIcon(app.packageName)
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = app.label,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = app.label,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    editingItem = openedFolder
                    openedFolderId = null
                }) {
                    Text("Размер / Настроить")
                }
            },
            dismissButton = {
                TextButton(onClick = { openedFolderId = null }) {
                    Text("Закрыть")
                }
            }
        )
    }

    // Меню долгого нажатия (размер папки HyperOS 4, перенос на страницу, удаление)
    val currentEdit = editingItem
    if (currentEdit != null) {
        var folderTitle by remember(currentEdit.id) {
            mutableStateOf((currentEdit as? DesktopItem.FolderItem)?.title ?: "")
        }

        AlertDialog(
            onDismissRequest = { editingItem = null },
            title = {
                Text(
                    when (currentEdit) {
                        is DesktopItem.AppItem -> currentEdit.label
                        is DesktopItem.FolderItem -> "Папка: ${currentEdit.title}"
                    }
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (currentEdit is DesktopItem.FolderItem) {
                        OutlinedTextField(
                            value = folderTitle,
                            onValueChange = { folderTitle = it },
                            label = { Text("Название папки") },
                            singleLine = true
                        )
                        Text("Размер папки (HyperOS 4):", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FolderSize.entries.forEach { size ->
                                val selected = currentEdit.size == size
                                if (selected) {
                                    Button(onClick = {}) { Text(size.label) }
                                } else {
                                    OutlinedButton(onClick = {
                                        val updated = desktopState.items.map {
                                            if (it.id == currentEdit.id && it is DesktopItem.FolderItem) {
                                                it.copy(
                                                    title = folderTitle.ifBlank { "Папка" },
                                                    size = size,
                                                    subX = it.subX.coerceAtMost(SUB_COLS - size.subW),
                                                    subY = it.subY.coerceAtMost(SUB_ROWS - size.subH)
                                                )
                                            } else it
                                        }
                                        updateState(desktopState.copy(items = updated))
                                        editingItem = null
                                    }) { Text(size.label) }
                                }
                            }
                        }
                    }

                    // Перенос между страницами
                    if (desktopState.pageCount > 1) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (currentEdit.page > 0) {
                                OutlinedButton(onClick = {
                                    val updated = desktopState.items.map {
                                        if (it.id == currentEdit.id) {
                                            when (it) {
                                                is DesktopItem.AppItem -> it.copy(page = it.page - 1)
                                                is DesktopItem.FolderItem -> it.copy(page = it.page - 1)
                                            }
                                        } else it
                                    }
                                    updateState(desktopState.copy(items = updated))
                                    editingItem = null
                                }) { Text("← На стр. ${currentEdit.page}") }
                            }
                            if (currentEdit.page < desktopState.pageCount - 1) {
                                OutlinedButton(onClick = {
                                    val updated = desktopState.items.map {
                                        if (it.id == currentEdit.id) {
                                            when (it) {
                                                is DesktopItem.AppItem -> it.copy(page = it.page + 1)
                                                is DesktopItem.FolderItem -> it.copy(page = it.page + 1)
                                            }
                                        } else it
                                    }
                                    updateState(desktopState.copy(items = updated))
                                    editingItem = null
                                }) { Text("На стр. ${currentEdit.page + 2} →") }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (currentEdit is DesktopItem.FolderItem) {
                    TextButton(onClick = {
                        val updated = desktopState.items.map {
                            if (it.id == currentEdit.id && it is DesktopItem.FolderItem) {
                                it.copy(title = folderTitle.ifBlank { "Папка" })
                            } else it
                        }
                        updateState(desktopState.copy(items = updated))
                        editingItem = null
                    }) { Text("Сохранить") }
                } else {
                    TextButton(onClick = { editingItem = null }) { Text("Готово") }
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    updateState(
                        desktopState.copy(
                            items = desktopState.items.filterNot { it.id == currentEdit.id }
                        )
                    )
                    editingItem = null
                }) { Text("Удалить со стола", color = MaterialTheme.colorScheme.error) }
            }
        )
    }

    // Диалог добавления приложения на текущую страницу
    if (showAddAppDialog) {
        AlertDialog(
            onDismissRequest = { showAddAppDialog = false },
            title = { Text("Добавить на страницу ${pagerState.currentPage + 1}") },
            text = {
                LazyColumn(modifier = Modifier.height(340.dp)) {
                    items(installedApps) { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val newItem = DesktopItem.AppItem(
                                        page = pagerState.currentPage,
                                        subX = 0,
                                        subY = 0,
                                        packageName = app.packageName,
                                        activityName = app.activityName,
                                        label = app.label
                                    )
                                    updateState(desktopState.copy(items = desktopState.items + newItem))
                                    showAddAppDialog = false
                                }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val bmp = getIcon(app.packageName)
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = app.label,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(app.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddAppDialog = false }) { Text("Отмена") }
            }
        )
    }
}

@Composable
private fun DesktopAppTile(
    label: String,
    icon: ImageBitmap?,
    isDragging: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(18.dp))
            .background(if (isDragging) Color.White.copy(alpha = 0.18f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Image(
                bitmap = icon,
                contentDescription = label,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
        } else {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.2f))
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun HyperOSFolderTile(
    folder: DesktopItem.FolderItem,
    isDragging: Boolean,
    getIcon: (String) -> ImageBitmap?,
    onLaunchApp: (InstalledApp) -> Unit,
    onOpenFolder: () -> Unit
) {
    val bgColor = if (isDragging) {
        Color.White.copy(alpha = 0.28f)
    } else {
        Color(0xFF141B2D).copy(alpha = 0.62f)
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(bgColor)
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                .clickable(onClick = onOpenFolder)
                .padding(8.dp)
        ) {
            when (folder.size) {
                FolderSize.SMALL_1X1 -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceEvenly
                    ) {
                        for (row in 0 until 2) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                for (col in 0 until 2) {
                                    val app = folder.apps.getOrNull(row * 2 + col)
                                    val bmp = app?.let { getIcon(it.packageName) }
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = app.label,
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                        )
                                    } else {
                                        Spacer(Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                FolderSize.WIDE_2X1 -> {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val directApps = folder.apps.take(2)
                        directApps.forEach { app ->
                            val bmp = getIcon(app.packageName)
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = app.label,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onLaunchApp(app) }
                                )
                            }
                        }
                        if (folder.apps.size > 2) {
                            MiniMoreGrid(
                                apps = folder.apps.drop(2).take(4),
                                getIcon = getIcon,
                                onClick = onOpenFolder
                            )
                        }
                    }
                }
                FolderSize.LARGE_2X2 -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            FolderBigSlot(folder.apps.getOrNull(0), getIcon, onLaunchApp)
                            FolderBigSlot(folder.apps.getOrNull(1), getIcon, onLaunchApp)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            FolderBigSlot(folder.apps.getOrNull(2), getIcon, onLaunchApp)
                            if (folder.apps.size > 4) {
                                MiniMoreGrid(
                                    apps = folder.apps.drop(3).take(4),
                                    getIcon = getIcon,
                                    onClick = onOpenFolder
                                )
                            } else {
                                FolderBigSlot(folder.apps.getOrNull(3), getIcon, onLaunchApp)
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = folder.title,
            color = Color.White,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun FolderBigSlot(
    app: InstalledApp?,
    getIcon: (String) -> ImageBitmap?,
    onLaunchApp: (InstalledApp) -> Unit
) {
    if (app == null) {
        Spacer(Modifier.size(46.dp))
        return
    }
    val bmp = getIcon(app.packageName)
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = app.label,
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(13.dp))
                .clickable { onLaunchApp(app) }
        )
    } else {
        Spacer(Modifier.size(46.dp))
    }
}

@Composable
private fun MiniMoreGrid(
    apps: List<InstalledApp>,
    getIcon: (String) -> ImageBitmap?,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(Color.White.copy(alpha = 0.12f))
            .clickable(onClick = onClick)
            .padding(4.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            for (r in 0 until 2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    for (c in 0 until 2) {
                        val app = apps.getOrNull(r * 2 + c)
                        val bmp = app?.let { getIcon(it.packageName) }
                        if (bmp != null) {
                            Image(
                                bitmap = bmp,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        } else {
                            Spacer(Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}
