package com.arabicuieditor.data.storage

import com.arabicuieditor.data.model.CURRENT_SCHEMA_VERSION
import com.arabicuieditor.data.model.Platforms
import com.arabicuieditor.data.model.Project
import com.arabicuieditor.data.model.newId
import com.arabicuieditor.data.model.newProject
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * تخزين المشاريع محليًا. لكل مشروع مجلد خاص:
 *
 * ```
 * <root>/<projectId>/project.json      بيانات التصميم (JSON)
 * <root>/<projectId>/project.json.bak  آخر نسخة سليمة سابقة
 * <root>/<projectId>/resources/        الصور والموارد (ملفات منفصلة)
 * ```
 *
 * الكتابة ذرية: يُكتب ملف مؤقت ثم يُستبدل به الملف الأصلي، فلا يبقى ملف نصف مكتوب
 * إذا أُغلق التطبيق فجأة. عند القراءة نجرّب الأصلي ثم النسخة الاحتياطية ثم المؤقت.
 */
class ProjectRepository(private val root: File) {

    init {
        root.mkdirs()
    }

    @Synchronized
    fun create(
        name: String, firstScreenName: String, platform: String = Platforms.ANDROID, uiTech: String = "",
        windowsScreenName: String = firstScreenName
    ): Project {
        val project = newProject(cleanName(name), firstScreenName, platform = platform, uiTech = uiTech, windowsScreenName = windowsScreenName)
        write(project)
        return project
    }

    /** كل المشاريع السليمة، الأحدث تعديلًا أولًا. الملفات التالفة كليًا تُتجاهل. */
    @Synchronized
    fun list(): List<Project> =
        root.listFiles { f -> f.isDirectory }.orEmpty()
            .mapNotNull { load(it.name) }
            .sortedByDescending { it.updatedAt }

    @Synchronized
    fun load(id: String): Project? {
        if (!isValidId(id)) return null
        val main = projectFile(id)
        val candidates = listOf(main, File(main.path + ".bak"), File(main.path + ".tmp"))
        for (file in candidates) {
            if (!file.exists()) continue
            try {
                return ProjectJsonCodec.decode(file.readText(Charsets.UTF_8))
            } catch (_: Exception) {
                // ملف تالف أو من مخطط أحدث: جرّب المرشح التالي.
            }
        }
        return null
    }

    /** يحفظ المشروع ويحدّث وقت آخر تعديل. يعيد النسخة المحفوظة. */
    @Synchronized
    fun save(project: Project): Project {
        val saved = project.copy(
            schemaVersion = CURRENT_SCHEMA_VERSION,
            updatedAt = System.currentTimeMillis()
        )
        write(saved)
        return saved
    }

    @Synchronized
    fun rename(id: String, newName: String): Project? {
        val project = load(id) ?: return null
        return save(project.copy(name = cleanName(newName)))
    }

    /** ينسخ المشروع كاملًا بما فيه مجلد الموارد، بمعرّف جديد. */
    @Synchronized
    fun duplicate(id: String, newName: String): Project? {
        val source = load(id) ?: return null
        val now = System.currentTimeMillis()
        val copy = source.copy(id = newId(), name = cleanName(newName), createdAt = now, updatedAt = now)
        val sourceResources = resourcesDir(id)
        if (sourceResources.exists()) {
            sourceResources.copyRecursively(resourcesDir(copy.id), overwrite = true)
        }
        write(copy)
        return copy
    }

    /** يكتب نسخة كاملة (project.json + صور resources) كملف ZIP إلى [out]. يعيد false إن لم يوجد المشروع. */
    @Synchronized
    fun exportZip(id: String, out: java.io.OutputStream): Boolean {
        val project = load(id) ?: return false
        java.util.zip.ZipOutputStream(out).use { zip ->
            zip.putNextEntry(java.util.zip.ZipEntry(ZIP_PROJECT))
            zip.write(ProjectJsonCodec.encode(project).toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            resourcesDir(id).listFiles().orEmpty()
                .filter { it.isFile && isResourceName(it.name) }
                .forEach { f ->
                    zip.putNextEntry(java.util.zip.ZipEntry(ZIP_RES + f.name))
                    f.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
        }
        return true
    }

    /**
     * يستورد نسخة ZIP كاملة كمشروع جديد. يقبل فقط project.json وresources/<اسم صورة صالح>
     * (لا مسارات أخرى، فلا خطر اختراق المسارات) مع سقف للأحجام. يعيد null عند الفشل.
     */
    @Synchronized
    fun importZip(input: java.io.InputStream): Project? {
        var json: String? = null
        val images = LinkedHashMap<String, ByteArray>()
        var total = 0L
        try {
            java.util.zip.ZipInputStream(input).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    val name = entry.name
                    val accept = !entry.isDirectory && (name == ZIP_PROJECT ||
                        (name.startsWith(ZIP_RES) && isResourceName(name.removePrefix(ZIP_RES))))
                    if (!accept) { zip.closeEntry(); continue }
                    val bytes = readLimited(zip, MAX_ZIP_ENTRY) ?: return null
                    total += bytes.size
                    if (total > MAX_ZIP_TOTAL) return null
                    if (name == ZIP_PROJECT) json = String(bytes, Charsets.UTF_8)
                    else images[name.removePrefix(ZIP_RES)] = bytes
                    zip.closeEntry()
                }
            }
        } catch (_: Exception) {
            return null
        }
        val project = importJson(json ?: return null) ?: return null
        val dir = resourcesDir(project.id)
        dir.mkdirs()
        images.forEach { (n, b) -> File(dir, n).writeBytes(b) }
        return project
    }

