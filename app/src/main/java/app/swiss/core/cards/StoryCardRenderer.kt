package app.swiss.core.cards

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.widget.Toast
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import app.swiss.core.designsystem.SwissColors
import app.swiss.feature.habits.domain.CheckKind
import app.swiss.feature.spend.domain.NamedTotal
import java.io.File
import java.io.FileOutputStream

object StoryCardRenderer {
    private const val WIDTH = 1080
    private const val HEIGHT = 1920
    private const val PAD = 96f

    fun shareSpendReceipt(
        context: Context,
        colors: SwissColors,
        monthLabel: String,
        spentText: String,
        incomeText: String,
        netText: String,
        budgetRatio: Float?,
        budgetLabel: String?,
        topCategories: List<Pair<String, String>>,
        categoryRatios: List<Float>,
    ) {
        val bmp = createBase(colors, "SPEND RECEIPT", monthLabel) { canvas, ink, muted, hairline ->
            var y = 430f

            drawLabel(canvas, "TOTAL SPENT", PAD, y, muted)
            y += 116f
            drawBigNumeral(canvas, spentText, PAD, y, ink)
            y += 96f

            drawHairline(canvas, y, hairline)
            y += 68f

            drawKeyValue(canvas, "INCOME", incomeText, y, muted, ink)
            y += 68f
            drawKeyValue(canvas, "NET", netText, y, muted, ink)
            y += 72f

            if (budgetRatio != null && budgetLabel != null) {
                drawProgressBar(canvas, PAD, y, WIDTH - PAD * 2, budgetRatio, hairline, ink)
                y += 46f
                drawBody(canvas, budgetLabel, PAD, y, muted, 30f)
                y += 76f
            }

            if (topCategories.isNotEmpty()) {
                drawHairline(canvas, y, hairline)
                y += 64f
                drawLabel(canvas, "TOP CATEGORIES", PAD, y, muted)
                y += 64f
                topCategories.take(5).forEachIndexed { idx, (name, amt) ->
                    drawKeyValue(canvas, name, amt, y, ink, ink)
                    y += 28f
                    drawProgressBar(
                        canvas,
                        PAD,
                        y,
                        WIDTH - PAD * 2,
                        categoryRatios.getOrElse(idx) { 0f },
                        hairline,
                        ink,
                    )
                    y += 68f
                }
            }
        }
        shareBitmap(context, bmp, "swiss-spend-receipt.png", "Share Spend Receipt")
    }

