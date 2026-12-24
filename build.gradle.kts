// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.ksp) apply false
}

// Car build: apply file deletions that the connector push cannot express.
// ci-deletions.txt lists repo-relative paths removed in 1.7.3 (YouTube + phone-only code).
if (System.getenv("GITHUB_ACTIONS") == "true") {
    val deletions = rootProject.file("ci-deletions.txt")
    if (deletions.isFile) {
        deletions.readLines().filter { it.isNotBlank() }.forEach { rel ->
            val f = rootProject.file(rel.trim())
            if (f.exists()) f.delete()
        }
    }
}

/**
 * 解析质量门禁脚本可用的 Python 命令。
 *
 * 不同平台的可执行名不同：Linux/macOS 通常是 `python3`，Windows 上往往只有 `python`。
 * 根项目无法直接引用 build-logic 的类（includedBuild 互相隔离），
 * 因此这里保留一份精简实现，逻辑与 build-logic 的 PythonLauncher 保持一致。
 */
fun resolvePythonCommand(): String {
    val override = sequenceOf("PYTHON", "PYTHON3")
        .mapNotNull { System.getenv(it)?.trim() }
        .firstOrNull { it.isNotEmpty() }
    if (override != null) return override

    val isWindows = System.getProperty("os.name").orEmpty()
        .contains("windows", ignoreCase = true)
    val candidates = if (isWindows) listOf("python", "python3") else listOf("python3", "python")
    val separator = if (isWindows) ";" else ":"
    val pathEntries = System.getenv("PATH").orEmpty()
        .split(separator)
        .filter { it.isNotBlank() }
    val extensions = if (isWindows) listOf("", ".exe", ".bat", ".cmd") else listOf("")

    return candidates.firstOrNull { candidate ->
        pathEntries.any { dir ->
            extensions.any { extension -> File(dir, "$candidate$extension").isFile }
        }
    } ?: candidates.first()
}

val verifyModuleBoundaries = tasks.register<Exec>("verifyModuleBoundaries") {
    group = "verification"
    description = "Check library dependency direction and owned source budgets."
    workingDir(rootDir)
    commandLine(resolvePythonCommand(), "-B", "tools_pub/quality/module_boundaries.py")
}

tasks.register("verifyModularization") {
    group = "verification"
    description = "Run app and library tests, combined CRAP coverage, lint and module boundary checks."
    dependsOn(verifyModuleBoundaries, ":app:verifyDomainDependencies", ":app:verifyCrap", ":app:lintDebug")
    dependsOn(gradle.includedBuild("build-logic").task(":convention:test"))
    rootProject.file("gradle/owned-modules.txt").readLines().filter { it.isNotBlank() }
        .forEach { dependsOn("$it:lintDebug") }
}


// CI diagnostics: capture log output (kotlin compile errors)
val ciCapturedLog = StringBuilder()
if (System.getenv("GITHUB_ACTIONS") == "true") {
    try {
        val loggingManager = (gradle as org.gradle.api.internal.GradleInternal).services
            .get(org.gradle.internal.logging.LoggingManagerInternal::class.java)
        loggingManager.addOutputEventListener { event ->
            try {
                val msg = event.toString()
                if (msg.contains("error", true) || msg.contains("e: ") || msg.contains("warning", true)) {
                    synchronized(ciCapturedLog) { ciCapturedLog.appendLine(msg.take(2000)) }
                }
            } catch (t: Throwable) {}
        }
    } catch (t: Throwable) { println("ci log capture unavailable: ${t.message}") }
}

// CI diagnostics: on failure, push error summary to ci-log branch (checkout token)
gradle.buildFinished {
    val failure = this.failure
    if (failure != null && System.getenv("GITHUB_ACTIONS") == "true") {
        try {
            val sb = StringBuilder()
            sb.appendLine("=== captured log")
            synchronized(ciCapturedLog) { sb.append(ciCapturedLog.toString().take(80000)) }
            var e: Throwable? = failure
            var depth = 0
            while (e != null && depth < 12) {
                sb.appendLine("=== cause $depth: ${e.javaClass.name}: ${e.message}")
                e.stackTrace.take(40).forEach { sb.appendLine("  at $it") }
                e = e.cause; depth++
            }
            // also collect kotlin compile error files if present
            rootDir.walkTopDown().maxDepth(6)
                .filter { it.isFile && (it.name.contains("kotlin") && it.extension == "log" || it.path.contains("reports") && it.extension == "txt") }
                .take(10).forEach { f ->
                    sb.appendLine("=== file ${f.relativeTo(rootDir)}")
                    sb.appendLine(f.readText().take(8000))
                }
            val logFile = File(rootDir, "ci-error.txt")
            logFile.writeText(sb.toString().take(120000))
            fun sh(vararg cmd: String) {
                ProcessBuilder(*cmd).directory(rootDir).redirectErrorStream(true).start().waitFor()
            }
            sh("git", "config", "user.email", "ci@local")
            sh("git", "config", "user.name", "ci")
            sh("git", "checkout", "-B", "ci-log")
            sh("git", "add", "-f", "ci-error.txt")
            sh("git", "commit", "-m", "ci error log")
            sh("git", "push", "-f", "origin", "ci-log")
        } catch (t: Throwable) {
            println("ci diagnostics failed: ${t.message}")
        }
    }
}
