package com.lyrnox.flappydot

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.SystemClock
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * 老雅快跳 —— 原生 Canvas 实现，玩法与网页版一致：
 * 点按上扑 + 重力下落，穿手缝 +1，碰手/落地死，无排行榜，纯离线。
 */
class GameView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    companion object {
        const val STATE_TITLE = 0
        const val STATE_PLAYING = 1
        const val STATE_DEAD = 2
        const val HAND_FRAC = 0.38f
    }

    // ---------- 主题（跟随系统深浅色） ----------
    private val night: Boolean
        get() = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

    private object Day {
        const val bg = "#e9f4ff"; const val bg2 = "#fdeef6"
        const val ink = "#4a3b6b"; const val accent = "#f2669e"
        const val trail = "#ff7fae"; const val cardBg = "#fff9fc"
    }
    private object Night {
        const val bg = "#1c1633"; const val bg2 = "#141024"
        const val ink = "#f3ddf0"; const val accent = "#ff8fb3"
        const val trail = "#ff8fb3"; const val cardBg = "#221b3d"
    }

    // ---------- 素材 ----------
    private var headBmp: Bitmap? = null
    private var handTopBmp: Bitmap? = null
    private var handBottomBmp: Bitmap? = null
    private var grassBmp: Bitmap? = null
    private var phoneBmp: Bitmap? = null

    private val soundPool: SoundPool
    private var flapSoundId = 0

    private val prefs: SharedPreferences =
        context.getSharedPreferences("flappy-dot", Context.MODE_PRIVATE)

    // ---------- 尺寸（onSizeChanged 里计算） ----------
    private var s = 1f // 缩放系数 = H / 800
    private var birdR = 24f
    private var headD = 84f
    private var gravity = 0.45f
    private var flapV = -7.8f
    private var maxFall = 11f
    private var speed = 2.7f
    private var wallW = 74f
    private var groundH = 64f

    // ---------- 游戏状态 ----------
    private var state = STATE_TITLE
    private var birdY = 0f
    private var birdV = 0f
    private var birdX = 0f
    private var score = 0
    private var best = 0
    private var deadAt = 0L
    private val walls = mutableListOf<Wall>()
    private val trail = mutableListOf<Pair<Float, Float>>()

    // ---------- 背景装饰 ----------
    private val clouds = mutableListOf<Cloud>()
    private val petals = mutableListOf<Petal>()
    private var phonePhase = Random.nextFloat() * 6.28f

    private data class Wall(var x: Float, var gapY: Float, var gap: Float, var scored: Boolean = false)
    private data class Cloud(var x: Float, var y: Float, val sc: Float, val v: Float, val a: Float)
    private data class Petal(
        var x: Float, var y: Float, val sz: Float, val vy: Float,
        var ph: Float, var rot: Float, val vr: Float, val a: Float,
    )

    // ---------- 画笔 ----------
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val srcRect = Rect()
    private val dstRect = RectF()

    private val ticker = object : Runnable {
        override fun run() {
            val now = SystemClock.uptimeMillis()
            var dt = (now - lastTick) / 16.667f
            lastTick = now
            if (dt > 3f) dt = 3f
            if (dt < 0f) dt = 0f
            update(dt)
            invalidate()
            handler.postDelayed(this, 16)
        }
    }
    private var lastTick = 0L

    init {
        best = prefs.getInt("best", 0)
        val opts = BitmapFactory.Options().apply { inScaled = false }
        fun load(name: String): Bitmap? = try {
            context.assets.open(name).use { BitmapFactory.decodeStream(it, null, opts) }
        } catch (_: Exception) { null }
        headBmp = load("head.png")
        handTopBmp = load("hand-top.png")
        handBottomBmp = load("hand-bottom.png")
        grassBmp = load("grass.png")
        phoneBmp = load("phone.png")

        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder().setMaxStreams(4).setAudioAttributes(attrs).build()
        try {
            context.assets.openFd("flap.mp3").use { flapSoundId = soundPool.load(it, 1) }
        } catch (_: Exception) { }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        lastTick = SystemClock.uptimeMillis()
        handler.post(ticker)
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacks(ticker)
        soundPool.release()
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        s = h / 800f
        birdR = 24f * s; headD = 84f * s
        gravity = 0.45f * s; flapV = -7.8f * s; maxFall = 11f * s
        speed = 2.7f * s; wallW = 74f * s; groundH = 64f * s
        birdX = w * 0.32f
        initDecor()
        reset()
        state = STATE_TITLE
    }

    // ================= 逻辑 =================

    private fun gapSize() = max(170f * s, height * 0.28f)
    private fun spacing() = max(250f * s, width * 0.62f)

    private fun reset() {
        birdY = height * 0.42f
        birdV = 0f
        walls.clear()
        score = 0
        trail.clear()
        spawnWall(width + 80f * s)
    }

    private fun spawnWall(x: Float) {
        val gap = gapSize()
        val margin = 100f * s
        val gapY = margin + Random.nextFloat() * (height - groundH - margin * 2 - gap)
        walls.add(Wall(x, gapY, gap))
    }

    private fun press() {
        when (state) {
            STATE_TITLE -> startGame()
            STATE_PLAYING -> { birdV = flapV; playFlap() }
            STATE_DEAD -> {
                if (SystemClock.uptimeMillis() - deadAt > 350) startGame()
            }
        }
    }

    private fun startGame() {
        reset()
        state = STATE_PLAYING
    }

    private fun die() {
        if (state != STATE_PLAYING) return
        state = STATE_DEAD
        deadAt = SystemClock.uptimeMillis()
        if (score > best) {
            best = score
            prefs.edit().putInt("best", best).apply()
        }
    }

    private fun playFlap() {
        if (flapSoundId != 0) {
            try { soundPool.play(flapSoundId, 1f, 1f, 0, 0, 1f) } catch (_: Exception) { }
        }
    }

    private fun circleHitWall(cx: Float, cy: Float, r: Float,
                             wx: Float, wy: Float, ww: Float, wh: Float): Boolean {
        // 把圆心钳制到矩形范围内再测距（注意 coerceIn 参数顺序：被钳制的值在前）
        val nx = cx.coerceIn(wx, wx + ww)
        val ny = cy.coerceIn(wy, wy + wh)
        return (cx - nx) * (cx - nx) + (cy - ny) * (cy - ny) < r * r
    }

    private fun update(dt: Float) {
        updateDecor(dt)
        phonePhase += 0.035f * dt
        if (state != STATE_PLAYING) return

        birdV = min(birdV + gravity * dt, maxFall)
        birdY += birdV * dt

        trail.add(birdX to birdY)
        if (trail.size > 22) trail.removeAt(0)

        val sp = spacing()
        for (w in walls) w.x -= speed * dt
        if (walls.isNotEmpty() && walls[0].x < -wallW - 20 * s) walls.removeAt(0)
        if (walls.isEmpty() || walls.last().x < width - sp) spawnWall(width + 40f * s)

        for (w in walls) {
            if (!w.scored && w.x + wallW < birdX - birdR) { w.scored = true; score++ }
            val topH = w.gapY
            val botY = w.gapY + w.gap
            if (circleHitWall(birdX, birdY, birdR - 2 * s, w.x, -40 * s, wallW, topH + 40 * s) ||
                circleHitWall(birdX, birdY, birdR - 2 * s, w.x, botY, wallW, height.toFloat())
            ) { die(); break }
        }

        if (birdY < birdR) { birdY = birdR; birdV = 0f }
        if (birdY + birdR >= height - groundH) {
            birdY = height - groundH - birdR
            die()
        }
    }

    // ================= 背景装饰 =================

    private fun initDecor() {
        clouds.clear()
        val n = max(4, (width / 220f).toInt())
        repeat(n) {
            clouds.add(Cloud(
                x = Random.nextFloat() * (width + 320 * s) - 160 * s,
                y = Random.nextFloat() * height * 0.55f,
                sc = 0.6f + Random.nextFloat() * 0.9f,
                v = 0.15f + Random.nextFloat() * 0.3f,
                a = 0.35f + Random.nextFloat() * 0.3f,
            ))
        }
        petals.clear()
        val pn = max(14, (width / 26f).toInt())
        repeat(pn) { petals.add(newPetal(true)) }
    }

    private fun newPetal(anyY: Boolean) = Petal(
        x = Random.nextFloat() * width,
        y = if (anyY) Random.nextFloat() * height else -20f,
        sz = 5f + Random.nextFloat() * 7f,
        vy = 0.5f + Random.nextFloat() * 0.9f,
        ph = Random.nextFloat() * 6.28f,
        rot = Random.nextFloat() * 6.28f,
        vr = (Random.nextFloat() - 0.5f) * 0.05f,
        a = 0.3f + Random.nextFloat() * 0.35f,
    )

    private fun updateDecor(dt: Float) {
        for (c in clouds) {
            c.x -= c.v * s * dt
            if (c.x < -170 * c.sc * s) {
                c.x = width + 170 * c.sc * s
                c.y = Random.nextFloat() * height * 0.55f
            }
        }
        for (i in petals.indices) {
            val p = petals[i]
            p.ph += 0.02f * dt
            p.y += p.vy * s * dt
            p.x += cos(p.ph) * 0.6f * s * dt
            p.rot += p.vr * dt
            if (p.y > height + 20) petals[i] = newPetal(false)
        }
    }

    // ================= 绘制 =================

    override fun onDraw(canvas: Canvas) {
        val W = width.toFloat(); val H = height.toFloat()
        val n = night

        // 背景渐变
        val grad = LinearGradient(0f, 0f, 0f, H,
            Color.parseColor(if (n) Night.bg else Day.bg),
            Color.parseColor(if (n) Night.bg2 else Day.bg2),
            Shader.TileMode.CLAMP)
        paint.shader = grad
        canvas.drawRect(0f, 0f, W, H, paint)
        paint.shader = null

        for (c in clouds) drawCloud(canvas, c, n)

        // 右侧装饰手机（墙后面，纯摆设）
        drawDecoPhone(canvas, W, H, n)

        if (state == STATE_PLAYING || state == STATE_DEAD) {
            // 拖尾
            paint.color = Color.parseColor(if (n) Night.trail else Day.trail)
            for (i in trail.indices) {
                val (tx, ty) = trail[i]
                paint.alpha = ((i / trail.size.toFloat()) * 128).toInt()
                canvas.drawCircle(tx - (trail.size - i) * 1.2f * s, ty,
                    birdR * (i / trail.size.toFloat()) * 0.8f, paint)
            }
            paint.alpha = 255
        }

        if (state != STATE_TITLE) {
            for (w in walls) drawWalls(canvas, w)
        }

        // 地面草地
        val grass = grassBmp
        if (grass != null) {
            dstRect.set(0f, H - groundH, W, H)
            canvas.drawBitmap(grass, null, dstRect, null)
        } else {
            paint.color = Color.parseColor("#f6d9e8")
            canvas.drawRect(0f, H - groundH, W, H, paint)
        }
        paint.color = Color.parseColor(if (n) Night.accent else Day.accent)
        paint.alpha = 128
        canvas.drawRect(0f, H - groundH, W, 3f * s, paint)
        paint.alpha = 255

        when (state) {
            STATE_TITLE -> drawTitle(canvas, W, H, n)
            STATE_PLAYING, STATE_DEAD -> {
                // 大头
                val tilt = max(-0.35f, min(0.45f, birdV * 0.05f))
                canvas.save()
                canvas.translate(birdX, birdY)
                canvas.rotate(Math.toDegrees(tilt.toDouble()).toFloat())
                val hb = headBmp
                if (hb != null) {
                    dstRect.set(-headD / 2, -headD / 2, headD / 2, headD / 2)
                    canvas.drawBitmap(hb, null, dstRect, null)
                } else {
                    paint.color = Color.parseColor("#ff7fae")
                    canvas.drawCircle(0f, 0f, birdR, paint)
                }
                canvas.restore()

                // 分数
                textPaint.color = Color.parseColor(if (n) Night.ink else Day.ink)
                textPaint.textSize = min(W, H) * 0.11f
                textPaint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                canvas.drawText(score.toString(), W / 2, H * 0.08f, textPaint)

                if (state == STATE_DEAD &&
                    SystemClock.uptimeMillis() - deadAt > 350
                ) drawGameOver(canvas, W, H, n)
            }
        }

        for (p in petals) drawPetal(canvas, p, n)
    }

    private fun drawCloud(canvas: Canvas, c: Cloud, n: Boolean) {
        paint.color = Color.parseColor(if (n) "#8fa3cc" else "#ffffff")
        paint.alpha = (c.a * (if (n) 0.45f else 1f) * 255).toInt()
        val sc = c.sc * s
        canvas.drawCircle(c.x, c.y, 34 * sc, paint)
        canvas.drawCircle(c.x + 30 * sc, c.y - 12 * sc, 26 * sc, paint)
        canvas.drawCircle(c.x + 62 * sc, c.y, 30 * sc, paint)
        canvas.drawCircle(c.x + 30 * sc, c.y + 10 * sc, 30 * sc, paint)
        paint.color = Color.parseColor(if (n) "#ff8fb3" else "#ffc9de")
        paint.alpha = (c.a * (if (n) 0.25f else 0.45f) * 255).toInt()
        canvas.drawOval(c.x - 14 * sc, c.y + 4 * sc, c.x + 74 * sc, c.y + 28 * sc, paint)
        paint.alpha = 255
    }

    private fun drawPetal(canvas: Canvas, p: Petal, n: Boolean) {
        canvas.save()
        canvas.translate(p.x, p.y)
        canvas.rotate(Math.toDegrees(p.rot.toDouble()).toFloat())
        val sz = p.sz * s
        paint.color = Color.parseColor(if (n) "#e8a4c0" else "#ffb7d5")
        paint.alpha = (p.a * 255).toInt()
        canvas.drawOval(-sz, -sz * 0.62f, sz, sz * 0.62f, paint)
        paint.color = Color.WHITE
        paint.alpha = (p.a * 0.5f * 255).toInt()
        canvas.drawOval(-sz * 0.45f, -sz * 0.28f, sz * 0.45f, sz * 0.28f, paint)
        paint.alpha = 255
        canvas.restore()
    }

    private fun drawWalls(canvas: Canvas, w: Wall) {
        drawHandWall(canvas, w, true)
        drawHandWall(canvas, w, false)
    }

    private fun drawHandWall(canvas: Canvas, w: Wall, isTop: Boolean) {
        val img = (if (isTop) handTopBmp else handBottomBmp) ?: run {
            paint.color = Color.parseColor("#6f9fe0")
            if (isTop) canvas.drawRect(w.x, -40 * s, w.x + wallW, w.gapY, paint)
            else canvas.drawRect(w.x, w.gapY + w.gap, w.x + wallW, height.toFloat(), paint)
            return
        }
        val iw = img.width; val ih = img.height
        val handH = wallW * (HAND_FRAC * ih) / iw
        if (isTop) {
            val gapEdge = w.gapY
            srcRect.set(0, (ih * (1 - HAND_FRAC)).toInt(), iw, ih)
            dstRect.set(w.x, gapEdge - handH, w.x + wallW, gapEdge)
            canvas.drawBitmap(img, srcRect, dstRect, null)
            val sTop = -40f * s; val sBottom = gapEdge - handH
            if (sBottom > sTop) {
                srcRect.set(0, 0, iw, (ih * (1 - HAND_FRAC)).toInt())
                dstRect.set(w.x, sTop, w.x + wallW, sBottom)
                canvas.drawBitmap(img, srcRect, dstRect, null)
            }
        } else {
            val gapEdge = w.gapY + w.gap
            srcRect.set(0, 0, iw, (ih * HAND_FRAC).toInt())
            dstRect.set(w.x, gapEdge, w.x + wallW, gapEdge + handH)
            canvas.drawBitmap(img, srcRect, dstRect, null)
            val sTop = gapEdge + handH; val sBottom = height.toFloat()
            if (sBottom > sTop) {
                srcRect.set(0, (ih * HAND_FRAC).toInt(), iw, ih)
                dstRect.set(w.x, sTop, w.x + wallW, sBottom)
                canvas.drawBitmap(img, srcRect, dstRect, null)
            }
        }
    }

    /** 右侧装饰手机：纯摆设，自己飞，不跟大头跳，无碰撞 */
    private fun drawDecoPhone(canvas: Canvas, W: Float, H: Float, n: Boolean) {
        val img = phoneBmp ?: return
        val x = W - 84f * s + sin(phonePhase * 0.6f) * 12f * s
        val y = max(90f * s, min(H - groundH - 70f * s,
            H * 0.30f + sin(phonePhase) * H * 0.14f))
        // 速度线
        paint.color = Color.parseColor(if (n) Night.accent else Day.accent)
        paint.alpha = 102
        paint.strokeWidth = 3f * s
        paint.strokeCap = Paint.Cap.ROUND
        for (i in 0 until 3) {
            val ly = y - 18f * s + i * 18f * s + sin(phonePhase * 2 + i * 2) * 3f * s
            val lx = x - 46f * s - (i % 2) * 10f * s
            canvas.drawLine(lx - 22f * s, ly, lx, ly, paint)
        }
        paint.alpha = 255
        val pw = 58f * s
        val ph = pw * img.height / img.width
        canvas.save()
        canvas.translate(x, y)
        canvas.rotate(Math.toDegrees((-0.18 + sin(phonePhase * 1.3) * 0.08).toDouble()).toFloat())
        dstRect.set(-pw / 2, -ph / 2, pw / 2, ph / 2)
        canvas.drawBitmap(img, null, dstRect, null)
        canvas.restore()
    }

    private fun drawTitle(canvas: Canvas, W: Float, H: Float, n: Boolean) {
        val dp = resources.displayMetrics.density
        val t = SystemClock.uptimeMillis() / 1000f
        val bob1 = sin(t * 2.1f) * 10f * dp / 2.8f
        val bob2 = sin(t * 2.1f + 0.9f) * 10f * dp / 2.8f

        // 大头 + 手机：左右拉开
        val headD2 = (W * 0.38f).coerceIn(120f * dp, 190f * dp)
        val phoneW = (W * 0.19f).coerceIn(64f * dp, 104f * dp)
        val gap = 30f * dp
        val totalW = headD2 + gap + phoneW
        val cy = H * 0.30f
        val hb = headBmp
        if (hb != null) {
            dstRect.set(W / 2 - totalW / 2, cy - headD2 / 2 + bob1,
                W / 2 - totalW / 2 + headD2, cy + headD2 / 2 + bob1)
            // 阴影
            paint.setShadowLayer(24f * dp / 2.8f, 0f, 12f * dp / 2.8f, Color.parseColor("#59f2669e"))
            canvas.drawBitmap(hb, null, dstRect, paint)
            paint.clearShadowLayer()
        }
        val pb = phoneBmp
        if (pb != null) {
            val ph = phoneW * pb.height / pb.width
            dstRect.set(W / 2 + totalW / 2 - phoneW, cy - ph / 2 + bob2,
                W / 2 + totalW / 2, cy + ph / 2 + bob2)
            paint.setShadowLayer(20f * dp / 2.8f, 0f, 10f * dp / 2.8f, Color.parseColor("#596f9fe0"))
            canvas.drawBitmap(pb, null, dstRect, paint)
            paint.clearShadowLayer()
        }

        val ink = Color.parseColor(if (n) Night.ink else Day.ink)
        textPaint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        textPaint.color = ink
        textPaint.setShadowLayer(10f, 0f, 6f, Color.parseColor("#40f2669e"))
        textPaint.textSize = (W * 0.16f).coerceIn(60f * dp, 128f * dp)
        canvas.drawText("老雅快跳", W / 2, H * 0.52f, textPaint)
        textPaint.clearShadowLayer()
        textPaint.typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        textPaint.textSize = (W * 0.045f).coerceIn(16f * dp, 22f * dp)
        textPaint.alpha = 217
        canvas.drawText("老雅，冲冲冲，千万别落网了呀！嘻嘻", W / 2, H * 0.52f + textPaint.textSize * 2.2f, textPaint)
        textPaint.alpha = 255
    }

    private fun drawGameOver(canvas: Canvas, W: Float, H: Float, n: Boolean) {
        val dp = resources.displayMetrics.density
        val cardW = min(W * 0.8f, 330f * dp)
        val cardH = 300f * dp
        val left = (W - cardW) / 2
        val top = (H - cardH) / 2

        paint.setShadowLayer(28f, 0f, 14f, Color.parseColor("#2ef2669e"))
        paint.color = Color.parseColor(if (n) Night.cardBg else Day.cardBg)
        canvas.drawRoundRect(left, top, left + cardW, top + cardH, 20f * dp, 20f * dp, paint)
        paint.clearShadowLayer()
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f * dp
        paint.color = Color.parseColor(if (n) "#29f3ddf0" else "#33f2669e")
        canvas.drawRoundRect(left, top, left + cardW, top + cardH, 20f * dp, 20f * dp, paint)
        paint.style = Paint.Style.FILL

        val accent = Color.parseColor(if (n) Night.accent else Day.accent)
        val ink = Color.parseColor(if (n) Night.ink else Day.ink)
        var y = top + 52f * dp
        textPaint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        textPaint.color = accent
        textPaint.textSize = (W * 0.08f).coerceIn(30f * dp, 44f * dp)
        canvas.drawText("雅婷坠机了", W / 2, y, textPaint)
        y += 34f * dp
        textPaint.typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        textPaint.color = ink
        textPaint.alpha = 179
        textPaint.textSize = 15f * dp
        canvas.drawText("再来一次叭~", W / 2, y, textPaint)
        textPaint.alpha = 255
        y += 52f * dp
        textPaint.textSize = 18f * dp
        textPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("逃脱次数", left + 40f * dp, y, textPaint)
        textPaint.textAlign = Paint.Align.RIGHT
        textPaint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        textPaint.color = accent
        textPaint.textSize = 28f * dp
        canvas.drawText(score.toString(), left + cardW - 40f * dp, y, textPaint)
        y += 44f * dp
        textPaint.typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        textPaint.color = ink
        textPaint.textSize = 18f * dp
        textPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("最佳 BEST", left + 40f * dp, y, textPaint)
        textPaint.textAlign = Paint.Align.RIGHT
        textPaint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        textPaint.color = accent
        textPaint.textSize = 28f * dp
        canvas.drawText(best.toString(), left + cardW - 40f * dp, y, textPaint)
        textPaint.textAlign = Paint.Align.CENTER

        y += 56f * dp
        textPaint.typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        textPaint.color = ink
        textPaint.alpha = 160
        textPaint.textSize = 14f * dp
        canvas.drawText("点击任意处再来一次", W / 2, y, textPaint)
        textPaint.alpha = 255
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            press()
            return true
        }
        return super.onTouchEvent(event)
    }
}
