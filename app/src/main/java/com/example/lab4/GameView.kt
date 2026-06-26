package com.example.lab4

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import kotlin.random.Random

class GameView(context: Context) : SurfaceView(context), SurfaceHolder.Callback {

    private val thread: GameThread

    // Danh sách enemy thường
    private val opponents = ArrayList<Opponent>()

    // Danh sách đạn của người chơi
    private val firingObjects = ArrayList<FiringObject>()

    // Ex 7: Boss lớn xuất hiện sau khi đạt đủ điểm
    private var boss: Boss? = null

    // Ex 7: Kiểm tra Boss đã xuất hiện chưa
    private var bossSpawned: Boolean = false

    // Ex 7: Kiểm tra Boss đã bị tiêu diệt chưa
    private var bossDefeated: Boolean = false

    // Ex 7: Bộ đếm thời gian để Boss sinh enemy nhỏ
    private var bossSpawnCounter: Int = 0

    private val backgroundBitmap: Bitmap =
        BitmapFactory.decodeResource(resources, R.drawable.galaxy_background)

    private var backgroundScaledBitmap: Bitmap? = null

    private val rocketBitmap: Bitmap =
        BitmapFactory.decodeResource(resources, R.drawable.rocket)

    private val rocket2Bitmap: Bitmap =
        BitmapFactory.decodeResource(resources, R.drawable.rocket_2)

    private val alienBitmap: Bitmap =
        BitmapFactory.decodeResource(resources, R.drawable.alian)

    private val tokenRedBitmap: Bitmap =
        BitmapFactory.decodeResource(resources, R.drawable.token_red_emovebg)

    // Ex 3: Hình spaceship của người chơi
    private val playerBitmap: Bitmap =
        BitmapFactory.decodeResource(resources, R.drawable.rocket_2)

    private val opponentBitmaps = ArrayList<Bitmap>()

    // Ex 3: Vị trí spaceship của người chơi
    private var playerX: Float = 300f
    private var playerY: Float = 0f

    private var score: Int = 0

    // Ex 1: Lưu điểm cao nhất
    private var highScore: Int = 0

    // Ex 2: Người chơi có 3 mạng
    private var lives: Int = 3

    private var gameOver: Boolean = false

    private var opponentBaseSpeed: Float = 5f
    private var firingObjectBaseSpeed: Float = 18f
    private val maxSpeed: Float = 18f

    // Ex 4: Cấp độ đạn, điểm càng cao thì bắn càng nhiều đạn
    private var bulletLevel: Int = 1

    private val scorePaint = Paint().apply {
        color = Color.WHITE
        textSize = 50f
        isAntiAlias = true
    }

    private val gameOverPaint = Paint().apply {
        color = Color.RED
        textSize = 100f
        textAlign = Paint.Align.CENTER
        isAntiAlias = true
    }

    private val bossWarningPaint = Paint().apply {
        color = Color.YELLOW
        textSize = 55f
        textAlign = Paint.Align.CENTER
        isAntiAlias = true
    }

    init {
        holder.addCallback(this)
        thread = GameThread(holder, this)
        isFocusable = true

        // Chuẩn bị danh sách hình ảnh enemy
        opponentBitmaps.add(Bitmap.createScaledBitmap(rocketBitmap, 90, 90, true))
        opponentBitmaps.add(Bitmap.createScaledBitmap(rocket2Bitmap, 90, 90, true))
        opponentBitmaps.add(Bitmap.createScaledBitmap(alienBitmap, 90, 90, true))
        opponentBitmaps.add(Bitmap.createScaledBitmap(tokenRedBitmap, 90, 90, true))
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        // Bắt đầu game thread khi SurfaceView sẵn sàng
        thread.running = true
        thread.start()
    }

    override fun surfaceChanged(
        holder: SurfaceHolder,
        format: Int,
        width: Int,
        height: Int
    ) {
        // Scale background cho vừa kích thước màn hình
        backgroundScaledBitmap = Bitmap.createScaledBitmap(
            backgroundBitmap,
            width,
            height,
            true
        )

        // Ex 3: Đặt spaceship ở giữa màn hình khi bắt đầu
        playerX = width / 2f
        playerY = height - 180f
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        // Dừng game thread an toàn khi thoát app
        var retry = true
        thread.running = false

        while (retry) {
            try {
                thread.join()
                retry = false
            } catch (e: InterruptedException) {
                e.printStackTrace()
            }
        }
    }

