package com.example.san

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.san.nav.NavGraph
import java.io.File
import java.io.FileOutputStream


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        ensureModelCopied(
            context = this,
            assetPath = "whisper/ggml-tiny-q5_1.bin",
            outName = "ggml-tiny-q5_1.bin"
        )

        setContent {
                NavGraph()
        }
    }
}

fun ensureModelCopied(context: Context, assetPath: String, outName: String) {
    val outDir = File(context.filesDir, "whisper")
    if (!outDir.exists()) outDir.mkdirs()

    val outFile = File(outDir, outName)
    if (outFile.exists() && outFile.length() > 0) return

    context.assets.open(assetPath).use { input ->
        FileOutputStream(outFile).use { output ->
            input.copyTo(output)
        }
    }
}