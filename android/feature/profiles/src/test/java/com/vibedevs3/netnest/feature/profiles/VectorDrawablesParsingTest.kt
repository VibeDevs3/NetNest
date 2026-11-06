package com.vibedevs3.netnest.feature.profiles

import androidx.compose.ui.graphics.vector.PathParser
import org.junit.jupiter.api.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class VectorDrawablesParsingTest {

    @Test
    fun verifyAllVectorDrawablePathsAreValid() {
        val drawableDir = File("src/main/res/drawable")
        val dbFactory = DocumentBuilderFactory.newInstance()
        val dBuilder = dbFactory.newDocumentBuilder()
        val xmlFiles = drawableDir.listFiles { _, name -> name.endsWith(".xml") } ?: emptyArray()

        var totalPathsTested = 0
        val errors = mutableListOf<String>()

        for (file in xmlFiles) {
            val doc = dBuilder.parse(file)
            val pathNodes = doc.getElementsByTagName("path")
            for (i in 0 until pathNodes.length) {
                val node = pathNodes.item(i)
                val pathData = (node as? org.w3c.dom.Element)?.getAttribute("android:pathData")
                if (!pathData.isNullOrBlank()) {
                    totalPathsTested++
                    try {
                        PathParser().parsePathString(pathData).toNodes()
                    } catch (e: Throwable) {
                        errors.add("FAIL [${file.name} #$i]: ${e.javaClass.simpleName} - ${e.message}\nPath: $pathData")
                    }
                }
            }
            val clipPathNodes = doc.getElementsByTagName("clip-path")
            for (i in 0 until clipPathNodes.length) {
                val node = clipPathNodes.item(i)
                val pathData = (node as? org.w3c.dom.Element)?.getAttribute("android:pathData")
                if (!pathData.isNullOrBlank()) {
                    totalPathsTested++
                    try {
                        PathParser().parsePathString(pathData).toNodes()
                    } catch (e: Throwable) {
                        errors.add("FAIL CLIP [${file.name} #$i]: ${e.javaClass.simpleName} - ${e.message}\nPath: $pathData")
                    }
                }
            }
        }

        println("TOTAL PATHS TESTED: $totalPathsTested")
        if (errors.isNotEmpty()) {
            throw AssertionError("Failed ${errors.size} paths:\n" + errors.joinToString("\n\n"))
        }
    }
}
