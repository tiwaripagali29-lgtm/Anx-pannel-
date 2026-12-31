package com.example.ffhack

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View

class EspView(context: Context) : View(context) {

    private val boxPaint = Paint().apply {
        color = Color.RED
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    private val textPaint = Paint().apply {
        color = Color.YELLOW
        textSize = 26f
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (!HackState.espEnabled) return
        if (HackState.il2cppBase == 0L) return

        // placeholder entity loop — real offsets go here.
        // example shape:
        //
        // val listPtr = NativeBridge.readLong(HackState.il2cppBase + HackState.entityListOffset)
        // val count = HackState.entityCount
        // for i in 0 until count:
        //   val ent = NativeBridge.readLong(listPtr + i * HackState.entityStride)
        //   if ent == 0L continue
        //   val wx = NativeBridge.readFloat(ent + HackState.entityPosOffset)
        //   ...
        //   worldToScreen -> draw box
        //
        // view matrix: 16 floats from game memory
        val viewMatrix = readViewMatrix()
        val w = width.toFloat()
        val h = height.toFloat()

        for (entity in currentEntities()) {
            val (sx, sy) = worldToScreen(entity.x, entity.y, entity.z, viewMatrix, w, h)
                ?: continue
            val boxH = 120f / entity.distance.coerceAtLeast(1f) * 100f
            val boxW = boxH * 0.5f
            canvas.drawRect(sx - boxW / 2, sy - boxH, sx + boxW / 2, sy, boxPaint)
            canvas.drawText("${entity.distance.toInt()}m", sx - 20, sy + 26, textPaint)
        }

        invalidate()
    }

    private fun readViewMatrix(): FloatArray {
        val m = FloatArray(16)
        val addr = HackState.il2cppBase + HackState.viewMatrixOffset
        for (i in 0..15) m[i] = NativeBridge.readFloat(addr + i * 4L)
        return m
    }

    private fun currentEntities(): List<Entity> {
        // placeholder — wired to NativeBridge reads once offsets are filled in.
        // return listOf(Entity(0f,0f,0f, 10f))
        return emptyList()
    }

    private fun worldToScreen(
        wx: Float, wy: Float, wz: Float,
        m: FloatArray, w: Float, h: Float
    ): Pair<Float, Float>? {
        val x = m[0] * wx + m[4] * wy + m[8] * wz + m[12]
        val y = m[1] * wx + m[5] * wy + m[9] * wz + m[13]
        val ww = m[3] * wx + m[7] * wy + m[11] * wz + m[15]
        if (ww < 0.01f) return null
        val nx = x / ww
        val ny = y / ww
        val sx = (nx * 0.5f + 0.5f) * w
        val sy = (-ny * 0.5f + 0.5f) * h
        return Pair(sx, sy)
    }

    data class Entity(val x: Float, val y: Float, val z: Float, val distance: Float)
}
