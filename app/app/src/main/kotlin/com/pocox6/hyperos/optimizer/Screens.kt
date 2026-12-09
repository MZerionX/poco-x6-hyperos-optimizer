package com.pocox6.hyperos.optimizer

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.icon.extended.Search
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.preference.WindowDropdownPreference
import top.yukonga.miuix.kmp.theme.LocalDismissState
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

@Composable
fun StatusChipsHeader(status: AppStatus) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatusChip(
                text = if (status.hasRoot) "Root: активен" else "Root: нет доступа",
                ok = status.hasRoot,
                neutral = false,
            )
            StatusChip(
                text = if (status.hasModule) "Модуль: ${status.moduleVersion}" else "Модуль: не активен",
                ok = status.hasModule,
                neutral = !status.hasModule,
            )
        }
        if (!status.hasRoot) {
            Spacer(modifier = Modifier.height(10.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.defaultColors(
                    color = MiuixTheme.colorScheme.errorContainer,
                ),
            ) {
                Text(
                    text = "Выдайте Root-доступ (Magisk / KernelSU / APatch) приложению Poco X6 Optimizer, чтобы управлять твиками и очисткой.",
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(14.dp),
                )
            }
        } else if (!status.hasModule) {
            Spacer(modifier = Modifier.height(10.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.defaultColors(
                    color = MiuixTheme.colorScheme.secondaryContainer,
                ),
            ) {
                Text(
                    text = "Модуль не активен: установите poco-x6-hyperos3-smooth-v2.0.zip в Magisk для автоприменения всех параметров при загрузке.",
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(14.dp),
                )
            }
        }
    }
}

@Composable
private fun StatusChip(text: String, ok: Boolean, neutral: Boolean) {
    val bg = when {
        ok -> Color(0xFF1F9D55).copy(alpha = 0.14f)
        neutral -> MiuixTheme.colorScheme.secondaryContainer
        else -> MiuixTheme.colorScheme.errorContainer
    }
    val fg = when {
        ok -> Color(0xFF28CD41)
        neutral -> MiuixTheme.colorScheme.onSecondaryContainer
        else -> MiuixTheme.colorScheme.error
    }
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(fg),
        )
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            maxLines = 1,
        )
    }
}

