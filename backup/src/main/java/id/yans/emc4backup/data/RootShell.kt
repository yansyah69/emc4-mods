package id.yans.emc4backup.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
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
            val outThread = Thread {
                process.inputStream.bufferedReader().use { reader ->
                    readLines(reader) { line ->
                        stdout.append(line).append('\n')
                        onLine(line)
                    }
                }
            }
            val errThread = Thread {
                process.errorStream.bufferedReader().use { reader ->
                    readLines(reader) { line ->
                        stderr.append(line).append('\n')
                    }
                }
            }
            outThread.start()
            errThread.start()
            val finished = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
            if (!finished) {
                process.destroyForcibly()
                outThread.join(1000)
                errThread.join(1000)
                return@withContext ShellResult(-1, stdout.toString().trim(), "Command timed out")
            }
            outThread.join(2000)
            errThread.join(2000)
            ShellResult(process.exitValue(), stdout.toString().trim(), stderr.toString().trim())
        } catch (e: Exception) {
            ShellResult(-1, "", e.message ?: "Root execution error")
        }
    }

    suspend fun installEngine(scriptBytes: ByteArray, destPath: String): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val tmp = File.createTempFile("emc4backup", ".sh")
                tmp.writeBytes(scriptBytes)
                val cmd = "mkdir -p ${shellQuote(File(destPath).parent ?: "/data/local/tmp")} && " +
                    "cat > ${shellQuote(destPath)} && chmod 0755 ${shellQuote(destPath)}"
                val process = ProcessBuilder("su", "-c", cmd).start()
                process.outputStream.use { os ->
                    tmp.inputStream().use { input -> input.copyTo(os) }
                    os.flush()
                }
                tmp.delete()
                val finished = process.waitFor(8000L, TimeUnit.MILLISECONDS)
                if (!finished) {
                    process.destroyForcibly()
                    return@withContext false
                }
                process.exitValue() == 0
            } catch (_: Exception) {
                false
            }
        }

    private fun runProcess(args: Array<String>, timeoutMs: Long): ShellResult {
        return try {
            val process = ProcessBuilder(*args).start()
            val finished = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
            if (!finished) {
                process.destroyForcibly()
                return ShellResult(-1, "", "Command timed out")
            }
            val out = process.inputStream.bufferedReader().use { it.readText() }.trim()
            val err = process.errorStream.bufferedReader().use { it.readText() }.trim()
            ShellResult(process.exitValue(), out, err)
        } catch (e: Exception) {
            ShellResult(-1, "", e.message ?: "Root execution error")
        }
    }

    private fun readLines(reader: BufferedReader, onLine: (String) -> Unit) {
        while (true) {
            val line = reader.readLine() ?: break
            onLine(line)
        }
    }
}
