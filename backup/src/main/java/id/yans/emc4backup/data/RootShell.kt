package id.yans.emc4backup.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

data class ShellResult(
    val exitCode: Int,
    val stdout: String,
    val stderr: String
) {
    val isSuccess: Boolean get() = exitCode == 0
}

object RootShell {

    fun shellQuote(value: String): String =
        "'" + value.replace("'", "'\\''") + "'"

    suspend fun exec(command: String, timeoutMs: Long = 8000L): ShellResult =
        withContext(Dispatchers.IO) {
            runProcess(arrayOf("su", "-c", command), timeoutMs)
        }

    suspend fun isRootAvailable(): Boolean {
        val res = exec("id -u", timeoutMs = 4000L)
        return res.isSuccess && res.stdout.trim() == "0"
    }

    suspend fun stream(
        command: String,
        timeoutMs: Long,
        onLine: (String) -> Unit
    ): ShellResult = withContext(Dispatchers.IO) {
        try {
            val process = ProcessBuilder("su", "-c", command)
                .redirectErrorStream(false)
                .start()
            val stdout = StringBuilder()
            val stderr = StringBuilder()
            val outThread = thread(name = "emc4-su-out", isDaemon = true) {
                drain(process.inputStream.bufferedReader(), stdout) { line ->
                    try {
                        onLine(line)
                    } catch (e: Exception) {
                        synchronized(stderr) {
                            stderr.append("callback: ").append(e.message ?: e.javaClass.simpleName).append('\n')
                        }
                        AppLog.error("shell", message = "Callback output gagal: ${e.message ?: e.javaClass.simpleName}")
                    }
                }
            }
            val errThread = thread(name = "emc4-su-err", isDaemon = true) {
                drain(process.errorStream.bufferedReader(), stderr, null)
            }
            val finished = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
            if (!finished) {
                process.destroyForcibly()
                outThread.join(1000)
                errThread.join(1000)
                return@withContext ShellResult(-1, stdout.toString().trim(), "Command timed out")
            }
            outThread.join(4000)
            errThread.join(4000)
            ShellResult(process.exitValue(), stdout.toString().trim(), stderr.toString().trim())
        } catch (e: Exception) {
            AppLog.error("shell", message = e.message ?: "Root execution error")
            ShellResult(-1, "", e.message ?: "Root execution error")
        }
    }

    suspend fun installEngine(scriptBytes: ByteArray, destPath: String): Boolean =
        withContext(Dispatchers.IO) {
            var tmp: File? = null
            try {
                tmp = File.createTempFile("emc4backup", ".sh")
                tmp.writeBytes(scriptBytes)
                val cmd = "mkdir -p ${shellQuote(File(destPath).parent ?: "/data/local/tmp")} && " +
                    "cat > ${shellQuote(destPath)} && chmod 0755 ${shellQuote(destPath)}"
                val process = ProcessBuilder("su", "-c", cmd).start()
                val drainOut = thread(isDaemon = true) { process.inputStream.bufferedReader().readText() }
                val drainErr = thread(isDaemon = true) { process.errorStream.bufferedReader().readText() }
                process.outputStream.use { os ->
                    tmp.inputStream().use { input -> input.copyTo(os) }
                    os.flush()
                }
                val finished = process.waitFor(8000L, TimeUnit.MILLISECONDS)
                drainOut.join(1000)
                drainErr.join(1000)
                if (!finished) {
                    process.destroyForcibly()
                    return@withContext false
                }
                process.exitValue() == 0
            } catch (e: Exception) {
                AppLog.error("engine", message = "Gagal memasang engine: ${e.message ?: "error"}")
                false
            } finally {
                tmp?.delete()
            }
        }

    suspend fun writeFile(path: String, content: String): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val tmp = "$path.tmp"
                val cmd = "cat > ${shellQuote(tmp)} && mv ${shellQuote(tmp)} ${shellQuote(path)}"
                val process = ProcessBuilder("su", "-c", cmd).start()
                val drainOut = thread(isDaemon = true) { process.inputStream.bufferedReader().readText() }
                val drainErr = thread(isDaemon = true) { process.errorStream.bufferedReader().readText() }
                process.outputStream.use { os ->
                    os.write(content.toByteArray(Charsets.UTF_8))
                    os.flush()
                }
                val finished = process.waitFor(8000L, TimeUnit.MILLISECONDS)
                drainOut.join(1000)
                drainErr.join(1000)
                if (!finished) {
                    process.destroyForcibly()
                    return@withContext false
                }
                process.exitValue() == 0
            } catch (e: Exception) {
                AppLog.error("shell", message = "Gagal menulis $path: ${e.message ?: "error"}")
                false
            }
        }

    private fun runProcess(args: Array<String>, timeoutMs: Long): ShellResult {
        return try {
            val process = ProcessBuilder(*args).start()
            val stdout = StringBuilder()
            val stderr = StringBuilder()
            val outThread = thread(isDaemon = true) {
                drain(process.inputStream.bufferedReader(), stdout, null)
            }
            val errThread = thread(isDaemon = true) {
                drain(process.errorStream.bufferedReader(), stderr, null)
            }
            val finished = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
            if (!finished) {
                process.destroyForcibly()
                outThread.join(1000)
                errThread.join(1000)
                return ShellResult(-1, stdout.toString().trim(), "Command timed out")
            }
            outThread.join(2000)
            errThread.join(2000)
            ShellResult(process.exitValue(), stdout.toString().trim(), stderr.toString().trim())
        } catch (e: Exception) {
            ShellResult(-1, "", e.message ?: "Root execution error")
        }
    }

    private fun drain(
        reader: BufferedReader,
        sink: StringBuilder,
        onLine: ((String) -> Unit)?
    ) {
        reader.use {
            while (true) {
                val line = it.readLine() ?: break
                synchronized(sink) {
                    sink.append(line).append('\n')
                }
                onLine?.invoke(line)
            }
        }
    }
}
