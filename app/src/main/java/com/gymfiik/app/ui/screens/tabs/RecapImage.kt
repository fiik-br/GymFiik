package com.gymfiik.app.ui.screens.tabs

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Typeface
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withClip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.gymfiik.app.R
import com.gymfiik.app.domain.model.MonthlyRecap
import com.gymfiik.app.domain.model.RankingProgress
import com.gymfiik.app.ui.components.formatDecimalValue
import com.gymfiik.app.ui.util.rankTierLabel
import com.gymfiik.app.ui.util.rankingLevelLabel
import java.io.File
import java.io.FileOutputStream
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.pow

/** Dados pessoais que entram no cartão (nome, foto, moldura, título, cor). */
data class RecapIdentity(
    val displayName: String,
    val titleLabel: String?,
    val accentArgb: Int,
    val frameColorArgb: Int?,
    val photoPath: String?,
    val sexLabel: String,
)

/**
 * Gera o cartão PNG da retrospectiva mensal, desenhado à mão no Canvas:
 * gradiente do tema do usuário, foto com moldura, título, medalha atual,
 * grade de números, barras semanais, água e melhores cargas. Nada sai
 * do aparelho — o arquivo é gravado no cache e compartilhado/baixado.
 */
object RecapImageFactory {

    const val WIDTH = 1080
    const val HEIGHT = 1500

    fun fileName(month: YearMonth): String = "gymfiik-retrospectiva-$month.png"

    fun render(
        recap: MonthlyRecap,
        progress: RankingProgress,
        identity: RecapIdentity,
        accent: Color,
        locale: Locale = Locale.getDefault(),
        context: Context? = null,
    ): Bitmap {
        fun tr(id: Int, fallback: String): String =
            context?.getString(id) ?: fallback
        val bitmap = createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        // Um acento escuro (ex.: grafite) some no fundo: clareia para
        // um tom legível mantendo a identidade da cor escolhida.
        val accentArgb = ensureReadableAccent(accent.toArgb())
        val bg = Color(0xFF14151D).toArgb()
        val surface = Color(0xFF1E1F27).toArgb()
        val onSurface = Color(0xFFE2E1ED).toArgb()
        val muted = Color(0xFFC4C5D7).toArgb()
        val white = Color.White.toArgb()

        val pt = locale
        val monthLabel = recap.month.format(DateTimeFormatter.ofPattern("MMMM yyyy", pt))
            .replaceFirstChar { it.titlecase(pt) }

        // Fundo + brilho radial do acento no topo.
        canvas.drawColor(bg)
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = android.graphics.RadialGradient(
                WIDTH * 0.82f, HEIGHT * 0.06f, WIDTH * 0.85f,
                intArrayOf(withAlpha(accentArgb, 0x66), withAlpha(accentArgb, 0x00)),
                null,
                android.graphics.Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), glowPaint)

        // Cabeçalho.
        text(canvas, "GYMFIIK", x = 72f, y = 120f, size = 34f, color = accentArgb, bold = true, spacing = 6f)
        text(canvas, monthLabel, x = 72f, y = 196f, size = 64f, color = white, bold = true)
        text(canvas, tr(R.string.recap_title_suffix, "Retrospectiva do mês"), x = 72f, y = 248f, size = 32f, color = muted)

