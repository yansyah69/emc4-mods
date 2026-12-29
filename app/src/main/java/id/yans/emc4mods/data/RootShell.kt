package id.yans.emc4mods.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit

data class ShellResult(
    val exitCode: Int,
    val stdout: String,
    val stderr: String
) {
    val isSuccess: Boolean get() = exitCode == 0
}

object RootShell {

    private fun shellQuote(value: String): String =
        "'" + value.replace("'", "'\\''") + "'"

    suspend fun exec(command: String, timeoutMs: Long = 5000L): ShellResult =
        withContext(Dispatchers.IO) {
            try {
                val process = ProcessBuilder("su", "-c", command).start()
                val finished = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
                if (!finished) {
                    process.destroyForcibly()
                    return@withContext ShellResult(-1, "", "Command timed out")
                }
                val out = process.inputStream.bufferedReader().use { it.readText() }.trim()
                val err = process.errorStream.bufferedReader().use { it.readText() }.trim()
                ShellResult(process.exitValue(), out, err)
            } catch (e: Exception) {
                ShellResult(-1, "", e.message ?: "Root execution error")
            }
        }

    suspend fun execNonRoot(vararg args: String, timeoutMs: Long = 3000L): ShellResult =
        withContext(Dispatchers.IO) {
            try {
                val process = ProcessBuilder(*args).start()
                val finished = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
                if (!finished) {
                    process.destroyForcibly()
                    return@withContext ShellResult(-1, "", "Timed out")
                }
                val out = process.inputStream.bufferedReader().use { it.readText() }.trim()
                val err = process.errorStream.bufferedReader().use { it.readText() }.trim()
                ShellResult(process.exitValue(), out, err)
            } catch (e: Exception) {
                ShellResult(-1, "", e.message ?: "Execution error")
            }
        }

    suspend fun isRootAvailable(): Boolean {
        val res = exec("id -u", timeoutMs = 2500L)
        return res.isSuccess && res.stdout.trim() == "0"
    }

    suspend fun readText(path: String): String? = withContext(Dispatchers.IO) {
        try {
            val f = File(path)
            if (f.exists() && f.canRead()) {
                return@withContext f.readText().trim()
            }
        } catch (_: Exception) {
            // Fall through to root read
        }
        val res = exec("cat ${shellQuote(path)} 2>/dev/null", timeoutMs = 2500L)
        if (res.isSuccess && res.stdout.isNotEmpty()) res.stdout else null
    }

    suspend fun writeFile(path: String, content: String, mode: String = "0644"): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val parent = File(path).parent ?: "/data/adb/emc4_mods"
                val tmpPath = "$path.tmp"
                val cmd = "mkdir -p ${shellQuote(parent)} && cat > ${shellQuote(tmpPath)} && chmod ${shellQuote(mode)} ${shellQuote(tmpPath)} && mv ${shellQuote(tmpPath)} ${shellQuote(path)}"
                val process = ProcessBuilder("su", "-c", cmd).start()
                process.outputStream.use { os ->
                    os.write(content.toByteArray(Charsets.UTF_8))
                    os.flush()
                }
                val finished = process.waitFor(5000L, TimeUnit.MILLISECONDS)
                if (!finished) {
                    process.destroyForcibly()
                    return@withContext false
                }
                process.exitValue() == 0
            } catch (_: Exception) {
                false
            }
        }

    suspend fun getProp(name: String, fallback: String = "-"): String {
        val res = execNonRoot("getprop", name)
        return if (res.isSuccess && res.stdout.isNotBlank()) res.stdout.trim() else fallback
    }
}
