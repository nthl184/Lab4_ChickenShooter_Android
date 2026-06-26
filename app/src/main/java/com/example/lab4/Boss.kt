package com.example.lab4

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF

// Ex 7: Lớp Boss đại diện cho enemy lớn
class Boss(
    var x: Float,
    var y: Float,

    // Ex 7: Boss di chuyển trái/phải bằng speedX
    private var speedX: Float,

    private val bitmap: Bitmap,

    // Ex 7: Boss có nhiều máu hơn enemy thường
    var health: Int = 30
) {
    val width: Float = bitmap.width.toFloat()
    val height: Float = bitmap.height.toFloat()

    // Hitbox của Boss để kiểm tra va chạm với đạn
    private val rect: RectF = RectF(x, y, x + width, y + height)

    private val maxHealth: Int = health

    private val healthBackgroundPaint = Paint().apply {
        color = Color.GRAY
    }

    private val healthPaint = Paint().apply {
        color = Color.RED
    }

    // Ex 7: Boss chỉ di chuyển ngang, cố định gần phía trên màn hình
    fun update(screenWidth: Int) {
        x += speedX

        // Khi chạm mép trái hoặc phải thì Boss đổi hướng
        if (x <= 0 || x + width >= screenWidth) {
            speedX = -speedX
        }

        rect.set(x, y, x + width, y + height)
    }

    fun draw(canvas: Canvas) {
        // Vẽ hình Boss
        canvas.drawBitmap(bitmap, null, rect, null)

        // Ex 7: Vẽ thanh máu lớn cho Boss
        val barHeight = 18f
        val barTop = y - 30f
        val barBottom = barTop + barHeight
        val healthRatio = health.toFloat() / maxHealth.toFloat()

        canvas.drawRect(
            x,
            barTop,
            x + width,
            barBottom,
            healthBackgroundPaint
        )

        canvas.drawRect(
            x,
            barTop,
            x + width * healthRatio,
            barBottom,
            healthPaint
        )
    }

    // Trả về vùng va chạm của Boss
    fun getRect(): RectF {
        return rect
    }

    // Ex 7: Lấy vị trí chính giữa Boss để sinh enemy nhỏ
    fun getCenterX(): Float {
        return x + width / 2f
    }

    fun getCenterY(): Float {
        return y + height / 2f
    }

    // Ex 7: Boss bị trúng đạn thì mất máu
    fun hit() {
        health -= 1
    }

    // Ex 7: Kiểm tra Boss đã bị tiêu diệt chưa
    fun isDead(): Boolean {
        return health <= 0
    }
}