        // Cartão principal.
        val cardTop = 300f
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = surface }
        canvas.drawRoundRect(56f, cardTop, WIDTH - 56f, HEIGHT - 120f, 36f, 36f, cardPaint)

        // Foto com moldura + nome/título/nível.
        val photoCx = 168f
        val photoCy = cardTop + 128f
        val photoR = 74f
        val frameColor = identity.frameColorArgb ?: accentArgb
        if (identity.frameColorArgb != null) {
            val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 10f
                color = frameColor
            }
            canvas.drawCircle(photoCx, photoCy, photoR + 10f, ring)
        }
        val photoBitmap = identity.photoPath?.let { BitmapFactoryDecode(it) }
        if (photoBitmap != null) {
            val clip = android.graphics.Path().apply {
                addCircle(photoCx, photoCy, photoR, android.graphics.Path.Direction.CW)
            }
            canvas.withClip(clip) {
                val scale = maxOf(
                    (photoR * 2f) / photoBitmap.width,
                    (photoR * 2f) / photoBitmap.height,
                )
                val dw = photoBitmap.width * scale
                val dh = photoBitmap.height * scale
                drawBitmap(
                    photoBitmap,
                    photoCx - dw / 2f, photoCy - dh / 2f,
                    Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
                )
            }
        } else {
            val circle = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentArgb }
            canvas.drawCircle(photoCx, photoCy, photoR, circle)
            val initials = identity.displayName.trim().uppercase(pt)
                .split(" ").mapNotNull { it.firstOrNull() }.take(2).joinToString("")
                .ifBlank { "GF" }
            drawCentered(canvas, initials, photoCx, photoCy, 56f, white, bold = true)
        }

        val name = identity.displayName.ifBlank { tr(R.string.recap_athlete_fallback, "Atleta") }
        text(canvas, name, x = 292f, y = photoCy - 18f, size = 52f, color = white, bold = true)
        identity.titleLabel?.let { title ->
            text(canvas, title, x = 292f, y = photoCy + 30f, size = 30f, color = accentArgb, bold = true)
        }
        text(
            canvas,
            if (context != null) {
                context.getString(
                    R.string.recap_level_line,
                    rankingLevelLabel(context, progress.current),
                    identity.sexLabel,
                )
            } else {
                "Nível ${progress.current.label} · ${identity.sexLabel}"
            },
            x = 292f, y = photoCy + if (identity.titleLabel != null) 74f else 34f,
            size = 30f, color = muted,
        )

        // Medalha atual (disco gradiente) à direita.
        val medalCx = WIDTH - 168f
        val medalCy = cardTop + 128f
        val medalR = 66f
        val medalColorArgb = ensureReadableAccent(tierColorArgb(progress.current.tier))
        val medalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = android.graphics.RadialGradient(
                medalCx - medalR * 0.35f, medalCy - medalR * 0.35f, medalR * 1.4f,
                intArrayOf(withAlpha(medalColorArgb, 0xFF), withAlpha(medalColorArgb, 0x99)),
                null,
                android.graphics.Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(medalCx, medalCy, medalR, medalPaint)
        // Anel da faixa + número da divisão em branco forte.
        drawCentered(
            canvas,
            progress.current.division.toString(),
            medalCx, medalCy, 54f, white, bold = true,
        )
        text(
            canvas,
            context?.let { rankTierLabel(it, progress.current.tier) } ?: progress.current.tier.label,
            x = medalCx, y = medalCy + medalR + 40f, size = 26f, color = muted,
            align = Paint.Align.CENTER,
        )

        // Grade 2x3 de números.
        val gridTop = cardTop + 300f
        val colX = listOf(96f, (WIDTH / 2).toFloat() + 8f)
        val stats = listOf(
            tr(R.string.recap_workouts, "Treinos") to recap.sessions.toString(),
            tr(R.string.recap_active_days, "Dias ativos") to recap.activeDays.toString(),
            tr(R.string.recap_volume, "Volume") to formatVolume(recap.totalVolumeKg, pt),
            tr(R.string.recap_sets, "Séries") to recap.totalSets.toString(),
            tr(R.string.recap_tasks, "Tarefas") to recap.tasksCompleted.toString(),
            tr(R.string.recap_water_avg, "Água (média/dia)") to "${recap.averageWaterMl} ml",
        )
        stats.forEachIndexed { index, (label, value) ->
            val col = index % 2
            val row = index / 2
            val x = colX[col]
            val y = gridTop + row * 108f
            text(canvas, label.uppercase(pt), x = x, y = y, size = 24f, color = muted, bold = true, spacing = 2f)
            text(canvas, value, x = x, y = y + 52f, size = 46f, color = onSurface, bold = true)
        }

        // Barras semanais.
        var cursorY = gridTop + 3 * 108f + 44f
        text(canvas, tr(R.string.recap_weekly, "TREINOS POR SEMANA").uppercase(pt), x = 96f, y = cursorY, size = 24f, color = muted, bold = true, spacing = 2f)
        cursorY += 26f
        val weeks = recap.weeklySessions.ifEmpty { listOf(0) }
        val maxWeek = weeks.maxOrNull()?.coerceAtLeast(1) ?: 1
        val barAreaWidth = (WIDTH - 192).toFloat()
        val slot = barAreaWidth / weeks.size
        val barW = slot * 0.55f
        weeks.forEachIndexed { index, count ->
            val left = 96f + index * slot + (slot - barW) / 2f
            val barH = (110f * count / maxWeek).coerceAtLeast(6f)
            val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (count > 0) accentArgb else withAlpha(accentArgb, 0x44)
            }
            canvas.drawRoundRect(left, cursorY + 84f - barH, left + barW, cursorY + 84f, 10f, 10f, barPaint)
            drawCentered(canvas, count.toString(), left + barW / 2f, cursorY + 84f - barH - 12f, 26f, muted)
        }
        cursorY += 150f

        // Água + ficha mais treinada + comparação.
        val detailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = muted; textSize = 30f }
        canvas.drawText(
            tr(
                R.string.recap_water_line,
                "Água: ${recap.waterDaysOnGoal} ${if (recap.waterDaysOnGoal == 1) "dia" else "dias"} na meta · média ${recap.averageWaterMl} ml/dia",
            ).let { template ->
                if (context != null) {
                    context.getString(
                        R.string.recap_water_line,
                        recap.waterDaysOnGoal,
                        if (recap.waterDaysOnGoal == 1) tr(R.string.recap_day_word, "dia") else tr(R.string.recap_days_word, "dias"),
                        recap.averageWaterMl,
                    )
                } else {
                    template
                }
            },
            96f, cursorY, detailPaint,
        )
        cursorY += 48f
        recap.topTemplateName?.let { top ->
            canvas.drawText(
                if (context != null) context.getString(R.string.recap_top_routine, top)
                else "Ficha mais treinada: $top",
                96f, cursorY, detailPaint,
            )
            cursorY += 48f
        }
        if (recap.previousMonthSessions > 0) {
            val delta = recap.sessions - recap.previousMonthSessions
            val arrow = if (delta >= 0) "↑" else "↓"
            val line = if (context != null) {
                context.getString(
                    if (delta >= 0) R.string.recap_vs_up else R.string.recap_vs_down,
                    if (delta >= 0) delta else -delta,
                )
            } else if (delta >= 0) {
                "$arrow $delta vs. mês anterior"
            } else {
                "$arrow ${-delta} vs. mês anterior — mês que vem você retoma!"
            }
            canvas.drawText(line, 96f, cursorY, detailPaint)
            cursorY += 48f
        }
        if (recap.longestSessionMillis > 0) {
            canvas.drawText(
                if (context != null) {
                    context.getString(R.string.recap_longest, formatDuration(recap.longestSessionMillis))
                } else {
                    "Treino mais longo: ${formatDuration(recap.longestSessionMillis)}"
                },
                96f, cursorY, detailPaint,
            )
        }

        // Rodapé.
        text(canvas, tr(R.string.recap_footer, "GymFiik — seus treinos, no seu aparelho"), x = 72f, y = HEIGHT - 48f, size = 26f, color = muted)
        return bitmap
    }

    fun writePng(context: Context, bitmap: Bitmap, month: YearMonth): File {
        val directory = File(context.cacheDir, "recap_share").apply { mkdirs() }
        val file = File(directory, fileName(month))
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        return file
    }

    private fun withAlpha(argb: Int, alpha: Int): Int =
        (alpha shl 24) or (argb and 0x00FFFFFF)

    private fun BitmapFactoryDecode(path: String): Bitmap? =
        runCatching { android.graphics.BitmapFactory.decodeFile(path) }.getOrNull()

    private fun text(
        canvas: android.graphics.Canvas,
        value: String,
        x: Float,
        y: Float,
        size: Float,
        color: Int,
        bold: Boolean = false,
        align: Paint.Align = Paint.Align.LEFT,
        spacing: Float = 0f,
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = size
            textAlign = align
            isFakeBoldText = bold
            if (bold) typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = spacing / size
        }
        canvas.drawText(value, x, y, paint)
    }

    private fun drawCentered(
        canvas: android.graphics.Canvas,
        value: String,
        cx: Float,
        cy: Float,
        size: Float,
        color: Int,
        bold: Boolean = false,
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = size
            textAlign = Paint.Align.CENTER
            isFakeBoldText = bold
            if (bold) typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val fm = paint.fontMetrics
        canvas.drawText(value, cx, cy - (fm.ascent + fm.descent) / 2f, paint)
    }

    private fun formatVolume(valueKg: Double, locale: Locale = Locale.getDefault()): String =
        if (valueKg >= 1000) "${formatDecimalValue(valueKg / 1000, locale)} t"
        else "${formatDecimalValue(valueKg, locale)} kg"

    private fun formatDuration(millis: Long): String {
        val totalSeconds = millis / 1000
        val h = totalSeconds / 3600
        val m = (totalSeconds % 3600) / 60
        val s = totalSeconds % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
    }
    /** Clareia acentos escuros demais para o fundo do cartão. */
    private fun ensureReadableAccent(argb: Int): Int {
        fun luminance(c: Int): Double {
            fun ch(v: Int): Double {
                val x = v / 255.0
                return if (x <= 0.03928) x / 12.92 else ((x + 0.055) / 1.055).pow(2.4)
            }
            val r = ch((c shr 16) and 0xFF)
            val g = ch((c shr 8) and 0xFF)
            val b = ch(c and 0xFF)
            return 0.2126 * r + 0.7152 * g + 0.0722 * b
        }
        if (luminance(argb) >= 0.08) return argb
        var current = argb
        repeat(24) {
            val r = (((current shr 16) and 0xFF) + ((255 - ((current shr 16) and 0xFF)) * 0.08).toInt() + 1).coerceAtMost(255)
            val g = (((current shr 8) and 0xFF) + ((255 - ((current shr 8) and 0xFF)) * 0.08).toInt() + 1).coerceAtMost(255)
            val b = ((current and 0xFF) + ((255 - (current and 0xFF)) * 0.08).toInt() + 1).coerceAtMost(255)
            current = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            if (luminance(current) >= 0.08) return current
        }
        return current
    }

    private fun tierColorArgb(tier: com.gymfiik.app.domain.model.RankTier): Int = when (tier) {
        com.gymfiik.app.domain.model.RankTier.BRONZE -> 0xFFB08D57.toInt()
        com.gymfiik.app.domain.model.RankTier.PRATA -> 0xFF9AA3B2.toInt()
        com.gymfiik.app.domain.model.RankTier.OURO -> 0xFFE3B341.toInt()
        com.gymfiik.app.domain.model.RankTier.PLATINA -> 0xFF8AD8D0.toInt()
        com.gymfiik.app.domain.model.RankTier.DIAMANTE -> 0xFF7CC4FF.toInt()
    }

}