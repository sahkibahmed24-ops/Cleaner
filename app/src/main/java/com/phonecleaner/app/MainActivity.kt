package com.phonecleaner.app

import android.Manifest
import android.app.Activity
import android.app.ActivityManager
import android.app.AlertDialog
import android.content.*
import android.content.pm.PackageManager
import android.net.Uri
import android.os.*
import android.provider.MediaStore
import android.provider.Settings
import android.text.format.Formatter
import android.view.Gravity
import android.widget.*
import androidx.documentfile.provider.DocumentFile
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var content: LinearLayout
    private lateinit var header: TextView
    private var bengali = false
    private var dark = true
    private var treeUri: Uri? = null
    private val prefs by lazy { getSharedPreferences("phone_cleaner", MODE_PRIVATE) }
    private val history get() = prefs.getString("history", "") ?: ""
    private val accent = 0xFF18BDF4.toInt()
    private val bg get() = if (dark) 0xFF07152E.toInt() else 0xFFF2F7FC.toInt()
    private val panel get() = if (dark) 0xFF10264A.toInt() else 0xFFFFFFFF.toInt()
    private val fg get() = if (dark) 0xFFF3F8FF.toInt() else 0xFF10213A.toInt()
    private val muted get() = if (dark) 0xFF9BB4D2.toInt() else 0xFF61758C.toInt()
    private val reqTree = 41
    private val reqMedia = 42

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        treeUri = prefs.getString("tree_uri", null)?.let(Uri::parse)
        buildShell()
        showHome()
    }

    private fun buildShell() {
        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
        }
        header = TextView(this).apply {
            text = "♛  PHONE CLEANER"
            textSize = 22f
            setTextColor(fg)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(20, 22, 16, 14)
            setBackgroundColor(panel)
        }
        outer.addView(header)

        val scroll = ScrollView(this)
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 14, 16, 28)
        }
        scroll.addView(content)
        outer.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(panel)
        }

        listOf("Home", "Clean", "Files", "Storage", "Settings").forEach { label ->
            val b = TextView(this).apply {
                text = label
                textSize = 12f
                gravity = Gravity.CENTER
                setTextColor(accent)
                setPadding(4, 15, 4, 15)
                setOnClickListener {
                    when (label) {
                        "Home" -> showHome()
                        "Clean" -> showCleaner()
                        "Files" -> showFiles()
                        "Storage" -> showStorage()
                        else -> showSettings()
                    }
                }
            }
            nav.addView(b, LinearLayout.LayoutParams(0, -2, 1f))
        }

        outer.addView(nav)
        setContentView(outer)
    }

    private fun reset(title: String) {
        header.text = "♛  PHONE CLEANER  ·  $title"
        content.removeAllViews()
        content.setBackgroundColor(bg)
    }

    private fun label(text: String, size: Float = 15f, color: Int = fg) {
        content.addView(TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(color)
            setPadding(4, 9, 4, 9)
        })
    }

    private fun card(title: String, subtitle: String = "", action: (() -> Unit)? = null) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 12, 16, 12)
            setBackgroundColor(panel)
        }

        box.addView(TextView(this).apply {
            text = title
            textSize = 16f
            setTextColor(fg)
        })

        if (subtitle.isNotEmpty()) {
            box.addView(TextView(this).apply {
                text = subtitle
                textSize = 12f
                setTextColor(muted)
                setPadding(0, 5, 0, 0)
            })
        }

        if (action != null) box.setOnClickListener { action() }

        val lp = LinearLayout.LayoutParams(-1, -2)
        lp.setMargins(0, 5, 0, 7)
        content.addView(box, lp)
    }

    private fun button(text: String, action: () -> Unit) {
        val b = Button(this).apply {
            this.text = text
            isAllCaps = false
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0xFF0867C9.toInt())
            setOnClickListener { action() }
        }

        val lp = LinearLayout.LayoutParams(-1, -2)
        lp.setMargins(0, 5, 0, 5)
        content.addView(b, lp)
    }

    private fun bytes(total: Long): String =
        Formatter.formatFileSize(this, total.coerceAtLeast(0))

    private fun storageLine(): String {
        val s = StatFs(Environment.getDataDirectory().path)
        val total = s.totalBytes
        val free = s.availableBytes
        return "Used ${bytes(total-free)}  ·  Free ${bytes(free)}  ·  Total ${bytes(total)}"
    }

    private fun ramLine(): String {
        val mi = ActivityManager.MemoryInfo()
        (getSystemService(ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(mi)
        return "RAM available: ${bytes(mi.availMem)} / ${bytes(mi.totalMem)}"
    }

    private fun showHome() {
        reset("DASHBOARD")
        label(
            if (bengali) "আপনার ফোন, এক জায়গায় নিয়ন্ত্রণ করুন"
            else "Your phone, one smart control center",
            14f,
            muted
        )

        card("📊  STORAGE OVERVIEW", storageLine())
        card("🧠  RAM INFORMATION", ramLine())
        card("🔋  BATTERY", batteryLine())

        button("⚡  ONE TAP SMART SCAN") { runSmartScan() }
        button("🧹  ONE TAP CLEAN") { showCleaner() }

        label("QUICK ACCESS", 13f, accent)

        val tools = listOf(
            "Smart Junk Cleaner" to ::showCleaner,
            "File Manager" to ::showFiles,
            "Storage Analyzer" to ::showStorage,
            "Photo & Video Cleaner" to ::showMedia,
            "App Manager" to ::showApps,
            "Device Information" to ::showDevice,
            "Cleaning History" to ::showHistory,
            "Recycle Bin" to ::showRecycle
        )

        tools.forEach { (name, fn) ->
            card("›  $name", "Open tool", fn)
        }
    }

    private fun batteryLine(): String {
        val i = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = i?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val temp = i?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
        val status = i?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1

        val charging =
            if (status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            ) "Charging" else "Not charging"

        return "${if (scale > 0) level * 100 / scale else level}%  ·  " +
                "${if (temp >= 0) "${temp / 10f}°C" else "Temperature unavailable"}  ·  $charging"
    }

    private fun runSmartScan() {
        val media = scanMedia()

        val junkNote =
            if (Build.VERSION.SDK_INT >= 30 && !Environment.isExternalStorageManager())
                "Android restricts app-wide junk scanning. Grant All files access or choose a folder in File Manager."
            else
                "Shared-storage scan completed. App-private caches are not cleared automatically."

        val report = "Scan complete\n\nImages/videos indexed: ${media.size}\n${storageLine()}\n\n$junkNote"

        AlertDialog.Builder(this)
            .setTitle("Smart Scan")
            .setMessage(report)
            .setPositiveButton("View Cleaner") { _, _ -> showCleaner() }
            .show()

        addHistory("Smart scan")
    }

    private fun showCleaner() {
        reset("SMART JUNK CLEANER")
        label("Safe cleaning only. Android protects many app caches and system files.")

        button("Find temporary / large files in chosen folder") { chooseFolder() }
        button("Find duplicate files (chosen folder)") { chooseFolder() }
        button("Find empty folders (chosen folder)") { chooseFolder() }
        button("Find APK files (chosen folder)") { chooseFolder() }
        button("Review media storage") { showMedia() }

        button("Request All Files Access (Android 11+)") {
            if (Build.VERSION.SDK_INT >= 30) {
                startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                )
            } else {
                requestStoragePermission()
            }
        }

        card(
            "Important Android limitation",
            "The app cannot silently delete other apps' private cache, protected Android/data files, or system files. Every deletion must be reviewed and confirmed."
        )
    }

    private fun requestStoragePermission() {
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(
                arrayOf(
                    Manifest.permission.READ_MEDIA_IMAGES,
                    Manifest.permission.READ_MEDIA_VIDEO,
                    Manifest.permission.READ_MEDIA_AUDIO
                ),
                reqMedia
            )
        } else {
            requestPermissions(
                arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE),
                reqMedia
            )
        }
    }

    private fun chooseFolder() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
        i.addFlags(
            Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
        )
        startActivityForResult(i, reqTree)
    }

    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == reqTree && resultCode == RESULT_OK) {
            data?.data?.let { uri ->
                contentResolver.takePersistableUriPermission(
                    uri,
                    data.flags and (
                            Intent.FLAG_GRANT_READ_URI_PERMISSION or
                                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                            )
                )

                treeUri = uri
                prefs.edit().putString("tree_uri", uri.toString()).apply()
                showFiles()
            }
        }
    }

    private fun showFiles() {
        reset("FILE MANAGER")
        label("Select a folder once. Access is limited to folders you grant through Android's file picker.")

        button("Choose internal storage / SD card folder") { chooseFolder() }

        button("Open Downloads picker") {
            val i = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                type = "*/*"
                addCategory(Intent.CATEGORY_OPENABLE)
            }
            startActivityForResult(i, 43)
        }

        val uri = treeUri

        if (uri == null) {
            card(
                "No folder selected",
                "Grant a folder to browse, search, copy, move, rename and delete files."
            )
            return
        }

        val dir = DocumentFile.fromTreeUri(this, uri)

        card("Current folder", dir?.uri?.lastPathSegment ?: uri.toString())

        dir?.listFiles()
            ?.sortedBy { it.name?.lowercase(Locale.getDefault()) }
            ?.forEach { f ->
                val name = f.name ?: "(unnamed)"

                card(
                    if (f.isDirectory) "📁  $name" else "📄  $name",
                    if (f.isDirectory) "Folder" else bytes(f.length())
                ) {
                    if (f.isDirectory) {
                        showDocumentChildren(f)
                    } else {
                        fileActions(f)
                    }
                }
            }
    }

    private fun showDocumentChildren(dir: DocumentFile) {
        reset("FOLDER")
        label(dir.name ?: "Folder")

        dir.listFiles().forEach { f ->
            card(
                (if (f.isDirectory) "📁 " else "📄 ") + (f.name ?: "Item"),
                bytes(f.length())
            ) {
                if (f.isDirectory) showDocumentChildren(f)
                else fileActions(f)
            }
        }
    }

    private fun fileActions(f: DocumentFile) {
        val choices = arrayOf(
            "Information",
            "Rename",
            "Delete (may be permanent)"
        )

        AlertDialog.Builder(this)
            .setTitle(f.name)
            .setItems(choices) { _, which ->
                when (which) {
                    0 -> {
                        AlertDialog.Builder(this)
                            .setMessage(
                                "Name: ${f.name}\n" +
                                        "Size: ${bytes(f.length())}\n" +
                                        "MIME: ${f.type}\n" +
                                        "Modified: ${f.lastModified()}"
                            )
                            .setPositiveButton("OK", null)
                            .show()
                    }

                    1 -> renameFile(f)
                    2 -> confirmDelete(f)
                }
            }
            .show()
    }

    private fun renameFile(f: DocumentFile) {
        val input = EditText(this).apply {
            setText(f.name ?: "")
        }

        AlertDialog.Builder(this)
            .setTitle("Rename")
            .setView(input)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Rename") { _, _ ->
                val ok = f.renameTo(input.text.toString().trim())
                Toast.makeText(
                    this,
                    if (ok) "Renamed" else "Rename failed",
                    Toast.LENGTH_SHORT
                ).show()
                showFiles()
            }
            .show()
    }

    private fun confirmDelete(f: DocumentFile) {
        AlertDialog.Builder(this)
            .setTitle("Delete ${f.name}?")
            .setMessage("This action may be permanent. Continue?")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ ->
                val ok = f.delete()

                Toast.makeText(
                    this,
                    if (ok) "Deleted" else "Delete failed",
                    Toast.LENGTH_SHORT
                ).show()

                if (ok) addHistory("Deleted ${f.name}")
                showFiles()
            }
            .show()
    }

    private data class MediaItem(
        val uri: Uri,
        val name: String,
        val size: Long,
        val type: String
    )

    private fun scanMedia(): List<MediaItem> {
        val result = mutableListOf<MediaItem>()

        val collections = listOf(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI to "image",
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI to "video"
        )

        for ((base, type) in collections) {
            val projection = arrayOf(
                MediaStore.MediaColumns._ID,
                MediaStore.MediaColumns.DISPLAY_NAME,
                MediaStore.MediaColumns.SIZE
            )

            try {
                contentResolver.query(
                    base,
                    projection,
                    null,
                    null,
                    "${MediaStore.MediaColumns.SIZE} DESC"
                )?.use { c ->
                    while (c.moveToNext()) {
                        val id = c.getLong(0)
                        val name = c.getString(1) ?: "Media"
                        val size = c.getLong(2)

                        result.add(
                            MediaItem(
                                Uri.withAppendedPath(base, id.toString()),
                                name,
                                size,
                                type
                            )
                        )
                    }
                }
            } catch (_: SecurityException) {
            }
        }

        return result
    }

    private fun showMedia() {
        reset("PHOTO & VIDEO CLEANER")

        val items = scanMedia()

        label(
            "Media indexed: ${items.size}. Similar / blurry detection is not enabled in this starter build; no image is deleted automatically."
        )

        button("Request photo & video permission") {
            requestStoragePermission()
        }

        items.take(100).forEach { m ->
            card(
                " ${if (m.type == "image") "🖼" else "▶"}  ${m.name}",
                "${m.type} · ${bytes(m.size)}"
            ) {
                AlertDialog.Builder(this)
                    .setTitle("Delete ${m.name}?")
                    .setMessage("This permanently deletes this media item from shared storage.")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Delete") { _, _ ->
                        try {
                            val n = contentResolver.delete(m.uri, null, null)

                            Toast.makeText(
                                this,
                                if (n > 0) "Deleted" else "Not deleted",
                                Toast.LENGTH_SHORT
                            ).show()

                            if (n > 0) addHistory("Deleted media ${m.name}")
                            showMedia()

                        } catch (e: Exception) {
                            Toast.makeText(
                                this,
                                "Android permission required: ${e.message}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                    .show()
            }
        }
    }

    private fun showStorage() {
        reset("STORAGE ANALYZER")

        val s = StatFs(Environment.getDataDirectory().path)
        val total = s.totalBytes
        val free = s.availableBytes
        val used = total - free

        card(
            "Internal storage",
            "Used ${bytes(used)}\nFree ${bytes(free)}\nTotal ${bytes(total)}"
        )

        card("Usage", "${if (total > 0) (used * 100 / total) else 0}% used")

        button("Find large photos / videos") { showMedia() }
        button("Analyze selected folder") { chooseFolder() }
        button("View installed apps storage") { showApps() }

        label(
            "External SD card and per-app storage values depend on device and Android version.",
            12f,
            muted
        )
    }

    private fun showApps() {
        reset("APP MANAGER")

        label("Installed apps. Android may hide some package details; app uninstall is always handled by the system.")

        val pm = packageManager

        val apps = pm.getInstalledApplications(0)
            .filter { pm.getLaunchIntentForPackage(it.packageName) != null }
            .sortedBy {
                pm.getApplicationLabel(it).toString()
                    .lowercase(Locale.getDefault())
            }

        apps.forEach { app ->
            val name = pm.getApplicationLabel(app).toString()

            card("📱  $name", app.packageName) {
                val opts = arrayOf(
                    "App information",
                    "Open app settings
