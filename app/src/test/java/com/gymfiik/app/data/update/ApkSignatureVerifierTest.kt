package com.gymfiik.app.data.update

import org.junit.Assert.assertTrue
import org.junit.Test

/** Mesma assinatura confere; assinatura diferente não. */
class ApkSignatureVerifierTest {

    @Test
    fun sameSignaturesMatchRegardlessOfOrder() {
        val a = byteArrayOf(1, 2, 3)
        val b = byteArrayOf(4, 5, 6)
        assertTrue(ApkSignatureVerifier.signaturesMatch(listOf(a, b), listOf(b, a)))
    }

    @Test
    fun differentSignaturesDoNotMatch() {
        assertTrue(
            !ApkSignatureVerifier.signaturesMatch(
                listOf(byteArrayOf(1)),
                listOf(byteArrayOf(2)),
            ),
        )
        assertTrue(!ApkSignatureVerifier.signaturesMatch(emptyList(), emptyList()))
    }
}