    fun shareHabitStreak(
        context: Context,
        colors: SwissColors,
        habitName: String,
        currentStreak: Int,
        bestStreak: Int,
        weeklyRatePercent: Int,
        last7Kinds: List<CheckKind?>,
    ) {
        val bmp = createBase(colors, "HABIT STREAK", habitName) { canvas, ink, muted, hairline ->
            var y = 540f
            drawBigNumeral(canvas, "$currentStreak", PAD, y, ink, size = 210f)
            y += 88f
            drawSerif(canvas, if (currentStreak == 1) "day streak" else "days streak", PAD, y, muted, 54f)
            y += 130f

            drawHairline(canvas, y, hairline)
            y += 84f
            drawKeyValue(canvas, "BEST STREAK", "$bestStreak days", y, muted, ink)
            y += 76f
            drawKeyValue(canvas, "WEEKLY RATE", "$weeklyRatePercent%", y, muted, ink)
            y += 120f

            drawLabel(canvas, "LAST 7 DAYS", PAD, y, muted)
            y += 76f

            val spacing = (WIDTH - PAD * 2) / 7f
            val radius = 32f
            last7Kinds.take(7).forEachIndexed { idx, kind ->
                val cx = PAD + idx * spacing + spacing / 2f
                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = when (kind) {
                        CheckKind.DONE -> ink
                        CheckKind.FREEZE -> hairline
                        null -> colors.surface.toArgb()
                    }
                }
                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 4f
                    color = if (kind != null) ink else hairline
                }
                canvas.drawCircle(cx, y, radius, fillPaint)
                canvas.drawCircle(cx, y, radius, strokePaint)
            }
        }
        shareBitmap(context, bmp, "swiss-habit-streak.png", "Share Habit Streak")
    }

    fun shareDailySnapshot(
        context: Context,
        colors: SwissColors,
        dateLabel: String,
        moodLabel: String?,
        tasksSummary: String,
        habitsSummary: String,
        focusSummary: String,
        spendSummary: String,
    ) {
        val bmp = createBase(colors, "DAILY SNAPSHOT", dateLabel) { canvas, ink, muted, hairline ->
            var y = 460f
            if (moodLabel != null) {
                drawLabel(canvas, "VIBE", PAD, y, muted)
                y += 76f
                drawSerif(canvas, moodLabel, PAD, y, ink, 72f)
                y += 100f
                drawHairline(canvas, y, hairline)
                y += 80f
            }
            val rows = listOf(
                "TASKS" to tasksSummary,
                "HABITS" to habitsSummary,
                "FOCUS" to focusSummary,
                "SPEND" to spendSummary,
            )
            rows.forEach { (k, v) ->
                drawLabel(canvas, k, PAD, y, muted)
                y += 66f
                drawBody(canvas, v, PAD, y, ink, 48f)
                y += 96f
                drawHairline(canvas, y, hairline)
                y += 76f
            }
        }
        shareBitmap(context, bmp, "swiss-daily-snapshot.png", "Share Daily Snapshot")
    }

    fun shareMonthlyWrapped(
        context: Context,
        colors: SwissColors,
        monthLabel: String,
        topMood: String,
        spentText: String,
        focusText: String,
        tasksCompleted: Int,
        habitCheckIns: Int,
        notesWritten: Int,
    ) {
        val bmp = createBase(colors, "MONTHLY WRAPPED", monthLabel) { canvas, ink, muted, hairline ->
            var y = 460f
            val metrics = listOf(
                "TOP VIBE" to topMood,
                "TOTAL SPENT" to spentText,
                "FOCUS TIME" to focusText,
                "TASKS DONE" to "$tasksCompleted",
                "HABIT CHECK-INS" to "$habitCheckIns",
                "NOTES WRITTEN" to "$notesWritten",
            )
            metrics.forEach { (k, v) ->
                drawKeyValue(canvas, k, v, y, muted, ink, valueSize = 44f)
                y += 68f
                drawHairline(canvas, y, hairline)
                y += 96f
            }
        }
        shareBitmap(context, bmp, "swiss-monthly-wrapped.png", "Share Monthly Wrapped")
    }

    private fun createBase(
        colors: SwissColors,
        kicker: String,
        headline: String,
        body: (Canvas, ink: Int, muted: Int, hairline: Int) -> Unit,
    ): Bitmap {
        val bmp = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val bg = colors.background.toArgb()
        val ink = colors.ink.toArgb()
        val muted = colors.inkMuted.toArgb()
        val hairline = colors.hairline.toArgb()

        canvas.drawColor(bg)

        // Outer hairline frame
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = hairline
        }
        canvas.drawRoundRect(RectF(40f, 40f, WIDTH - 40f, HEIGHT - 40f), 32f, 32f, framePaint)

        drawLabel(canvas, kicker, PAD, 170f, muted)
        drawSerif(canvas, headline, PAD, 270f, ink, 78f)
        drawHairline(canvas, 330f, hairline)

        body(canvas, ink, muted, hairline)

        // Footer
        drawHairline(canvas, HEIGHT - 180f, hairline)
        drawLabel(canvas, "TRACKED OFFLINE WITH SWISS", PAD, HEIGHT - 110f, muted)

        return bmp
    }

    private fun drawLabel(canvas: Canvas, text: String, x: Float, y: Float, color: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = 30f
            letterSpacing = 0.14f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(text, x, y, p)
    }

    private fun drawSerif(canvas: Canvas, text: String, x: Float, y: Float, color: Int, size: Float) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = size
            typeface = Typeface.SERIF
        }
        canvas.drawText(text.take(28), x, y, p)
    }

    private fun drawBigNumeral(canvas: Canvas, text: String, x: Float, y: Float, color: Int, size: Float = 112f) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = size
            typeface = Typeface.SERIF
            fontFeatureSettings = "tnum, lnum"
        }
        canvas.drawText(text, x, y, p)
    }

    private fun drawBody(canvas: Canvas, text: String, x: Float, y: Float, color: Int, size: Float) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = size
            typeface = Typeface.SANS_SERIF
            fontFeatureSettings = "tnum"
        }
        canvas.drawText(text, x, y, p)
    }

    private fun drawKeyValue(
        canvas: Canvas,
        key: String,
        value: String,
        y: Float,
        keyColor: Int,
        valColor: Int,
        valueSize: Float = 36f,
    ) {
        val kp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = keyColor
            textSize = 32f
            typeface = Typeface.SANS_SERIF
        }
        val vp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = valColor
            textSize = valueSize
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            fontFeatureSettings = "tnum"
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(key, PAD, y, kp)
        canvas.drawText(value, WIDTH - PAD, y, vp)
    }

    private fun drawHairline(canvas: Canvas, y: Float, color: Int) {
        val p = Paint().apply {
            this.color = color
            strokeWidth = 2.5f
        }
        canvas.drawLine(PAD, y, WIDTH - PAD, y, p)
    }

    private fun drawProgressBar(
        canvas: Canvas,
        x: Float,
        y: Float,
        width: Float,
        ratio: Float,
        trackColor: Int,
        fillColor: Int,
    ) {
        val h = 14f
        val track = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = trackColor }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fillColor }
        canvas.drawRoundRect(RectF(x, y, x + width, y + h), h / 2f, h / 2f, track)
        val clamped = ratio.coerceIn(0f, 1f)
        if (clamped > 0f) {
            canvas.drawRoundRect(RectF(x, y, x + width * clamped, y + h), h / 2f, h / 2f, fill)
        }
    }

    private fun shareBitmap(context: Context, bmp: Bitmap, fileName: String, chooserTitle: String) {
        runCatching {
            require(bmp.width > 0 && bmp.height > 0) { "Empty card bitmap" }
            val dir = File(context.cacheDir, "cards").apply { mkdirs() }
            val file = File(dir, fileName)
            try {
                FileOutputStream(file).use { out ->
                    check(bmp.compress(Bitmap.CompressFormat.PNG, 100, out)) { "PNG compression failed" }
                    out.flush()
                }
            } finally {
                bmp.recycle()
            }
            check(file.exists() && file.length() > 0L) { "Card PNG file not written" }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = ClipData.newRawUri(fileName, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, chooserTitle).apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }.onFailure {
            if (!bmp.isRecycled) bmp.recycle()
            Toast.makeText(context, "Could not generate share card", Toast.LENGTH_SHORT).show()
        }
    }
}
