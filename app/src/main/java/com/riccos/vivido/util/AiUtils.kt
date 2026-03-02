package com.riccos.vivido.util

import com.riccos.vivido.data.model.Point
import kotlin.math.sqrt

object AiUtils {

    /**
     * Simplifies a list of points using the Ramer-Douglas-Peucker algorithm.
     */
    fun simplifyPath(points: List<Point>, epsilon: Float): List<Point> {
        if (points.size < 3) return points

        var maxDist = 0f
        var index = 0
        val lastIndex = points.size - 1

        for (i in 1 until lastIndex) {
            val dist = perpendicularDistance(points[i], points[0], points[lastIndex])
            if (dist > maxDist) {
                maxDist = dist
                index = i
            }
        }

        return if (maxDist > epsilon) {
            val left = simplifyPath(points.subList(0, index + 1), epsilon)
            val right = simplifyPath(points.subList(index, points.size), epsilon)
            left.dropLast(1) + right
        } else {
            listOf(points[0], points[lastIndex])
        }
    }

    private fun perpendicularDistance(p: Point, start: Point, end: Point): Float {
        val dx = end.x - start.x
        val dy = end.y - start.y

        if (dx == 0f && dy == 0f) {
            val dxp = p.x - start.x
            val dyp = p.y - start.y
            return sqrt(dxp * dxp + dyp * dyp)
        }

        val t = ((p.x - start.x) * dx + (p.y - start.y) * dy) / (dx * dx + dy * dy)
        val nearestX: Float
        val nearestY: Float

        if (t < 0) {
            nearestX = start.x
            nearestY = start.y
        } else if (t > 1) {
            nearestX = end.x
            nearestY = end.y
        } else {
            nearestX = start.x + t * dx
            nearestY = start.y + t * dy
        }

        val dxp = p.x - nearestX
        val dyp = p.y - nearestY
        return sqrt(dxp * dxp + dyp * dyp)
    }

    /**
     * AI-driven content generation using Google Gemini.
     */
    suspend fun generateContent(prompt: String): String {
        return try {
            val apiKey = com.riccos.vivido.BuildConfig.GEMINI_API_KEY
            if (apiKey.isEmpty() || apiKey == "YOUR_API_KEY") {
                return "Gemini API Key not configured. Please add GEMINI_API_KEY to your local.properties."
            }
            
            val generativeModel = com.google.ai.client.generativeai.GenerativeModel(
                modelName = "gemini-1.5-flash",
                apiKey = apiKey
            )
            
            val response = generativeModel.generateContent(prompt)
            response.text ?: "No response from AI."
        } catch (e: Exception) {
            e.printStackTrace()
            "Error generating AI content: ${e.localizedMessage}"
        }
    }
}
