package com.pocox6.hyperos.optimizer

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.DataOutputStream
import java.io.InputStreamReader

data class CmdResult(
    val ok: Boolean,
    val code: Int,
    val out: String,
    val err: String,
)

object RootShell {
    suspend fun execRoot(script: String): CmdResult = withContext(Dispatchers.IO) {
        try {
            val process = ProcessBuilder("su").start()
            DataOutputStream(process.outputStream).use { os ->
                os.writeBytes(script)
                os.writeBytes("\nexit\n")
                os.flush()
            }

            val stdout = StringBuilder()
            val stderr = StringBuilder()
            val tOut = Thread {
                BufferedReader(InputStreamReader(process.inputStream)).use { br ->
                    var line: String?
                    while (br.readLine().also { line = it } != null) {
                        stdout.append(line).append('\n')
                    }
                }
            }
            val tErr = Thread {
                BufferedReader(InputStreamReader(process.errorStream)).use { br ->
                    var line: String?
                    while (br.readLine().also { line = it } != null) {
                        stderr.append(line).append('\n')
                    }
                }
            }
            tOut.start()
            tErr.start()
            val code = process.waitFor()
            tOut.join(1500)
            tErr.join(1500)
            CmdResult(
                ok = code == 0,
                code = code,
                out = stdout.toString().trim(),
                err = stderr.toString().trim(),
            )
        } catch (e: Exception) {
            CmdResult(ok = false, code = -1, out = "", err = e.message ?: "su error")
        }
    }

