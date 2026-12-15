package com.alad.app.core.text

import org.junit.Assert.assertTrue
import org.junit.Test

class DialectInstructionsTest {
    @Test fun IraqiSelectionDoesNotRequestFusha() {
        val prompt = DialectInstructions.arabic("iraqi")
        assertTrue(prompt.contains("Iraqi Arabic"))
        assertTrue(prompt.contains("العراقيّة"))
    }

    @Test fun MsaCanBeSelectedExplicitly() {
        assertTrue(DialectInstructions.arabic("msa").contains("Modern Standard Arabic"))
    }

    @Test fun dialectSelectionIsCaseInsensitive() {
        assertTrue(DialectInstructions.arabic("IRAQI").contains("Iraqi Arabic"))
    }

    @Test fun regionalOptionsAreMapped() {
        assertTrue(DialectInstructions.arabic("moroccan").contains("Moroccan Darija"))
        assertTrue(DialectInstructions.arabic("kuwaiti").contains("Kuwaiti Arabic"))
        assertTrue(DialectInstructions.arabic("mauritanian").contains("Mauritanian Hassaniya"))
        assertTrue(DialectInstructions.arabic("chadian").contains("Chadian Arabic"))
    }

    @Test fun everyFlutterDialectOptionHasItsOwnPromptRule() {
        val options = listOf(
            "iraqi", "msa", "egyptian", "levantine", "syrian", "lebanese",
            "palestinian", "jordanian", "gulf", "saudi", "najdi", "hijazi",
            "kuwaiti", "emirati", "qatari", "bahraini", "omani", "yemeni",
            "maghrebi", "moroccan", "algerian", "tunisian", "libyan",
            "hassaniya", "mauritanian", "chadian", "sudanese"
        )
        options.forEach { code ->
            assertTrue("Missing prompt for $code", !DialectInstructions.arabic(code).contains("unless the user selects"))
        }
    }
}