    fun update() {
        if (gameOver) {
            return
        }

        increaseDifficulty()
        updateBulletLevel()

        updateBullets()
        updateEnemies()

        // Ex 7: Cập nhật vị trí Boss nếu Boss đang tồn tại
        updateBoss()

        checkCollisionWithEnemies()

        // Ex 7: Kiểm tra đạn bắn trúng Boss
        checkCollisionWithBoss()

        // Ex 2: Kiểm tra enemy chạm đáy để trừ mạng
        checkEnemyReachBottom()

        spawnNormalEnemies()

        // Ex 7: Tạo Boss khi đạt đủ điểm
        spawnBossWhenNeeded()

        // Ex 7: Boss sinh enemy nhỏ từ chính giữa Boss
        bossSpawnSmallAlien()
    }

    private fun increaseDifficulty() {
        // Tăng độ khó theo điểm
        opponentBaseSpeed += score * 0.0001f
        firingObjectBaseSpeed += score * 0.00005f

        if (opponentBaseSpeed > maxSpeed) {
            opponentBaseSpeed = maxSpeed
        }

        if (firingObjectBaseSpeed > 30f) {
            firingObjectBaseSpeed = 30f
        }
    }

    private fun updateBulletLevel() {
        // Ex 4: Điểm càng cao thì cấp độ đạn càng tăng
        if (score >= 50) {
            bulletLevel = 2
        }

        if (score >= 100) {
            bulletLevel = 3
        }
    }

    private fun updateBullets() {
        // Cập nhật vị trí tất cả viên đạn
        firingObjects.forEach {
            it.update()
        }

        // Xóa đạn bay ra khỏi màn hình để tránh tốn bộ nhớ
        firingObjects.removeAll {
            it.isOffScreen(height)
        }
    }

    private fun updateEnemies() {
        // Ex 6: Enemy vừa rơi xuống vừa đổi lane
        opponents.forEach {
            it.updateWithLane(width)
        }

        // Xóa enemy đã rơi khỏi màn hình
        opponents.removeAll {
            it.isOffScreen(height)
        }
    }

    private fun updateBoss() {
        // Ex 7: Boss di chuyển trái/phải gần phía trên màn hình
        boss?.update(width)
    }

    private fun checkCollisionWithEnemies() {
        val firingObjectsCopy = ArrayList(firingObjects)
        val opponentsCopy = ArrayList(opponents)

        for (firingObject in firingObjectsCopy) {
            for (opponent in opponentsCopy) {
                // Kiểm tra đạn có va chạm enemy không
                if (firingObject.rect.intersect(opponent.getRect())) {
                    firingObjects.remove(firingObject)

                    // Ex 5: Enemy mất máu khi bị bắn
                    opponent.hit()

                    // Ex 5: Enemy chỉ chết khi hết máu
                    if (opponent.isDead()) {
                        opponents.remove(opponent)
                        score += 10

                        // Ex 1: Cập nhật điểm cao nhất
                        updateHighScore()
                    }

                    break
                }
            }
        }
    }

    private fun checkCollisionWithBoss() {
        val currentBoss = boss ?: return
        val firingObjectsCopy = ArrayList(firingObjects)

        for (firingObject in firingObjectsCopy) {
            // Ex 7: Kiểm tra đạn bắn trúng Boss
            if (firingObject.rect.intersect(currentBoss.getRect())) {
                firingObjects.remove(firingObject)

                currentBoss.hit()

                // Ex 7: Nếu Boss hết máu thì Boss biến mất và cộng điểm
                if (currentBoss.isDead()) {
                    boss = null
                    bossDefeated = true
                    score += 100
                    updateHighScore()
                }

                break
            }
        }
    }