    /** اسم ملف مورد مسموح في نسخة ZIP: صورة صالحة أو صوت مستورد. */
    private fun isResourceName(n: String) =
        com.arabicuieditor.data.model.ImageNames.isValid(n) || com.arabicuieditor.data.model.Sounds.isCustom(n)

    private fun readLimited(s: java.io.InputStream, max: Int): ByteArray? {
        val buf = java.io.ByteArrayOutputStream()
        val chunk = ByteArray(8192)
        while (true) {
            val n = s.read(chunk)
            if (n < 0) break
            buf.write(chunk, 0, n)
            if (buf.size() > max) return null
        }
        return buf.toByteArray()
    }

    /** يستورد مشروعًا من نص JSON (نسخة احتياطية) كمشروع جديد بمعرّف جديد. يعيد null إن كان النص غير صالح. */
    @Synchronized
    fun importJson(text: String): Project? {
        val decoded = try {
            ProjectJsonCodec.decode(text.trim())
        } catch (_: Exception) {
            return null
        }
        val now = System.currentTimeMillis()
        val project = decoded.copy(id = newId(), name = cleanName(decoded.name), createdAt = now, updatedAt = now)
        write(project)
        return project
    }

    /** ينشئ مشروعًا من ردّ شات (JSON مبسّط، انظر AiProject)؛ null إن لم يصلح. */
    @Synchronized
    fun importAi(reply: String, platform: String = Platforms.ANDROID, tech: String = ""): Project? {
        val project = com.arabicuieditor.data.ai.AiProject.parse(reply, platform = platform, tech = tech) ?: return null
        write(project)
        return project
    }

    @Synchronized
    fun delete(id: String): Boolean {
        if (!isValidId(id)) return false
        return projectDir(id).deleteRecursively()
    }

    private fun historyFile(id: String) = File(projectDir(id), "history.json")

    /** نص سجل التراجع المحفوظ أو null. */
    fun readHistory(id: String): String? {
        if (!isValidId(id)) return null
        val f = historyFile(id)
        return try { if (f.exists()) f.readText(Charsets.UTF_8) else null } catch (_: Exception) { null }
    }

    fun writeHistory(id: String, text: String) {
        if (!isValidId(id) || !projectDir(id).exists()) return
        val f = historyFile(id)
        val tmp = File(f.path + ".tmp")
        tmp.writeText(text, Charsets.UTF_8)
        if (!tmp.renameTo(f)) { f.writeText(text, Charsets.UTF_8); tmp.delete() }
    }

    fun resourcesDir(id: String): File = File(projectDir(id), "resources")

    // ---- داخلي ----

    private fun projectDir(id: String) = File(root, id)

    private fun projectFile(id: String) = File(projectDir(id), "project.json")

    private fun write(project: Project) {
        require(isValidId(project.id)) { "Invalid project id" }
        val dir = projectDir(project.id)
        dir.mkdirs()
        resourcesDir(project.id).mkdirs()

        val target = projectFile(project.id)
        val tmp = File(target.path + ".tmp")
        val backup = File(target.path + ".bak")

        FileOutputStream(tmp).use { out ->
            out.write(ProjectJsonCodec.encode(project).toByteArray(Charsets.UTF_8))
            out.fd.sync()
        }
        if (target.exists()) {
            target.copyTo(backup, overwrite = true)
        }
        try {
            Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE)
        } catch (_: Exception) {
            tmp.copyTo(target, overwrite = true)
            tmp.delete()
        }
    }

    private fun cleanName(raw: String): String {
        val name = raw.trim().take(MAX_NAME_LENGTH)
        require(name.isNotEmpty()) { "Project name must not be blank" }
        return name
    }

    private fun isValidId(id: String) = ID_REGEX.matches(id)

    companion object {
        const val MAX_NAME_LENGTH = 60
        private val ID_REGEX = Regex("^[A-Za-z0-9-]{8,64}$")
        private const val ZIP_PROJECT = "project.json"
        private const val ZIP_RES = "resources/"
        private const val MAX_ZIP_ENTRY = 30 * 1024 * 1024
        private const val MAX_ZIP_TOTAL = 200L * 1024 * 1024
    }
}