@Composable
fun TweaksScreen(
    contentPadding: PaddingValues,
    status: AppStatus,
    cfg: TweaksConfig,
    onCfgChange: (TweaksConfig) -> Unit,
    onApplyPreset: (String) -> Unit,
) {
    val govItems = remember(status.availGovs) {
        listOf("stock" to "Сток (авто)") + status.availGovs.map { it to it }
    }
    val govLabels = govItems.map { it.second }
    val govIdx = govItems.indexOfFirst { it.first == cfg.cpuGovernor }.coerceAtLeast(0)

    val hwuiLabels = Catalog.hwuiOptions.map { it.second }
    val hwuiIdx = Catalog.hwuiOptions.indexOfFirst { it.first == cfg.hwuiRenderer }.coerceAtLeast(0)

    val animLabels = Catalog.animScaleOptions.map { it.second }
    val animIdx = Catalog.animScaleOptions.indexOfFirst { it.first == cfg.animationScale }.coerceAtLeast(0)

    val uiLabels = Catalog.uiLevelOptions.map { it.second }
    val uiIdx = Catalog.uiLevelOptions.indexOfFirst { it.first == cfg.uiRenderLevel }.coerceAtLeast(0)

    val phantomLabels = Catalog.phantomOptions.map { it.second }
    val phantomIdx = Catalog.phantomOptions.indexOfFirst { it.first == cfg.phantomProcessLimit }.coerceAtLeast(0)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 4.dp,
            bottom = contentPadding.calculateBottomPadding() + 84.dp,
        ),
    ) {
        item { StatusChipsHeader(status) }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    InfoCol("Модель", "${status.device} • Android ${status.androidVersion}")
                    InfoCol("CPU Governor", status.currentGov, alignEnd = true)
                }
            }
        }

        item {
            SmallTitle(text = "Быстрые пресеты")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(
                    text = "Макс. FPS",
                    onClick = { onApplyPreset("max") },
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    text = "Плавность",
                    onClick = { onApplyPreset("balanced") },
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    text = "Сток",
                    onClick = { onApplyPreset("stock") },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            SmallTitle(text = "Процессор, GPU и плавность")
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
            ) {
                WindowDropdownPreference(
                    title = "CPU Governor",
                    summary = Catalog.govDescs[cfg.cpuGovernor] ?: "Активный планировщик: ${cfg.cpuGovernor}",
                    items = govLabels,
                    selectedIndex = govIdx,
                    onSelectedIndexChange = { idx ->
                        onCfgChange(cfg.copy(cpuGovernor = govItems[idx].first))
                    },
                )
                SwitchPreference(
                    title = "Приоритет отрисовки и отклик тача",
                    summary = "uclamp.min=15, latency_sensitive и ускоренный опрос сенсора",
                    checked = cfg.uiThreadBoost,
                    onCheckedChange = { onCfgChange(cfg.copy(uiThreadBoost = it)) },
                )
                SwitchPreference(
                    title = "Мгновенный отклик CPU (WALT / Schedutil)",
                    summary = "hispeed_freq ~70% + up_rate_limit_us=0 для резкого старта при касании",
                    checked = cfg.fastCpuResponse,
                    onCheckedChange = { onCfgChange(cfg.copy(fastCpuResponse = it)) },
                )
                SwitchPreference(
                    title = "Минимальный порог GPU Adreno",
                    summary = "Не сбрасывает GPU в глубокий сон при скролле + adrenoboost",
                    checked = cfg.gpuBoostFloor,
                    onCheckedChange = { onCfgChange(cfg.copy(gpuBoostFloor = it)) },
                )
                SwitchPreference(
                    title = "SurfaceFlinger, ADPF и скролл",
                    summary = "ADPF CPU Hint, Threaded RenderEngine, 240 Гц тач (нужна перезагрузка)",
                    checked = cfg.smoothScrollRender,
                    onCheckedChange = { onCfgChange(cfg.copy(smoothScrollRender = it)) },
                )
                WindowDropdownPreference(
                    title = "Графический движок HWUI",
                    summary = "SkiaGL (стабильно) или SkiaVK (Vulkan, отклик на Adreno 710)",
                    items = hwuiLabels,
                    selectedIndex = hwuiIdx,
                    onSelectedIndexChange = { idx ->
                        onCfgChange(cfg.copy(hwuiRenderer = Catalog.hwuiOptions[idx].first))
                    },
                )
                WindowDropdownPreference(
                    title = "Масштаб системных анимаций",
                    summary = "0.25x–0.45x для резкости, 0.75x–0.85x для мягкости",
                    items = animLabels,
                    selectedIndex = animIdx,
                    onSelectedIndexChange = { idx ->
                        onCfgChange(cfg.copy(animationScale = Catalog.animScaleOptions[idx].first))
                    },
                )
            }
        }

        item {
            SmallTitle(text = "Экран 120 Гц и эффекты")
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
            ) {
                SwitchPreference(
                    title = "Отключить размытие окон",
                    summary = "Разгружает GPU в шторке и меню, повышает стабильность FPS",
                    checked = cfg.disableWindowBlurs,
                    onCheckedChange = { onCfgChange(cfg.copy(disableWindowBlurs = it)) },
                )
                WindowDropdownPreference(
                    title = "Уровень эффектов оболочки",
                    summary = "deviceLevelList: «Баланс» для плавности, «Лёгкий» для макс. FPS",
                    items = uiLabels,
                    selectedIndex = uiIdx,
                    onSelectedIndexChange = { idx ->
                        onCfgChange(cfg.copy(uiRenderLevel = Catalog.uiLevelOptions[idx].first))
                    },
                )
                SwitchPreference(
                    title = "Стабильные 120 Гц в приложениях",
                    summary = "Отключает программный сброс герцовки (is_smart_fps=0)",
                    checked = cfg.enable120HzTweak,
                    onCheckedChange = { onCfgChange(cfg.copy(enable120HzTweak = it)) },
                )
                SwitchPreference(
                    title = "120 Гц на статичном экране",
                    summary = "Убирает переключения 60↔120 при чтении, но расходует батарею",
                    checked = cfg.forceMin120Hz,
                    onCheckedChange = { onCfgChange(cfg.copy(forceMin120Hz = it)) },
                )
                SwitchPreference(
                    title = "Обход лимита 60 Гц (PowerKeeper) • По желанию",
                    summary = "Отключает PowerStateMachineService без удаления пакета; фиксирует 120 Гц в Telegram/играх",
                    checked = cfg.bypassPowerkeeper60Hz,
                    onCheckedChange = { onCfgChange(cfg.copy(bypassPowerkeeper60Hz = it)) },
                )
            }
        }

        item {
            SmallTitle(text = "Память и фоновое обслуживание")
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
            ) {
                WindowDropdownPreference(
                    title = "Лимит фантомных процессов",
                    summary = "Снижает закрытие фоновых приложений в HyperOS",
                    items = phantomLabels,
                    selectedIndex = phantomIdx,
                    onSelectedIndexChange = { idx ->
                        onCfgChange(cfg.copy(phantomProcessLimit = Catalog.phantomOptions[idx].first))
                    },
                )
                SwitchPreference(
                    title = "Оптимизация ZRAM, MGLRU и UFS 2.2",
                    summary = "swappiness=60, MGLRU y, read_ahead_kb=128 для накопителя",
                    checked = cfg.tuneVmAndIo,
                    onCheckedChange = { onCfgChange(cfg.copy(tuneVmAndIo = it)) },
                )
                SwitchPreference(
                    title = "Авто-компиляция UI (ART speed)",
                    summary = "Компилирует SystemUI, POCO Launcher, плагин и обои после обновлений",
                    checked = cfg.autoArtCompile,
                    onCheckedChange = { onCfgChange(cfg.copy(autoArtCompile = it)) },
                )
                SwitchPreference(
                    title = "Автоматический fstrim раз в 3 дня",
                    summary = "Поддерживает скорость записи флеш-памяти UFS 2.2",
                    checked = cfg.autoFstrim,
                    onCheckedChange = { onCfgChange(cfg.copy(autoFstrim = it)) },
                )
                SwitchPreference(
                    title = "Авто-отключение базовой рекламы",
                    summary = "analytics, msa, glgm (daemon и PowerKeeper не затрагивает)",
                    checked = cfg.debloatTelemetry,
                    onCheckedChange = { onCfgChange(cfg.copy(debloatTelemetry = it)) },
                )
            }
        }
    }
}