    suspend fun loadAll(): Pair<AppStatus, TweaksConfig?> {
        val probe = execRoot(
            """
            echo "__ROOT=1"
            echo "__DEV=$(getprop ro.product.device)"
            echo "__AND=$(getprop ro.build.version.release)"
            echo "__SDK=$(getprop ro.build.version.sdk)"
            if [ -d "${Catalog.MOD_DIR}" ]; then
              echo "__MOD=1"
              MODVER=$(grep '^version=' "${Catalog.MOD_DIR}/module.prop" 2>/dev/null | cut -d= -f2-)
              echo "__MOD_VER=${'$'}{MODVER:-v2.0}"
            else
              echo "__MOD=0"
            fi
            CUR_GOV=$(cat /sys/devices/system/cpu/cpufreq/policy0/scaling_governor 2>/dev/null)
            AVAIL_GOV=$(cat /sys/devices/system/cpu/cpufreq/policy0/scaling_available_governors 2>/dev/null)
            echo "__CUR_GOV=${'$'}CUR_GOV"
            echo "__AVAIL_GOV=${'$'}AVAIL_GOV"
            if [ -f "${Catalog.CFG_PATH}" ]; then
              cat "${Catalog.CFG_PATH}"
            else
              echo "__ANIM=$(settings get global animator_duration_scale 2>/dev/null)"
              echo "__BLUR=$(settings get global disable_window_blurs 2>/dev/null)"
              echo "__DLVL=$(settings get system deviceLevelList 2>/dev/null)"
              echo "__SFPS=$(settings get system is_smart_fps 2>/dev/null)"
              echo "__MINHZ=$(settings get system min_refresh_rate 2>/dev/null)"
            fi
            echo "===PKGS_ACTIVE==="
            pm list packages -e 2>/dev/null | sed 's/^package://'
            echo "===PKGS_DISABLED==="
            pm list packages -d 2>/dev/null | sed 's/^package://'
            echo "===PKGS_REMOVED==="
            cat "${Catalog.REMOVED_FILE}" 2>/dev/null
            echo "===PANGU==="
            for d in /pangu/app /pangu/priv-app /product/pangu/app /product/pangu/priv-app /system/pangu/app /data/miui/app/customized_apks /data/miui/app/recommended /data/miui/app/noncustomized; do
              [ -d "${'$'}d" ] || continue
              for apk in "${'$'}d"/*.apk "${'$'}d"/*/*.apk; do
                [ -f "${'$'}apk" ] || continue
                echo "${'$'}apk"
              done
            done | head -n 60
            echo "===DATA_APPS==="
            pm list packages -3 -f 2>/dev/null | sed 's/^package://' | head -n 80
            echo "===LOG==="
            tail -n 60 "${Catalog.MOD_DIR}/module.log" 2>/dev/null || echo "Журнал появится после перезагрузки или применения твиков."
            """.trimIndent(),
        )

        if (!probe.ok || !probe.out.contains("__ROOT=1")) {
            return AppStatus(hasRoot = false) to null
        }

        val lines = probe.out.lines()
        val map = mutableMapOf<String, String>()
        val activePkgs = mutableSetOf<String>()
        val disabledPkgs = mutableSetOf<String>()
        val removedPkgs = mutableSetOf<String>()
        val panguList = mutableListOf<ScannedApkItem>()
        val dataList = mutableListOf<ScannedApkItem>()
        val logLines = mutableListOf<String>()

        var section = "META"
        for (line in lines) {
            when (line) {
                "===PKGS_ACTIVE===" -> section = "ACTIVE"
                "===PKGS_DISABLED===" -> section = "DISABLED"
                "===PKGS_REMOVED===" -> section = "REMOVED"
                "===PANGU===" -> section = "PANGU"
                "===DATA_APPS===" -> section = "DATA"
                "===LOG===" -> section = "LOG"
                else -> when (section) {
                    "META" -> {
                        if (!line.startsWith("#") && line.contains("=")) {
                            val idx = line.indexOf('=')
                            map[line.substring(0, idx).trim()] = line.substring(idx + 1).trim()
                        }
                    }
                    "ACTIVE" -> if (line.isNotBlank()) activePkgs.add(line.trim())
                    "DISABLED" -> if (line.isNotBlank()) disabledPkgs.add(line.trim())
                    "REMOVED" -> if (line.isNotBlank()) removedPkgs.add(line.trim())
                    "PANGU" -> if (line.isNotBlank()) {
                        val fname = line.substringAfterLast('/')
                        panguList.add(ScannedApkItem(pkg = fname, path = line.trim(), source = "pangu"))
                    }
                    "DATA" -> if (line.isNotBlank() && line.contains("=")) {
                        val lastEq = line.lastIndexOf('=')
                        val path = line.substring(0, lastEq)
                        val pkg = line.substring(lastEq + 1).trim()
                        if (pkg.isNotBlank() && pkg !in Catalog.protectedPackages) {
                            dataList.add(ScannedApkItem(pkg = pkg, path = path, source = "data"))
                        }
                    }
                    "LOG" -> logLines.add(line)
                }
            }
        }

        val rawModVer = (map["__MOD_VER"] ?: "v2.0").replace(Regex("-dev$", RegexOption.IGNORE_CASE), "")
        val hasMod = map["__MOD"] == "1"
        val curGov = map["__CUR_GOV"].orEmpty().ifBlank { "—" }
        val availGovs = map["__AVAIL_GOV"].orEmpty().split(Regex("\\s+")).filter { it.isNotBlank() }

        val uiGuess = map["UI_RENDER_LEVEL"] ?: when (map["__DLVL"]) {
            "v:1,c:1,g:1" -> "light"
            "v:1,c:2,g:2" -> "balanced"
            "v:1,c:3,g:3" -> "flagship"
            else -> "light"
        }

        val recentsRaw = map["RECENTS_STYLE"]
        val recents = if (recentsRaw == "0" || recentsRaw == "1") recentsRaw else "keep"

        val cfg = TweaksConfig(
            cpuGovernor = map["CPU_GOVERNOR"].orEmpty().ifBlank { "stock" },
            uiThreadBoost = (map["UI_THREAD_BOOST"] ?: "1") == "1",
            fastCpuResponse = (map["FAST_CPU_RESPONSE"] ?: "1") == "1",
            gpuBoostFloor = (map["GPU_BOOST_FLOOR"] ?: "1") == "1",
            smoothScrollRender = (map["SMOOTH_SCROLL_RENDER"] ?: "1") == "1",
            hwuiRenderer = map["HWUI_RENDERER"].orEmpty().ifBlank { "skiagl" },
            animationScale = map["ANIMATION_SCALE"].orEmpty().ifBlank {
                map["__ANIM"].takeIf { !it.isNullOrBlank() && it != "null" } ?: "0.75"
            },
            disableWindowBlurs = (map["DISABLE_WINDOW_BLURS"] ?: if (map["__BLUR"] == "1") "1" else "0") == "1",
            uiRenderLevel = uiGuess,
            enable120HzTweak = (map["ENABLE_120HZ_TWEAK"] ?: if (map["__SFPS"] == "0") "1" else "1") == "1",
            forceMin120Hz = (map["FORCE_MIN_120HZ"] ?: if (map["__MINHZ"] == "120") "1" else "0") == "1",
            bypassPowerkeeper60Hz = map["BYPASS_POWERKEEPER_60HZ"] == "1",
            phantomProcessLimit = map["PHANTOM_PROCESS_LIMIT"].orEmpty().ifBlank { "128" },
            tuneVmAndIo = (map["TUNE_VM_AND_IO"] ?: "1") == "1",
            autoArtCompile = (map["AUTO_ART_COMPILE"] ?: "1") == "1",
            autoFstrim = (map["AUTO_FSTRIM"] ?: "1") == "1",
            debloatTelemetry = (map["DEBLOAT_TELEMETRY"] ?: "1") == "1",
            optimizePocoLauncher = (map["OPTIMIZE_POCO_LAUNCHER"] ?: "1") == "1",
            homeAnimRate = map["HOME_ANIM_RATE"].orEmpty().ifBlank { "1" },
            recentsStyle = recents,
        )

        val promoInfo = if (panguList.isEmpty()) {
            "Папки /pangu и промо-каталоги чисты."
        } else {
            "Найдено промо/pangu APK: ${panguList.size}"
        }

        return AppStatus(
            hasRoot = true,
            hasModule = hasMod,
            moduleVersion = if (hasMod) rawModVer else "не активен",
            device = map["__DEV"].orEmpty().ifBlank { "—" },
            androidVersion = map["__AND"].orEmpty().ifBlank { "—" },
            sdk = map["__SDK"].orEmpty().ifBlank { "—" },
            currentGov = curGov,
            availGovs = availGovs,
            activePackages = activePkgs,
            disabledPackages = disabledPkgs,
            removedPackages = removedPkgs,
            panguItems = panguList,
            dataAppItems = dataList,
            promoDirsInfo = promoInfo,
            moduleLog = logLines.joinToString("\n").ifBlank { "Журнал пока пуст." },
        ) to cfg
    }

