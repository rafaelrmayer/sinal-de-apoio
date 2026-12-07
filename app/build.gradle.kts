import kotlin.math.abs
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.random.Random

plugins {
    id("com.android.application") version "8.9.2"
    id("org.jetbrains.kotlin.android") version "2.1.20"
}
android {
    namespace = "br.rafaelmayer.modocrise"
    compileSdk = 35
    defaultConfig {
        applicationId = "br.rafaelmayer.modocrise"
        minSdk = 27
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
kotlin { jvmToolchain(17) }

val generatedAudio = layout.buildDirectory.dir("generated/groundingAudio")
val generateGroundingAudio by tasks.registering {
    outputs.dir(generatedAudio)
    doLast {
        val sampleRate = 16_000
        val sampleCount = 24 * sampleRate
        val samples = DoubleArray(sampleCount)
        val random = Random(42)
        var brown = 0.0
        for (i in samples.indices) {
            brown = 0.995 * brown + random.nextDouble(-1.0, 1.0)
            val fade = minOf(1.0, i / 320.0, (sampleCount - 1 - i) / 320.0)
            samples[i] = brown * fade
        }
        val peak = samples.maxOf { abs(it) }
        val dataBytes = sampleCount * 2
        val wav = ByteBuffer.allocate(44 + dataBytes).order(ByteOrder.LITTLE_ENDIAN)
        wav.put("RIFF".toByteArray()).putInt(36 + dataBytes)
        wav.put("WAVEfmt ".toByteArray()).putInt(16)
        wav.putShort(1).putShort(1).putInt(sampleRate).putInt(sampleRate * 2)
        wav.putShort(2).putShort(16)
        wav.put("data".toByteArray()).putInt(dataBytes)
        samples.forEach { wav.putShort((12_500 * it / peak).toInt().toShort()) }

        val output = generatedAudio.get().file("raw/brown_noise.wav").asFile
        output.parentFile.mkdirs()
        output.writeBytes(wav.array())
    }
}
android.sourceSets.getByName("main").res.srcDir(generatedAudio)
tasks.named("preBuild") { dependsOn(generateGroundingAudio) }
