package com.example.gratte

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Enregistrer puis retirer un morceau d'Ultimate Guitar, sans quitter sa page. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class SaveDeleteTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun saveToggleStaysOnPage() {
        Store.init(InstrumentationRegistry.getInstrumentation().targetContext)
        val before = Store.userSongs().map { it.id }.toSet()
        rule.setContent { GratteTheme { SongsScreen() } }
        rule.onNodeWithText("Titre ou artiste").performTextInput("numb linkin")
        rule.waitUntilAtLeastOneExists(hasText("Linkin Park · Accords", substring = true), 20_000)
        rule.onAllNodes(hasText("Linkin Park · Accords", substring = true))[0].performClick()

        rule.waitUntilAtLeastOneExists(hasText("Enregistrer dans Mes morceaux"), 20_000)
        rule.onNodeWithText("Enregistrer dans Mes morceaux").performClick()
        rule.onNodeWithText("Enregistré dans Mes morceaux").assertExists()
        assertTrue((Store.userSongs().map { it.id }.toSet() - before).size == 1)

        rule.onNodeWithText("Enregistré dans Mes morceaux").performClick()
        rule.onNodeWithText("Enregistrer dans Mes morceaux").assertExists()
        assertTrue((Store.userSongs().map { it.id }.toSet() - before).isEmpty())

        // Un accord au-dessus des paroles ouvre l'aperçu du diagramme
        val block = rule.onAllNodes(SemanticsMatcher("commence par un accord Em") { n ->
            n.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.Text) { null }
                ?.firstOrNull()?.text?.startsWith("Em ") == true
        })[0]
        block.performTouchInput { click(androidx.compose.ui.geometry.Offset(8f, 12f)) }
        rule.waitUntilAtLeastOneExists(hasText("Mi · Sol · Si"), 5_000)
    }
}
