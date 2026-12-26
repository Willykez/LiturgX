package com.willykez.liturgx.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CardStyleTest {

    @Test
    fun `dedupeEyebrow hides repeated book name above citation`() {
        assertNull(dedupeEyebrow("Mithali / Proverbs", "Mithali / Proverbs 19:14"))
        assertNull(dedupeEyebrow("Mithali / Proverbs", "mithali / proverbs"))
    }

    @Test
    fun `dedupeEyebrow keeps distinct liturgical season`() {
        assertEquals(
            "Kipindi cha Kawaida",
            dedupeEyebrow("Kipindi cha Kawaida", "Yohana 1:1-18"),
        )
    }

    @Test
    fun `splitPrimarySecondary separates Swahili and English lines cleanly`() {
        val sample = """
            Nyumba na mali ni urithi apatao mtu kwa babaye;
            Bali mke mwenye busara, mtu hupewa na BWANA.
            House and riches are the inheritance of fathers: and a prudent wife is from the LORD.
        """.trimIndent()

        val (primary, secondary) = splitPrimarySecondary(sample)
        assertEquals(
            "Nyumba na mali ni urithi apatao mtu kwa babaye;\nBali mke mwenye busara, mtu hupewa na BWANA.",
            primary,
        )
        assertEquals(
            "House and riches are the inheritance of fathers: and a prudent wife is from the LORD.",
            secondary,
        )
    }

    @Test
    fun `splitPrimarySecondary keeps single-language text unsplit`() {
        val swOnly = "Hapo mwanzo kulikuwako Neno,\nnaye Neno alikuwako kwa Mungu."
        val (primary, secondary) = splitPrimarySecondary(swOnly)
        assertEquals(swOnly, primary)
        assertNull(secondary)
    }
}
