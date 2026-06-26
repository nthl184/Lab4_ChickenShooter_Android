package com.example.lab4

import android.content.Context
import android.graphics.BitmapFactory
import kotlin.random.Random

class GameManager(private val context: Context) {

    fun createOpponent(x: Float, y: Float, speed: Float): Opponent {
        val customBitmap = BitmapFactory.decodeResource(
            context.resources,
            R.drawable.token_red_emovebg
        )

        return Opponent(
            x = x,
            y = y,
            speed = speed,
            bitmap = customBitmap,
            health = Random.nextInt(2, 6)
        )
    }
}