    private fun checkEnemyReachBottom() {
        val reachedBottom = opponents.filter {
            it.y + it.height >= height - 100
        }

        if (reachedBottom.isNotEmpty()) {
            // Ex 2: Mỗi enemy chạm đáy làm người chơi mất 1 mạng
            lives -= reachedBottom.size

            // Xóa enemy đã chạm đáy
            opponents.removeAll(reachedBottom)

            // Ex 2: Chỉ game over khi hết 3 mạng
            if (lives <= 0) {
                gameOver = true
            }
        }
    }

    private fun spawnNormalEnemies() {
        // Ex 7: Khi Boss đang xuất hiện thì enemy thường không spawn ngẫu nhiên nữa
        if (boss != null) {
            return
        }

        // Spawn enemy thường với xác suất 2% mỗi frame
        if (Random.nextFloat() < 0.02f) {
            createSmallEnemy(
                x = Random.nextFloat() * (width - 90),
                y = -90f,
                enemySpeed = opponentBaseSpeed
            )
        }
    }

    private fun spawnBossWhenNeeded() {
        // Ex 7: Không tạo lại Boss nếu Boss đã xuất hiện hoặc đã bị đánh bại
        if (bossSpawned || bossDefeated) {
            return
        }

        // Ex 7: Boss xuất hiện khi đạt 150 điểm
        if (score >= 150) {
            val bossBitmap = Bitmap.createScaledBitmap(
                alienBitmap,
                260,
                260,
                true
            )

            boss = Boss(
                x = width / 2f - 130f,
                y = 120f,
                speedX = 6f,
                bitmap = bossBitmap,
                health = 35
            )

            bossSpawned = true

            // Xóa enemy thường để màn hình tập trung vào Boss
            opponents.clear()
        }
    }

    private fun bossSpawnSmallAlien() {
        val currentBoss = boss ?: return

        bossSpawnCounter++

        // Ex 7: Cứ khoảng 90 frame thì Boss sinh một enemy nhỏ
        if (bossSpawnCounter >= 90) {
            val smallAlienSize = 75

            createSmallEnemy(
                x = currentBoss.getCenterX() - smallAlienSize / 2f,
                y = currentBoss.getCenterY(),
                enemySpeed = opponentBaseSpeed + 2f
            )

            bossSpawnCounter = 0
        }
    }

    private fun createSmallEnemy(x: Float, y: Float, enemySpeed: Float) {
        val randomBitmap = opponentBitmaps.randomOrNull() ?: return
        val enemySize = Random.nextInt(70, 110)

        val resizedBitmap = Bitmap.createScaledBitmap(
            randomBitmap,
            enemySize,
            enemySize,
            true
        )

        // Ex 5: Enemy có máu ngẫu nhiên từ 2 đến 5
        val randomHealth = Random.nextInt(2, 6)

        // Ex 6: Enemy có tốc độ ngang ngẫu nhiên để đổi lane
        val laneSpeedX = Random.nextFloat() * 6f - 3f

        val opponent = Opponent(
            x = x,
            y = y,
            speed = enemySpeed,
            bitmap = resizedBitmap,
            health = randomHealth,
            speedX = laneSpeedX
        )

        opponents.add(opponent)
    }

    private fun updateHighScore() {
        // Ex 1: Nếu điểm hiện tại cao hơn high score thì cập nhật
        if (score > highScore) {
            highScore = score
        }
    }

    override fun draw(canvas: Canvas) {
        super.draw(canvas)

        drawBackground(canvas)

        // Ex 3: Vẽ spaceship người chơi
        drawPlayer(canvas)

        // Ex 7: Vẽ Boss nếu Boss đang tồn tại
        boss?.draw(canvas)

        // Vẽ enemy thường
        opponents.forEach {
            it.draw(canvas)
        }

        // Vẽ tất cả viên đạn
        firingObjects.forEach {
            it.draw(canvas)
        }

        drawScore(canvas)

        if (boss != null) {
            drawBossWarning(canvas)
        }

        if (gameOver) {
            drawGameOver(canvas)
        }
    }

    private fun drawBackground(canvas: Canvas) {
        val bg = backgroundScaledBitmap

        if (bg != null) {
            canvas.drawBitmap(bg, 0f, 0f, null)
        } else {
            canvas.drawColor(Color.BLACK)
        }
    }

