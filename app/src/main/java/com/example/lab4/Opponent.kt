package com.example.lab4

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF

class Opponent(
    var x: Float,
    var y: Float,
    var speed: Float,
    private val bitmap: Bitmap,

    // Ex 5: Mỗi enemy có lượng máu riêng
    var health: Int = 3,

    // Ex 6: Enemy có tốc độ di chuyển ngang để đổi lane
    private var speedX: Float = 0f
) {
    val width: Float = bitmap.width.toFloat()
    val height: Float = bitmap.height.toFloat()

    // Hình chữ nhật dùng để vẽ enemy và kiểm tra va chạm
    private val rect: RectF = RectF(x, y, x + width, y + height)

    // Ex 5: Lưu máu tối đa để tính phần trăm thanh máu
    private val maxHealth: Int = health

    private val healthBackgroundPaint = Paint().apply {
        color = Color.GRAY
    }

    private val healthPaint = Paint().apply {
        color = Color.GREEN
    }

    // Cập nhật vị trí enemy rơi thẳng xuống
    fun update() {
        x += speedX
        y += speed

        rect.set(x, y, x + width, y + height)
    }

    // Ex 6: Enemy vừa rơi xuống vừa di chuyển ngang qua các lane
    fun updateWithLane(screenWidth: Int) {
        x += speedX
        y += speed

        // Nếu enemy chạm cạnh trái hoặc phải màn hình thì đổi hướng
        if (x <= 0 || x + width >= screenWidth) {
            speedX = -speedX
        }

        rect.set(x, y, x + width, y + height)
    }

    fun draw(canvas: Canvas) {
        // Vẽ hình enemy
        canvas.drawBitmap(bitmap, null, rect, null)

        // Ex 5: Vẽ thanh máu phía trên enemy
        val barHeight = 10f
        val barTop = y - 18f
        val barBottom = barTop + barHeight

        // Tính phần trăm máu còn lại
        val healthRatio = health.toFloat() / maxHealth.toFloat()

        // Vẽ nền thanh máu màu xám
        canvas.drawRect(
            x,
            barTop,
            x + width,
            barBottom,
            healthBackgroundPaint
        )

        // Vẽ phần máu còn lại màu xanh
        canvas.drawRect(
            x,
            barTop,
            x + width * healthRatio,
            barBottom,
            healthPaint
        )
    }

    // Kiểm tra enemy đã rơi khỏi màn hình chưa
    fun isOffScreen(screenHeight: Int): Boolean {
        return y > screenHeight
    }

    // Trả về hitbox để kiểm tra va chạm với đạn
    fun getRect(): RectF {
        return rect
    }

    // Ex 5: Khi bị bắn trúng thì enemy mất 1 máu
    fun hit() {
        health -= 1
    }

    // Ex 5: Kiểm tra enemy đã hết máu chưa
    fun isDead(): Boolean {
        return health <= 0
    }
}