@Composable
private fun InfoCol(label: String, value: String, alignEnd: Boolean = false) {
    Column(horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        Text(
            text = value,
            style = MiuixTheme.textStyles.body1,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun LauncherScreen(
    contentPadding: PaddingValues,
    status: AppStatus,
    cfg: TweaksConfig,
    busy: Boolean,
    onCfgChange: (TweaksConfig) -> Unit,
    onOptimizeLauncherNow: () -> Unit,
) {
    val homeLabels = Catalog.homeAnimOptions.map { it.second }
    val homeIdx = Catalog.homeAnimOptions.indexOfFirst { it.first == cfg.homeAnimRate }.coerceAtLeast(0)

    val recentsLabels = Catalog.recentsStyleOptions.map { it.second }
    val recentsIdx = Catalog.recentsStyleOptions.indexOfFirst { it.first == cfg.recentsStyle }.coerceAtLeast(0)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 4.dp,
            bottom = contentPadding.calculateBottomPadding() + 84.dp,
        ),
    ) {
        item { StatusChipsHeader(status) }

        item {
            SmallTitle(text = "POCO Launcher и «Недавние»")
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
            ) {
                SwitchPreference(
                    title = "Оптимизация POCO Launcher",
                    summary = "Закрепление в ОЗУ, обход Doze, 3 потока аниматора и AOT speed для UI/обоев",
                    checked = cfg.optimizePocoLauncher,
                    onCheckedChange = { onCfgChange(cfg.copy(optimizePocoLauncher = it)) },
                )
                WindowDropdownPreference(
                    title = "Анимации рабочего стола HyperOS",
                    summary = "Кривая скорости открытия и сворачивания папок и приложений",
                    items = homeLabels,
                    selectedIndex = homeIdx,
                    onSelectedIndexChange = { idx ->
                        onCfgChange(cfg.copy(homeAnimRate = Catalog.homeAnimOptions[idx].first))
                    },
                )
                WindowDropdownPreference(
                    title = "Стиль меню «Недавние»",
                    summary = "Горизонтальная лента обычно отзывчивее вертикальной сетки",
                    items = recentsLabels,
                    selectedIndex = recentsIdx,
                    onSelectedIndexChange = { idx ->
                        onCfgChange(cfg.copy(recentsStyle = Catalog.recentsStyleOptions[idx].first))
                    },
                )
            }
        }

        item {
            SmallTitle(text = "Обслуживание рабочего стола")
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Очищает кэш иконок/шейдеров POCO Launcher, компилирует рабочий стол, плагин SystemUI и живые обои в ART speed, затем перезапускает рабочий стол.",
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    TextButton(
                        text = if (busy) "Оптимизация лаунчера..." else "Ускорить и перезапустить лаунчер",
                        onClick = onOptimizeLauncherNow,
                        enabled = !busy && status.hasRoot,
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
fun DebloatScreen(
    contentPadding: PaddingValues,
    status: AppStatus,
    busy: Boolean,
    onRemoveSafeAndGames: () -> Unit,
    onRestoreAll: () -> Unit,
    onTogglePackage: (String, Boolean) -> Unit,
    onDeletePangu: (String) -> Unit,
    onUninstallDataApp: (String) -> Unit,
    onCleanPromoDirs: () -> Unit,
) {
    var selectedTab by remember { mutableStateOf(0) }
    var search by remember { mutableStateOf("") }
    var pendingConfirmPkg by remember { mutableStateOf<Pair<String, String>?>(null) }

    val categories = BloatCategory.entries
    val activeCategory = categories[selectedTab]
    val q = search.trim().lowercase()

    val filteredCatalog = remember(selectedTab, q, status.activePackages, status.disabledPackages, status.removedPackages) {
        if (activeCategory == BloatCategory.USER) emptyList()
        else Catalog.bloatCatalog.filter {
            it.category == activeCategory &&
                (q.isBlank() || it.name.lowercase().contains(q) || it.pkg.lowercase().contains(q))
        }
    }

    val filteredPangu = remember(selectedTab, q, status.panguItems) {
        if (activeCategory != BloatCategory.USER) emptyList()
        else status.panguItems.filter { q.isBlank() || it.pkg.lowercase().contains(q) || it.path.lowercase().contains(q) }
    }

    val filteredDataApps = remember(selectedTab, q, status.dataAppItems) {
        if (activeCategory != BloatCategory.USER) emptyList()
        else status.dataAppItems.filter { q.isBlank() || it.pkg.lowercase().contains(q) || it.path.lowercase().contains(q) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 4.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
        ),
    ) {
        item { StatusChipsHeader(status) }

        item {
            SmallTitle(text = "Быстрая очистка")
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Отключает телеметрию (без daemon) и предустановленные игры обратимо для пользователя. PowerKeeper, Безопасность, Лаунчер и GMS защищены.",
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    TextButton(
                        text = "Удалить безопасный хлам + промо-игры",
                        onClick = onRemoveSafeAndGames,
                        enabled = !busy && status.hasRoot,
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        text = "Восстановить удалённые системные пакеты",
                        onClick = onRestoreAll,
                        enabled = !busy && status.hasRoot,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(12.dp))
            TabRow(
                tabs = categories.map { it.label },
                selectedTabIndex = selectedTab,
                onTabSelected = { selectedTab = it },
                modifier = Modifier.padding(horizontal = 12.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            TextField(
                value = search,
                onValueChange = { search = it },
                label = "Поиск пакета или названия...",
                useLabelAsPlaceholder = true,
                leadingIcon = {
                    Icon(
                        imageVector = MiuixIcons.Search,
                        contentDescription = null,
                        modifier = Modifier.padding(start = 12.dp),
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (activeCategory != BloatCategory.USER) {
            if (filteredCatalog.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                    ) {
                        Text(
                            text = "Ничего не найдено.",
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            } else {
                items(filteredCatalog, key = { it.pkg }) { item ->
                    val isActive = item.pkg in status.activePackages
                    val isDisabled = item.pkg in status.disabledPackages
                    val isRemoved = !isActive && (item.pkg in status.removedPackages || isDisabled)
                    val isProtected = item.pkg in Catalog.protectedPackages
                    val statusTag = when {
                        isActive -> if (item.care) "Установлен • Осторожно" else "Установлен"
                        isRemoved -> "Удалён"
                        else -> "Нет в прошивке"
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.name,
                                    style = MiuixTheme.textStyles.body1,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "${item.desc} • $statusTag",
                                    style = MiuixTheme.textStyles.body2,
                                    color = if (item.care) MiuixTheme.colorScheme.error else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                                Text(
                                    text = item.pkg,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            if (isProtected) {
                                Text(
                                    text = "Защищён",
                                    fontSize = 12.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            } else if (isActive || isRemoved) {
                                val restore = isRemoved
                                TextButton(
                                    text = if (restore) "Вернуть" else "Удалить",
                                    onClick = { onTogglePackage(item.pkg, restore) },
                                    enabled = !busy && status.hasRoot,
                                    colors = if (restore) {
                                        ButtonDefaults.textButtonColorsPrimary()
                                    } else {
                                        ButtonDefaults.textButtonColors(
                                            color = MiuixTheme.colorScheme.errorContainer,
                                            textColor = MiuixTheme.colorScheme.error,
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            }
        } else {
            item { SmallTitle(text = "Раздел /pangu и промо-APK") }
            if (filteredPangu.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                    ) {
                        Text(
                            text = "Промо-APK в /pangu не обнаружены.",
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            } else {
                items(filteredPangu, key = { it.path }) { item ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.pkg, fontWeight = FontWeight.SemiBold)
                                Text(
                                    item.path,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            TextButton(
                                text = "Удалить",
                                onClick = { pendingConfirmPkg = "pangu" to item.path },
                                enabled = !busy && status.hasRoot,
                                colors = ButtonDefaults.textButtonColors(
                                    color = MiuixTheme.colorScheme.errorContainer,
                                    textColor = MiuixTheme.colorScheme.error,
                                ),
                            )
                        }
                    }
                }
            }

            item { SmallTitle(text = "Пользовательские (/data/app)") }
            items(filteredDataApps, key = { it.pkg }) { item ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.pkg, fontWeight = FontWeight.SemiBold)
                            Text(
                                item.path,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(
                            text = "Удалить",
                            onClick = { pendingConfirmPkg = "data" to item.pkg },
                            enabled = !busy && status.hasRoot,
                            colors = ButtonDefaults.textButtonColors(
                                color = MiuixTheme.colorScheme.errorContainer,
                                textColor = MiuixTheme.colorScheme.error,
                            ),
                        )
                    }
                }
            }

            item {
                SmallTitle(text = "Рекламные папки (/data/miui/app)")
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = status.promoDirsInfo,
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        TextButton(
                            text = "Очистить рекламные папки и кэш промо",
                            onClick = onCleanPromoDirs,
                            enabled = !busy && status.hasRoot,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }

    WindowDialog(
        title = "Подтверждение удаления",
        summary = if (pendingConfirmPkg?.first == "pangu") {
            "Удалить APK из ${pendingConfirmPkg?.second}? Системные разделы могут быть защищены."
        } else {
            "Полностью удалить приложение ${pendingConfirmPkg?.second} из /data/app?"
        },
        show = pendingConfirmPkg != null,
        onDismissRequest = { pendingConfirmPkg = null },
    ) {
        val dismiss = LocalDismissState.current
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TextButton(
                text = "Отмена",
                onClick = {
                    pendingConfirmPkg = null
                    dismiss?.invoke()
                },
                modifier = Modifier.weight(1f),
            )
            TextButton(
                text = "Удалить",
                onClick = {
                    val target = pendingConfirmPkg
                    pendingConfirmPkg = null
                    dismiss?.invoke()
                    if (target != null) {
                        if (target.first == "pangu") onDeletePangu(target.second)
                        else onUninstallDataApp(target.second)
                    }
                },
                colors = ButtonDefaults.textButtonColors(
                    color = MiuixTheme.colorScheme.errorContainer,
                    textColor = MiuixTheme.colorScheme.error,
                ),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
fun SystemScreen(
    contentPadding: PaddingValues,
    status: AppStatus,
    busy: Boolean,
    onQuickOptimize: () -> Unit,
    onFullArtCompile: () -> Unit,
    onReboot: () -> Unit,
    onRefreshLog: () -> Unit,
) {
    var showFullArtDialog by remember { mutableStateOf(false) }
    var showRebootDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 4.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
        ),
    ) {
        item { StatusChipsHeader(status) }

        item {
            SmallTitle(text = "Обслуживание системы")
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TextButton(
                        text = if (busy) "Выполнение..." else "Быстрая оптимизация (Кэш + ART UI + TRIM)",
                        onClick = onQuickOptimize,
                        enabled = !busy && status.hasRoot,
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TextButton(
                        text = "Скомпилировать ВСЕ приложения (speed-profile)",
                        onClick = { showFullArtDialog = true },
                        enabled = !busy && status.hasRoot,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TextButton(
                        text = "Перезагрузить смартфон",
                        onClick = { showRebootDialog = true },
                        enabled = !busy && status.hasRoot,
                        colors = ButtonDefaults.textButtonColors(
                            color = MiuixTheme.colorScheme.errorContainer,
                            textColor = MiuixTheme.colorScheme.error,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                SmallTitle(text = "Журнал модуля (module.log)")
                IconButton(onClick = onRefreshLog) {
                    Icon(
                        imageVector = MiuixIcons.Refresh,
                        contentDescription = "Обновить журнал",
                        tint = MiuixTheme.colorScheme.primary,
                    )
                }
            }
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
            ) {
                Text(
                    text = status.moduleLog,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(14.dp),
                )
            }
        }
    }

    WindowDialog(
        title = "Полная компиляция ART",
        summary = "Перекомпилирует все установленные приложения (speed-profile). Это займёт 1–3 минуты.",
        show = showFullArtDialog,
        onDismissRequest = { showFullArtDialog = false },
    ) {
        val dismiss = LocalDismissState.current
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TextButton(
                text = "Отмена",
                onClick = {
                    showFullArtDialog = false
                    dismiss?.invoke()
                },
                modifier = Modifier.weight(1f),
            )
            TextButton(
                text = "Запустить",
                onClick = {
                    showFullArtDialog = false
                    dismiss?.invoke()
                    onFullArtCompile()
                },
                colors = ButtonDefaults.textButtonColorsPrimary(),
                modifier = Modifier.weight(1f),
            )
        }
    }

    WindowDialog(
        title = "Перезагрузить смартфон?",
        summary = "Параметры SurfaceFlinger, HWUI и планировщика применятся при старте системы.",
        show = showRebootDialog,
        onDismissRequest = { showRebootDialog = false },
    ) {
        val dismiss = LocalDismissState.current
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TextButton(
                text = "Отмена",
                onClick = {
                    showRebootDialog = false
                    dismiss?.invoke()
                },
                modifier = Modifier.weight(1f),
            )
            TextButton(
                text = "Перезагрузить",
                onClick = {
                    showRebootDialog = false
                    dismiss?.invoke()
                    onReboot()
                },
                colors = ButtonDefaults.textButtonColors(
                    color = MiuixTheme.colorScheme.errorContainer,
                    textColor = MiuixTheme.colorScheme.error,
                ),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
fun AboutScreen(
    contentPadding: PaddingValues,
    status: AppStatus,
    themeOption: ThemeOption,
    onThemeChange: (ThemeOption) -> Unit,
    onOpenUrl: (String) -> Unit,
    onResetToStock: () -> Unit,
) {
    val features = remember {
        listOf(
            "Нативный интерфейс Miuix Compose" to "Полноценное Android-приложение на библиотеке top.yukonga.miuix.kmp с 5 вкладками, темами HyperOS и Root-управлением.",
            "SurfaceFlinger, ADPF и HWUI" to "ADPF CPU Hint, Threaded RenderEngine, SkiaGL / SkiaVK (Vulkan), uclamp.latency_sensitive, отклик тача 240 Гц.",
            "CPU WALT & GPU Adreno" to "Динамический hispeed_freq ~70% + up_rate_limit_us=0, мягкий нижний порог GPU Adreno и выбор CPU Governor с бэкапом.",
            "Вкладка «Лаунчер» и анимации 0.25x–1.0x" to "Закрепление POCO Launcher в ОЗУ, обход Doze, 3 потока аниматора, стиль «Недавних» и выбор масштаба 0.25x–1.0x.",
            "120 Гц и обход PowerKeeper" to "Стабильные 120 Гц (is_smart_fps=0) и опциональный обход лимита 60 Гц PowerStateMachineService по желанию.",
            "ZRAM, MGLRU, UFS 2.2 и Debloater" to "Оптимизация памяти и чтения UFS 2.2, AOT ART speed, плановый fstrim и безопасный Debloater без удаления com.miui.daemon.",
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 4.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
        ),
    ) {
        item { StatusChipsHeader(status) }

        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_launcher_fg),
                        contentDescription = "Poco X6 Optimizer",
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xFF1D4ED8)),
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Poco X6 Optimizer",
                        style = MiuixTheme.textStyles.title2,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Версия 2.0 • HyperOS 3/4 • Android 16/17",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Нативный центр управления производительностью, плавностью, лаунчером и чистотой HyperOS 3/4 (Android 16/17) для POCO X6 5G (garnet).",
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
        }

        item {
            SmallTitle(text = "Что делает модуль и приложение")
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    features.forEachIndexed { idx, (title, desc) ->
                        Text(
                            text = title,
                            style = MiuixTheme.textStyles.body1,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = desc,
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                        if (idx < features.lastIndex) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                        }
                    }
                }
            }
        }

        item {
            SmallTitle(text = "Сообщество и исходный код")
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
            ) {
                ArrowPreference(
                    title = "Обсуждение в Telegram",
                    summary = "Новости, тесты сборок и вопросы по модулю (@mzerionx_project)",
                    onClick = { onOpenUrl(Catalog.TELEGRAM_URL) },
                )
                ArrowPreference(
                    title = "GitHub репозиторий",
                    summary = "Исходный код модуля и Miuix Compose APK (MZerionX)",
                    onClick = { onOpenUrl(Catalog.GITHUB_URL) },
                )
            }
        }

        item {
            SmallTitle(text = "Оформление темы")
            TabRow(
                tabs = ThemeOption.entries.map { it.label },
                selectedTabIndex = ThemeOption.entries.indexOf(themeOption),
                onTabSelected = { onThemeChange(ThemeOption.entries[it]) },
                modifier = Modifier.padding(horizontal = 12.dp),
            )
        }

        item {
            SmallTitle(text = "Сброс и откат")
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "При удалении модуля в Magisk автоматически восстанавливаются все системные настройки, частоты CPU/GPU, PowerKeeper и отключённые пакеты.",
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    TextButton(
                        text = "Вернуть все твики в Сток",
                        onClick = onResetToStock,
                        enabled = status.hasRoot,
                        colors = ButtonDefaults.textButtonColors(
                            color = MiuixTheme.colorScheme.errorContainer,
                            textColor = MiuixTheme.colorScheme.error,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