    private fun drawPlayer(canvas: Canvas) {
        // Ex 3: Spaceship nằm gần đáy màn hình
        playerY = height - 180f

        val playerSize = 130f

        val playerRect = RectF(
            playerX - playerSize / 2,
            playerY - playerSize / 2,
            playerX + playerSize / 2,
            playerY + playerSize / 2
        )

        canvas.drawBitmap(playerBitmap, null, playerRect, null)
    }

    private fun drawScore(canvas: Canvas) {
        canvas.drawText("Score: $score", 40f, 80f, scorePaint)

        // Ex 1: Hiển thị high score
        canvas.drawText("High Score: $highScore", 40f, 135f, scorePaint)

        // Ex 2: Hiển thị số mạng còn lại
        canvas.drawText("Lives: $lives", 40f, 190f, scorePaint)

        // Ex 4: Hiển thị cấp độ đạn
        canvas.drawText("Bullet Lv: $bulletLevel", 40f, 245f, scorePaint)
    }

    private fun drawBossWarning(canvas: Canvas) {
        // Ex 7: Hiển thị chữ BOSS khi Boss xuất hiện
        canvas.drawText(
            "BOSS",
            width / 2f,
            90f,
            bossWarningPaint
        )
    }

    private fun drawGameOver(canvas: Canvas) {
        canvas.drawText(
            "Game Over",
            width / 2f,
            height / 2f,
            gameOverPaint
        )

        canvas.drawText(
            "Tap to restart",
            width / 2f,
            height / 2f + 100f,
            Paint().apply {
                color = Color.WHITE
                textSize = 50f
                textAlign = Paint.Align.CENTER
                isAntiAlias = true
            }
        )
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            if (gameOver) {
                resetGame()
                return true
            }

            // Ex 3: Khi chạm màn hình, spaceship di chuyển đến vị trí chạm
            playerX = event.x

            // Bắn đạn tại vị trí spaceship
            shootBullet()
        }

        return true
    }

    private fun shootBullet() {
        val bulletY = height - 200f

        when (bulletLevel) {
            1 -> {
                // Ex 4: Level 1 bắn 1 viên thẳng
                firingObjects.add(
                    FiringObject(
                        x = playerX,
                        y = bulletY,
                        speedY = firingObjectBaseSpeed,
                        speedX = 0f
                    )
                )
            }

            2 -> {
                // Ex 4: Level 2 bắn 2 viên tỏa trái và phải
                firingObjects.add(
                    FiringObject(
                        x = playerX - 20f,
                        y = bulletY,
                        speedY = firingObjectBaseSpeed,
                        speedX = -3f
                    )
                )

                firingObjects.add(
                    FiringObject(
                        x = playerX + 20f,
                        y = bulletY,
                        speedY = firingObjectBaseSpeed,
                        speedX = 3f
                    )
                )
            }

            else -> {
                // Ex 4: Level 3 bắn 3 viên, một viên thẳng và hai viên tỏa hai bên
                firingObjects.add(
                    FiringObject(
                        x = playerX,
                        y = bulletY,
                        speedY = firingObjectBaseSpeed,
                        speedX = 0f
                    )
                )

                firingObjects.add(
                    FiringObject(
                        x = playerX - 30f,
                        y = bulletY,
                        speedY = firingObjectBaseSpeed,
                        speedX = -4f
                    )
                )

                firingObjects.add(
                    FiringObject(
                        x = playerX + 30f,
                        y = bulletY,
                        speedY = firingObjectBaseSpeed,
                        speedX = 4f
                    )
                )
            }
        }
    }

    private fun resetGame() {
        score = 0

        // Ex 2: Reset lại 3 mạng khi chơi lại
        lives = 3

        // Ex 4: Reset cấp độ đạn về level 1
        bulletLevel = 1

        gameOver = false

        opponentBaseSpeed = 5f
        firingObjectBaseSpeed = 18f

        firingObjects.clear()
        opponents.clear()

        // Ex 7: Reset Boss khi chơi lại
        boss = null
        bossSpawned = false
        bossDefeated = false
        bossSpawnCounter = 0

        // Ex 3: Đưa spaceship về giữa màn hình
        playerX = width / 2f
    }
}