    fun buildConfigText(cfg: TweaksConfig): String = listOf(
        "# Конфигурация Poco X6 HyperOS 3/4 Smoothness Optimizer v2.0",
        "CPU_GOVERNOR=${cfg.cpuGovernor}",
        "SMOOTH_SCROLL_RENDER=${if (cfg.smoothScrollRender) 1 else 0}",
        "HWUI_RENDERER=${cfg.hwuiRenderer}",
        "UI_THREAD_BOOST=${if (cfg.uiThreadBoost) 1 else 0}",
        "FAST_CPU_RESPONSE=${if (cfg.fastCpuResponse) 1 else 0}",
        "GPU_BOOST_FLOOR=${if (cfg.gpuBoostFloor) 1 else 0}",
        "BYPASS_POWERKEEPER_60HZ=${if (cfg.bypassPowerkeeper60Hz) 1 else 0}",
        "HOME_ANIM_RATE=${cfg.homeAnimRate}",
        "OPTIMIZE_POCO_LAUNCHER=${if (cfg.optimizePocoLauncher) 1 else 0}",
        "RECENTS_STYLE=${cfg.recentsStyle}",
        "ANIMATION_SCALE=${cfg.animationScale}",
        "DISABLE_WINDOW_BLURS=${if (cfg.disableWindowBlurs) 1 else 0}",
        "UI_RENDER_LEVEL=${cfg.uiRenderLevel}",
        "ENABLE_120HZ_TWEAK=${if (cfg.enable120HzTweak) 1 else 0}",
        "FORCE_MIN_120HZ=${if (cfg.forceMin120Hz) 1 else 0}",
        "PHANTOM_PROCESS_LIMIT=${cfg.phantomProcessLimit}",
        "TUNE_VM_AND_IO=${if (cfg.tuneVmAndIo) 1 else 0}",
        "AUTO_ART_COMPILE=${if (cfg.autoArtCompile) 1 else 0}",
        "AUTO_FSTRIM=${if (cfg.autoFstrim) 1 else 0}",
        "DEBLOAT_TELEMETRY=${if (cfg.debloatTelemetry) 1 else 0}",
    ).joinToString("\n") + "\n"

    suspend fun saveAndApply(cfg: TweaksConfig, hasModule: Boolean): CmdResult {
        val text = buildConfigText(cfg)
        val script = if (hasModule) {
            """
            cat << 'EOF' > "${Catalog.CFG_PATH}"
            $text
            EOF
            sh "${Catalog.MOD_DIR}/apply_now.sh"
            """.trimIndent()
        } else {
            val levelCmd = when (cfg.uiRenderLevel) {
                "light" -> """settings put system deviceLevelList "v:1,c:1,g:1""""
                "balanced" -> """settings put system deviceLevelList "v:1,c:2,g:2""""
                "flagship" -> """settings put system deviceLevelList "v:1,c:3,g:3""""
                else -> "settings delete system deviceLevelList"
            }
            val hzCmd = if (cfg.enable120HzTweak) {
                """
                settings put system is_smart_fps 0
                settings put system peak_refresh_rate 120
                settings put system user_refresh_rate 120
                ${if (cfg.forceMin120Hz || cfg.bypassPowerkeeper60Hz) "settings put system min_refresh_rate 120" else "settings delete system min_refresh_rate"}
                """.trimIndent()
            } else {
                """
                settings delete system is_smart_fps
                settings delete system min_refresh_rate
                """.trimIndent()
            }
            val animCmd = if (cfg.animationScale != "keep") {
                """
                settings put global window_animation_scale ${cfg.animationScale}
                settings put global transition_animation_scale ${cfg.animationScale}
                settings put global animator_duration_scale ${cfg.animationScale}
                """.trimIndent()
            } else ""
            """
            settings put global disable_window_blurs ${if (cfg.disableWindowBlurs) 1 else 0}
            $levelCmd
            ${if (cfg.homeAnimRate != "keep") "settings put system miui_home_animation_rate ${cfg.homeAnimRate}" else ""}
            ${if (cfg.recentsStyle == "0" || cfg.recentsStyle == "1") "settings put global task_stack_view_layout_style ${cfg.recentsStyle}" else ""}
            $hzCmd
            $animCmd
            ${if (cfg.phantomProcessLimit != "keep") "device_config put activity_manager max_phantom_processes ${cfg.phantomProcessLimit}" else ""}
            echo "Настройки применены напрямую (модуль не установлен)"
            """.trimIndent()
        }
        return execRoot(script)
    }
}
