package com.pocox6.hyperos.optimizer

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import top.yukonga.miuix.kmp.basic.FloatingNavigationBar
import top.yukonga.miuix.kmp.basic.FloatingNavigationBarItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.NavigationItem
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.icon.extended.GridView
import top.yukonga.miuix.kmp.icon.extended.Info
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.icon.extended.Settings
import top.yukonga.miuix.kmp.icon.extended.Theme
import top.yukonga.miuix.kmp.icon.extended.Tune
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PocoX6OptimizerApp()
        }
    }
}

@Composable
fun PocoX6OptimizerApp() {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("pocox6_ui", ComponentActivity.MODE_PRIVATE) }

    var themeOption by remember {
        val saved = prefs.getString("theme_mode", ThemeOption.AUTO.name) ?: ThemeOption.AUTO.name
        mutableStateOf(runCatching { ThemeOption.valueOf(saved) }.getOrDefault(ThemeOption.AUTO))
    }

    val colorMode = when (themeOption) {
        ThemeOption.AUTO -> ColorSchemeMode.System
        ThemeOption.LIGHT -> ColorSchemeMode.Light
        ThemeOption.DARK -> ColorSchemeMode.Dark
    }
    val controller = remember { ThemeController(colorMode) }
    LaunchedEffect(colorMode) {
        controller.colorSchemeMode = colorMode
    }

    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeOption) {
        ThemeOption.AUTO -> systemDark
        ThemeOption.LIGHT -> false
        ThemeOption.DARK -> true
    }

    DisposableEffect(isDark, view) {
        val window = (context as? ComponentActivity)?.window
        if (window != null) {
            val insets = WindowCompat.getInsetsController(window, view)
            insets.isAppearanceLightStatusBars = !isDark
            insets.isAppearanceLightNavigationBars = !isDark
        }
        onDispose {}
    }

    MiuixTheme(controller = controller) {
        var selectedTab by remember { mutableIntStateOf(0) }
        var status by remember { mutableStateOf(AppStatus()) }
        var cfg by remember { mutableStateOf(TweaksConfig()) }
        var busy by remember { mutableStateOf(false) }
        val snackbarHostState = remember { SnackbarHostState() }

        val navItems = remember {
            listOf(
                NavigationItem("Твики", MiuixIcons.Tune),
                NavigationItem("Лаунчер", MiuixIcons.GridView),
                NavigationItem("Очистка", MiuixIcons.Delete),
                NavigationItem("Система", MiuixIcons.Settings),
                NavigationItem("О модуле", MiuixIcons.Info),
            )
        }

        fun toast(msg: String) {
            scope.launch { snackbarHostState.showSnackbar(msg) }
        }

        fun reload() {
            scope.launch {
                val (newStatus, loadedCfg) = RootShell.loadAll()
                status = newStatus
                if (loadedCfg != null) cfg = loadedCfg
            }
        }

        LaunchedEffect(Unit) {
            reload()
        }

        val scrollBehavior = MiuixScrollBehavior()

        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                TopAppBar(
                    title = "Poco X6 Optimizer",
                    largeTitle = "Poco X6 Optimizer",
                    subtitle = "HyperOS 3/4 • Android 16/17",
                    color = MiuixTheme.colorScheme.surface,
                    scrollBehavior = scrollBehavior,
                    actions = {
                        IconButton(
                            onClick = {
                                val next = if (isDark) ThemeOption.LIGHT else ThemeOption.DARK
                                themeOption = next
                                prefs.edit().putString("theme_mode", next.name).apply()
                            },
                        ) {
                            Icon(
                                imageVector = MiuixIcons.Theme,
                                contentDescription = "Переключить тему",
                            )
                        }
                    },
                )
            },
            bottomBar = {
                FloatingNavigationBar {
                    navItems.forEachIndexed { index, item ->
                        FloatingNavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            icon = item.icon,
                            label = item.label,
                        )
                    }
                }
            },
            floatingActionButton = {
                if (selectedTab == 0 || selectedTab == 1) {
                    FloatingActionButton(
                        onClick = {
                            if (!status.hasRoot || busy) {
                                if (!status.hasRoot) toast("Нет Root-доступа")
                                return@FloatingActionButton
                            }
                            busy = true
                            scope.launch {
                                val res = RootShell.saveAndApply(cfg, status.hasModule)
                                busy = false
                                toast(if (res.ok) "Твики сохранены и применены!" else "Ошибка: ${res.err}")
                                reload()
                            }
                        },
                    ) {
                        Icon(
                            imageVector = MiuixIcons.Ok,
                            contentDescription = "Применить",
                            tint = MiuixTheme.colorScheme.onPrimary,
                        )
                    }
                }
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
        ) { padding ->
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "tab_anim",
            ) { tab ->
                when (tab) {
                    0 -> TweaksScreen(
                        contentPadding = padding,
                        status = status,
                        cfg = cfg,
                        onCfgChange = { cfg = it },
                        onApplyPreset = { preset ->
                            cfg = when (preset) {
                                "max" -> Catalog.presetMaxFps(cfg)
                                "balanced" -> Catalog.presetBalanced(cfg)
                                else -> Catalog.presetStock()
                            }
                            toast("Пресет выбран. Нажмите галочку для применения.")
                        },
                    )

                    1 -> LauncherScreen(
                        contentPadding = padding,
                        status = status,
                        cfg = cfg,
                        busy = busy,
                        onCfgChange = { cfg = it },
                        onOptimizeLauncherNow = {
                            busy = true
                            scope.launch {
                                val res = RootShell.execRoot(
                                    """
                                    rm -rf /data/user/0/com.mi.android.globallauncher/cache/* 2>/dev/null
                                    rm -rf /data/user/0/com.mi.android.globallauncher/code_cache/* 2>/dev/null
                                    for pkg in com.mi.android.globallauncher com.miui.systemui.plugin com.miui.miwallpaper; do
                                      if pm list packages 2>/dev/null | grep -qx "package:${'$'}pkg"; then
                                        cmd package compile -m speed -f "${'$'}pkg" 2>&1
                                        dumpsys deviceidle whitelist +"${'$'}pkg" >/dev/null 2>&1
                                        cmd appops set "${'$'}pkg" RUN_IN_BACKGROUND allow >/dev/null 2>&1
                                        cmd appops set "${'$'}pkg" RUN_ANY_IN_BACKGROUND allow >/dev/null 2>&1
                                      fi
                                    done
                                    am force-stop com.mi.android.globallauncher 2>/dev/null || true
                                    am force-stop com.miui.home 2>/dev/null || true
                                    echo "POCO Launcher оптимизирован и перезапущен!"
                                    """.trimIndent(),
                                )
                                busy = false
                                toast(if (res.ok) "Лаунчер оптимизирован!" else "Ошибка: ${res.err}")
                                reload()
                            }
                        },
                    )

                    2 -> DebloatScreen(
                        contentPadding = padding,
                        status = status,
                        busy = busy,
                        onRemoveSafeAndGames = {
                            val targets = Catalog.bloatCatalog
                                .filter { (it.category == BloatCategory.SAFE || it.category == BloatCategory.GAME) && it.pkg in status.activePackages }
                                .map { it.pkg }
                            if (targets.isEmpty()) {
                                toast("Безопасный хлам уже удалён")
                                return@DebloatScreen
                            }
                            busy = true
                            scope.launch {
                                val res = RootShell.execRoot(
                                    """
                                    mkdir -p "${Catalog.STATE_DIR}"
                                    cnt=0
                                    for p in ${targets.joinToString(" ")}; do
                                      if pm uninstall -k --user 0 "${'$'}p" >/dev/null 2>&1; then
                                        grep -qx "${'$'}p" "${Catalog.REMOVED_FILE}" 2>/dev/null || echo "${'$'}p" >> "${Catalog.REMOVED_FILE}"
                                        cnt=${'$'}((cnt + 1))
                                      fi
                                    done
                                    rm -rf /data/miui/app/recommended/* 2>/dev/null
                                    echo "Отключено: ${'$'}cnt"
                                    """.trimIndent(),
                                )
                                busy = false
                                toast(res.out.ifBlank { "Мусор очищен" })
                                reload()
                            }
                        },
                        onRestoreAll = {
                            busy = true
                            scope.launch {
                                val res = RootShell.execRoot(
                                    """
                                    cnt=0
                                    if [ -f "${Catalog.REMOVED_FILE}" ]; then
                                      while IFS= read -r p; do
                                        [ -z "${'$'}p" ] && continue
                                        cmd package install-existing "${'$'}p" >/dev/null 2>&1 && cnt=${'$'}((cnt + 1))
                                        pm enable "${'$'}p" >/dev/null 2>&1
                                      done < "${Catalog.REMOVED_FILE}"
                                      : > "${Catalog.REMOVED_FILE}"
                                    fi
                                    echo "Восстановлено: ${'$'}cnt"
                                    """.trimIndent(),
                                )
                                busy = false
                                toast(res.out.ifBlank { "Пакеты восстановлены" })
                                reload()
                            }
                        },
                        onTogglePackage = { pkg, restore ->
                            busy = true
                            scope.launch {
                                val cmd = if (restore) {
                                    """
                                    cmd package install-existing "$pkg" 2>&1
                                    pm enable "$pkg" 2>&1
                                    if [ -f "${Catalog.REMOVED_FILE}" ]; then
                                      grep -vx "$pkg" "${Catalog.REMOVED_FILE}" > "${Catalog.REMOVED_FILE}.tmp" 2>/dev/null && mv "${Catalog.REMOVED_FILE}.tmp" "${Catalog.REMOVED_FILE}"
                                    fi
                                    """.trimIndent()
                                } else {
                                    """
                                    mkdir -p "${Catalog.STATE_DIR}"
                                    pm uninstall -k --user 0 "$pkg" 2>&1
                                    grep -qx "$pkg" "${Catalog.REMOVED_FILE}" 2>/dev/null || echo "$pkg" >> "${Catalog.REMOVED_FILE}"
                                    """.trimIndent()
                                }
                                RootShell.execRoot(cmd)
                                busy = false
                                toast(if (restore) "Восстановлено: $pkg" else "Удалено: $pkg")
                                reload()
                            }
                        },
                        onDeletePangu = { path ->
                            busy = true
                            scope.launch {
                                val res = RootShell.execRoot("""rm -f "$path" 2>&1 && echo "Файл удалён"""")
                                busy = false
                                toast(if (res.ok) "Файл удалён" else "Системный раздел только для чтения")
                                reload()
                            }
                        },
                        onUninstallDataApp = { pkg ->
                            busy = true
                            scope.launch {
                                val res = RootShell.execRoot("""pm uninstall "$pkg" 2>&1""")
                                busy = false
                                toast(if (res.ok) "Удалено: $pkg" else "Ошибка удаления")
                                reload()
                            }
                        },
                        onCleanPromoDirs = {
                            busy = true
                            scope.launch {
                                RootShell.execRoot(
                                    """
                                    rm -rf /data/miui/app/recommended/* 2>/dev/null
                                    rm -rf /data/miui/app/noncustomized/* 2>/dev/null
                                    rm -rf /sdcard/MIUI/.ad 2>/dev/null
                                    rm -rf /sdcard/Android/data/com.miui.msa.global/cache/* 2>/dev/null
                                    """.trimIndent(),
                                )
                                busy = false
                                toast("Промо-мусор очищен")
                                reload()
                            }
                        },
                    )

                    3 -> SystemScreen(
                        contentPadding = padding,
                        status = status,
                        busy = busy,
                        onQuickOptimize = {
                            busy = true
                            scope.launch {
                                val res = RootShell.execRoot(
                                    """
                                    rm -rf /data/user/0/com.mi.android.globallauncher/cache/* 2>/dev/null
                                    rm -rf /data/user/0/com.mi.android.globallauncher/code_cache/* 2>/dev/null
                                    cmd package compile -m speed -f com.android.systemui 2>&1
                                    cmd package compile -m speed -f com.mi.android.globallauncher 2>&1
                                    cmd package compile -m speed -f com.miui.systemui.plugin 2>/dev/null || true
                                    cmd package compile -m speed -f com.miui.miwallpaper 2>/dev/null || true
                                    fstrim -v /data 2>&1
                                    fstrim -v /cache 2>&1
                                    """.trimIndent(),
                                )
                                busy = false
                                toast(if (res.ok) "Быстрая оптимизация завершена!" else "Ошибка оптимизации")
                                reload()
                            }
                        },
                        onFullArtCompile = {
                            busy = true
                            scope.launch {
                                val res = RootShell.execRoot("cmd package compile -m speed-profile -a 2>&1")
                                busy = false
                                toast(if (res.ok) "Компиляция ART завершена!" else "Ошибка компиляции")
                                reload()
                            }
                        },
                        onReboot = {
                            scope.launch { RootShell.execRoot("svc power reboot || reboot") }
                        },
                        onRefreshLog = { reload() },
                    )

                    else -> AboutScreen(
                        contentPadding = padding,
                        status = status,
                        themeOption = themeOption,
                        onThemeChange = { next ->
                            themeOption = next
                            prefs.edit().putString("theme_mode", next.name).apply()
                        },
                        onOpenUrl = { url ->
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }
                        },
                        onResetToStock = {
                            val stock = Catalog.presetStock()
                            cfg = stock
                            busy = true
                            scope.launch {
                                val res = RootShell.saveAndApply(stock, status.hasModule)
                                busy = false
                                toast(if (res.ok) "Твики сброшены в Сток" else "Ошибка сброса")
                                reload()
                            }
                        },
                    )
                }
            }
        }
    }
}
