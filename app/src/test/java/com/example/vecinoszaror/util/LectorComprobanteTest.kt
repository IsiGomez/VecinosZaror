package com.example.vecinoszaror.util

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class LectorComprobanteTest : FunSpec({

    test("detectarMime reconoce JPG, PNG, WEBP y PDF por su contenido") {
        val jpg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())
        val png = byteArrayOf(0x89.toByte(), 'P'.code.toByte(), 'N'.code.toByte(), 'G'.code.toByte())
        val webp = "RIFF1234WEBPVP8 ".toByteArray(Charsets.US_ASCII)
        val pdf = "%PDF-1.7".toByteArray(Charsets.US_ASCII)

        LectorComprobanteAndroid.detectarMime(jpg) shouldBe "image/jpeg"
        LectorComprobanteAndroid.detectarMime(png) shouldBe "image/png"
        LectorComprobanteAndroid.detectarMime(webp) shouldBe "image/webp"
        LectorComprobanteAndroid.detectarMime(pdf) shouldBe "application/pdf"
    }

    test("detectarMime devuelve null para formatos que el servidor rechaza (ej: HEIC o texto)") {
        LectorComprobanteAndroid.detectarMime("hola".toByteArray()) shouldBe null
        LectorComprobanteAndroid.detectarMime(ByteArray(0)) shouldBe null
    }
})
