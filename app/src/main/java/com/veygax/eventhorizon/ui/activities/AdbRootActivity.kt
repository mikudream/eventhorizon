package com.veygax.eventhorizon.ui.activities

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.Alignment
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.URL
import java.util.zip.ZipFile

interface AdbRootActions {
    fun openSettings()
    fun getAdbHomeDir(): String
    fun getAdbBinary(): File?
    suspend fun getMagiskPatcherDir(): File?
}

class AdbRootActivity : ComponentActivity(), AdbRootActions {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val useDarkTheme = isSystemInDarkTheme()
            val colorScheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val ctx = LocalContext.current
                if (useDarkTheme) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
            } else {
                if (useDarkTheme) darkColorScheme() else lightColorScheme()
            }

            MaterialTheme(colorScheme = colorScheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(), 
                    color = MaterialTheme.colorScheme.background
                ) {
                    AdbRootScreen(onBack = { finish() }, actions = this@AdbRootActivity)
                }
            }
        }
    }

    override fun openSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
        intent.data = Uri.parse("package:com.android.settings")
        intent.setPackage("com.android.settings")
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
        startActivity(intent)
    }

    override fun getAdbHomeDir(): String {
        return getDir("adb_keys", Context.MODE_PRIVATE).absolutePath
    }

    override fun getAdbBinary(): File? {
        return prepareAdbBinary(this)
    }

    override suspend fun getMagiskPatcherDir(): File? {
        return prepareMagiskPatcher(this)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdbRootScreen(onBack: () -> Unit, actions: AdbRootActions) {
    val scope = rememberCoroutineScope()
    var logText by remember { mutableStateOf("") }

    val mainScrollState = rememberScrollState()
    val logScrollState = rememberScrollState()

    var hasRoot by remember { mutableStateOf(false) }
    var isProcessing by remember { mutableStateOf(false) }
    var pairingPort by remember { mutableStateOf("") }
    var pairingCode by remember { mutableStateOf("") }
    var pairingCompleted by remember { mutableStateOf(false) }
    var devicePort by remember { mutableStateOf("") }

    val adbHomeDir = remember { actions.getAdbHomeDir() }

    fun log(msg: String) {
        logText += "> $msg\n"
    }

    LaunchedEffect(logText) {
        logScrollState.animateScrollTo(logScrollState.maxValue)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("ADB Root 设置") },
                navigationIcon = {
                    IconButton(onClick = { onBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .fillMaxSize()
                .verticalScroll(mainScrollState),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(onClick = {
                actions.openSettings()
            }, modifier = Modifier.fillMaxWidth()) {
                Text("1. 打开 Android 设置")
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("接下来操作：", fontWeight = FontWeight.Bold)
                    Text("1. 点按“打开”启动设置。\n" +
                            "2. 关于头显 -> 连续点按“版本号”7-8 次。\n" +
                            "3. 系统 -> 开发者选项 -> 启用“无线 ADB”（始终允许）。")
                }
            }

            // --- Wireless ADB Pairing Section ---
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (pairingCompleted) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("2. 已通过无线 ADB 配对", fontWeight = FontWeight.Bold)
                        }
                        TextButton(onClick = { pairingCompleted = false }) {
                            Text("重新配对")
                        }
                    }
                } else {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("2. 通过无线 ADB 配对", fontWeight = FontWeight.Bold)
                        Text("在开发者选项 → 无线 ADB → “使用配对码配对设备”。输入屏幕上显示的端口和 6 位配对码。")
                        OutlinedTextField(
                            value = pairingPort,
                            onValueChange = { pairingPort = it.filter { c -> c.isDigit() } },
                            label = { Text("配对端口") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = pairingCode,
                            onValueChange = { pairingCode = it.filter { c -> c.isDigit() } },
                            label = { Text("配对码（6 位）") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                if (isProcessing) return@Button
                                val port = pairingPort.trim()
                                val code = pairingCode.trim()
                                if (port.isEmpty() || code.isEmpty()) {
                                    log("错误：请输入配对端口和配对码。")
                                    return@Button
                                }
                                isProcessing = true
                                scope.launch {
                                    val adbFile = actions.getAdbBinary()
                                    if (adbFile == null) {
                                        log("错误：在本地库中找不到 ADB 二进制文件。")
                                        isProcessing = false
                                        return@launch
                                    }
                                    log("正在与 127.0.0.1:$port 配对，配对码为 $code ...")
                                    val pairResult = executeAdb(adbFile, adbHomeDir, "pair", "127.0.0.1:$port", code)
                                    val pairOutput = pairResult.trim().ifEmpty { "配对命令没有输出。" }
                                    log(pairOutput)

                                    val paired = pairOutput.contains("Successfully paired", ignoreCase = true)
                                    if (paired) {
                                        pairingCompleted = true
                                        log("配对成功！现在用“无线调试”界面显示的 IP 地址和端口，设置下方的连接端口。")
                                    } else {
                                        log("配对可能已失败。请检查端口和配对码后重试。")
                                    }
                                    isProcessing = false
                                }
                            },
                            enabled = !isProcessing,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (isProcessing) "配对中…" else "配对设备")
                        }
                    }
                }
            }

            // --- Connection Port Section ---
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("3. 设置连接端口", fontWeight = FontWeight.Bold)
                    Text("在开发者选项 → 无线 ADB 中，查看“IP 地址和端口”一栏。")
                    OutlinedTextField(
                        value = devicePort,
                        onValueChange = { devicePort = it.filter { c -> c.isDigit() } },
                        label = { Text("连接端口") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Button(
                onClick = {
                    if (isProcessing) return@Button
                    if (devicePort.trim().isEmpty()) {
                        log("错误：请先输入“无线调试”界面上的连接端口。")
                        return@Button
                    }
                    isProcessing = true
                    scope.launch {
                        val adbFile = actions.getAdbBinary()
                        if (adbFile == null) {
                            log("错误：找不到二进制文件。")
                            isProcessing = false
                            return@launch
                        }

                        log("正在连接无线 ADB…")
                        val connectResult = executeAdb(adbFile, adbHomeDir, "connect", "127.0.0.1:$devicePort")
                        if (connectResult.isNotBlank()) log(connectResult.trim())

                        delay(2500)

                        val devicesResult = executeAdb(adbFile, adbHomeDir, "devices")
                        log("设备列表：\n${devicesResult.trim()}")
                        if (!devicesResult.contains("127.0.0.1:$devicePort\tdevice")) {
                            log("错误：未找到设备或设备未授权。请确认配对已完成，且无线 ADB 仍处于启用状态。")
                            isProcessing = false
                            return@launch
                        }

                        val tcpipResult = executeAdb(adbFile, adbHomeDir, "-s", "127.0.0.1:$devicePort", "tcpip", "5555")
                        if (tcpipResult.isNotBlank()) log(tcpipResult.trim())
                        delay(1500)

                        val reconnectResult = executeAdb(adbFile, adbHomeDir, "connect", "127.0.0.1:5555")
                        if (reconnectResult.isNotBlank()) log(reconnectResult.trim())

                        val fixedPortDevices = executeAdb(adbFile, adbHomeDir, "devices")
                        if (!fixedPortDevices.contains("127.0.0.1:5555\tdevice")) {
                            log("错误：切换后无法在端口 5555 重新连接。已中止。")
                            isProcessing = false
                            return@launch
                        }
                        devicePort = "5555"

                        executeAdb(adbFile, adbHomeDir, "-s", "127.0.0.1:$devicePort", "root")
                        delay(1500)

                        var identity = ""
                        val maxAttempts = 3
                        for (attempt in 1..maxAttempts) {
                            executeAdb(adbFile, adbHomeDir, "connect", "127.0.0.1:$devicePort")
                            identity = executeAdb(adbFile, adbHomeDir, "-s", "127.0.0.1:$devicePort", "shell", "whoami").trim()

                            if (identity == "root") break

                            log("第 $attempt/$maxAttempts 次尝试返回 '$identity'，正在重试…")
                            delay(1500)
                        }
                        log("当前用户：$identity")

                        if (identity == "root") {
                            hasRoot = true
                        } else {
                            hasRoot = false
                            log("警告：$maxAttempts 次尝试后仍未验证到 Root 权限。")
                        }

                        isProcessing = false

                        executeAdb(
                            adbFile, adbHomeDir, "-s", "127.0.0.1:$devicePort", "shell", "pm", "grant",
                            "com.veygax.eventhorizon", "android.permission.WRITE_SECURE_SETTINGS"
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isProcessing
            ) {
                Text(if (isProcessing) "处理中…" else "4. 提升权限")
            }

            Button(
                onClick = {
                    if (isProcessing) return@Button
                    isProcessing = true
                    scope.launch {
                        val adbFile = actions.getAdbBinary()
                        if (adbFile == null) {
                            log("错误：找不到 ADB 二进制文件。")
                            isProcessing = false
                            return@launch
                        }

                        val slotSuffix = executeAdb(adbFile, adbHomeDir, "-s", "127.0.0.1:$devicePort", "shell", "getprop", "ro.boot.slot_suffix").trim()
                        
                        if (slotSuffix != "_a" && slotSuffix != "_b") {
                            log("错误：无法确定有效的启动槽位。当前值：'$slotSuffix'")
                            isProcessing = false
                            return@launch
                        }
                        
                        log("当前启动槽位：$slotSuffix")
                        
                        val sourceBlock = "/dev/block/bootdevice/by-name/boot$slotSuffix"
                        val destDir = "/data/adb/eventhorizon"
                        val destFile = "$destDir/boot.img"

                        executeAdb(adbFile, adbHomeDir, "-s", "127.0.0.1:$devicePort", "shell", "mkdir", "-p", destDir)

                        val copyResult = executeAdb(adbFile, adbHomeDir, "-s", "127.0.0.1:$devicePort", "shell", "dd", "if=$sourceBlock", "of=$destFile")
                        if (copyResult.isNotBlank() && !copyResult.contains("records in")) log(copyResult.trim())
                        
                        val localPatchDir = actions.getMagiskPatcherDir()
                        if (localPatchDir == null) {
                            log("错误：准备 Magisk 修补文件失败。")
                            isProcessing = false
                            return@launch
                        }
                        
                        val remotePatchDir = "/data/adb/eventhorizon/magisk_patcher"

                        executeAdb(adbFile, adbHomeDir, "-s", "127.0.0.1:$devicePort", "shell", "mkdir", "-p", remotePatchDir)
                        
                        val pushResult = executeAdb(adbFile, adbHomeDir, "-s", "127.0.0.1:$devicePort", "push", localPatchDir.absolutePath, "/data/adb/eventhorizon/")
                        if (pushResult.contains("error", ignoreCase = true) || pushResult.contains("failed", ignoreCase = true)) {
                            log("推送文件到根目录时出错：$pushResult")
                        }

                        log("正在使用 Magisk 30.6 修补 boot 镜像…")
                        
                        val patchCmd = "cd $remotePatchDir && " +
                                "chmod 755 boot_patch.sh util_functions.sh init-ld magisk magiskboot magiskinit  && " +
                                "export KEEPVERITY=true && " +
                                "export KEEPFORCEENCRYPT=true && " +
                                "export MAGISKDIR=$remotePatchDir && " +
                                "./boot_patch.sh $destFile"
                        
                        val patchOutput = executeAdb(adbFile, adbHomeDir, "-s", "127.0.0.1:$devicePort", "shell", patchCmd)
                        
                        if (patchOutput.contains("- Repacking boot image")) {
                            val patchedImgPath = "$remotePatchDir/new-boot.img"
                            val patchedDestFile = "$destDir/patched_boot.img"
                            
                            log("正在将修补后的镜像移动到 $patchedDestFile")
                            executeAdb(adbFile, adbHomeDir, "-s", "127.0.0.1:$devicePort", "shell", "mv", patchedImgPath, patchedDestFile)
                            
                            val verifyOutput = executeAdb(adbFile, adbHomeDir, "-s", "127.0.0.1:$devicePort", "shell", "ls", "-lh", patchedDestFile).trim()
                            if (verifyOutput.contains("No such file")) {
                                log("错误：目标位置未找到修补后的镜像。")
                            } else {
                                log("成功！修补后的 boot 镜像已保存。")
                                log(verifyOutput)
                                
                                log("正在将修补后的镜像刷回 $sourceBlock…")
                                val flashResult = executeAdb(adbFile, adbHomeDir, "-s", "127.0.0.1:$devicePort", "shell", "dd", "if=$patchedDestFile", "of=$sourceBlock", "bs=4096", "conv=fsync")

                                if (flashResult.isNotBlank() && !flashResult.contains("records in")) {
                                    log("刷写过程中出现警告/错误：\n${flashResult.trim()}")
                                } else {
                                    log("已将 Magisk 成功刷入当前活动槽位！正在重启…")
                                    executeAdb(adbFile, adbHomeDir, "-s", "127.0.0.1:$devicePort", "reboot")
                                }
                            }
                        } else {
                            log("错误：Magisk 修补过程失败。")
                            log("输出：\n$patchOutput")
                        }

                        isProcessing = false
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isProcessing && hasRoot 
            ) {
                Text(
                    if (!hasRoot) "5. 修补 boot.img（需要 Root）" 
                    else if (isProcessing) "处理中…" 
                    else "5. 修补 boot.img"
                )
            }

            Text("ADB 日志：", style = MaterialTheme.typography.titleMedium)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                SelectionContainer {
                    Text(
                        text = logText,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.fillMaxSize().padding(12.dp).verticalScroll(logScrollState)
                    )
                }
            }
        }
    }
}

private suspend fun prepareMagiskPatcher(context: Context): File? = withContext(Dispatchers.IO) {
    try {
        val patchDir = File(context.cacheDir, "magisk_patcher")
        if (!patchDir.exists()) patchDir.mkdirs()

        val apkFile = File(context.cacheDir, "Magisk-v30.6.apk")

        if (!apkFile.exists()) {
            val magiskUrl = "https://github.com/topjohnwu/Magisk/releases/download/v30.6/Magisk-v30.6.apk"
            URL(magiskUrl).openStream().use { input ->
                FileOutputStream(apkFile).use { output ->
                    input.copyTo(output)
                }
            }
        }

        ZipFile(apkFile).use { zip ->
            val filesToExtract = mapOf(
                "assets/boot_patch.sh" to "boot_patch.sh",
                "assets/util_functions.sh" to "util_functions.sh",
                "assets/stub.apk" to "stub.apk",
                "lib/arm64-v8a/libinit-ld.so" to "init-ld",
                "lib/arm64-v8a/libmagisk.so" to "magisk",
                "lib/arm64-v8a/libmagiskboot.so" to "magiskboot",
                "lib/arm64-v8a/libmagiskinit.so" to "magiskinit"
            )

            filesToExtract.forEach { (zipPath, outName) ->
                val entry = zip.getEntry(zipPath) ?: throw Exception("Missing $zipPath in APK")
                zip.getInputStream(entry).use { input ->
                    FileOutputStream(File(patchDir, outName)).use { output ->
                        input.copyTo(output)
                    }
                }
            }
        }
        patchDir
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

private fun prepareAdbBinary(context: Context): File? {
    val adbFile = File(context.applicationInfo.nativeLibraryDir, "libadb.so")
    
    return try {
        if (adbFile.exists()) {
            adbFile
        } else {
            android.util.Log.e("AdbRootActivity", "Error: libadb.so not found in ${context.applicationInfo.nativeLibraryDir}")
            null
        }
    } catch (e: Exception) { 
        android.util.Log.e("AdbRootActivity", "Exception: ${e.message}")
        null 
    }
}

suspend fun executeAdb(adbFile: File, homeDir: String, vararg args: String): String = withContext(Dispatchers.IO) {
    var process: Process? = null
    try {
        val command = mutableListOf(adbFile.absolutePath)
        command.addAll(args)
        
        process = ProcessBuilder(command)
            .redirectErrorStream(true)
            .apply {
                environment()["HOME"] = homeDir
                environment()["TMPDIR"] = homeDir
            }
            .start()
            
        val output = process.inputStream.bufferedReader().use { it.readText() }
        process.waitFor()
        output
    } catch (e: Exception) { 
        "错误：${e.message}" 
    } finally {
        try {
            process?.inputStream?.close()
            process?.outputStream?.close()
            process?.errorStream?.close()
        } catch (e: Exception) {
            android.util.Log.e("AdbRootActivity", "Error closing streams: ${e.message}")
        }
        process?.destroy()
    }
}

@Preview(showBackground = true, name = "ADB Root Screen Preview")
@Composable
fun AdbRootScreenPreview() {
    val mockActions = object : AdbRootActions {
        override fun openSettings() {}
        override fun getAdbHomeDir() = "/mock/path/adb_keys"
        override fun getAdbBinary(): File? = null
        override suspend fun getMagiskPatcherDir(): File? = null
    }

    MaterialTheme {
        Surface {
            AdbRootScreen(onBack = {}, actions = mockActions)
        }
    }
}