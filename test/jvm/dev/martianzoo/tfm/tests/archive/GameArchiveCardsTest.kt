package dev.martianzoo.tfm.tests.archive

import dev.martianzoo.catalog.GameConfig
import dev.martianzoo.engine.recording
import dev.martianzoo.state.GameEvent.ChangeEvent
import dev.martianzoo.state.Player
import dev.martianzoo.tfm.engine.GameArchiveExporter
import dev.martianzoo.tfm.engine.GameArchiveImporter
import dev.martianzoo.tfm.tests.canonicalCatalog
import dev.martianzoo.tfm.tests.replays.StinaGameTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

internal class GameArchiveCardsTest {
  private fun opening(command: String) =
      """
    // track-cards: Hand
    Config {
        Green, Pink
        TharsisMap
    }
    GlobalEventDeck {
    }
    Green: Setup {
        20 TerraformRating
        $command
    }
  """
          .trimIndent()

  @Test
  fun commentsCanFollowTheCommandAndAnArchiveCanStopAfterANamedDeal() {
    val source =
        opening("2 CorporationCard\n    // cards: CrediCor, SaturnSystems // original offer")
    val importer = GameArchiveImporter(source)
    importer.run()
    val text =
        GameArchiveExporter(
                importer.agents.world.recording(),
                GameConfig("TharsisMap", "Green", "Pink"),
            )
            .export()
    assertTrue("2 CorporationCard // cards: CrediCor, SaturnSystems" in text)
    GameArchiveImporter(text).run()
  }

  @Test
  fun missingExtraAndWrongBackNamesFailAtTheirCommandAndRestoreTheDeal() {
    for (annotation in
        listOf(
            "",
            " // cards: CrediCor",
            " // cards: CrediCor, SaturnSystems, Teractor",
            " // cards: Mine, SaturnSystems",
            " // cards: CrediCor, CrediCor",
        )) {
      val source = opening("2 CorporationCard$annotation")
      val importer = GameArchiveImporter(source)
      val failure = assertFailsWith<IllegalStateException> { importer.run() }
      assertTrue("2 CorporationCard" in failure.message.orEmpty())
      val green = importer.agents.world.actors.filterIsInstance<Player>().first()
      assertEquals(0, importer.agents[green].count("CorporationCard"))
      assertEquals(20, importer.agents[green].count("TerraformRating"))
    }
  }

  @Test
  fun namesCannotLeakFromAnUnrelatedCommandOrAnUntrackedFile() {
    val source =
        opening("2 CorporationCard // cards: CrediCor, SaturnSystems")
            .replace("20 TerraformRating", "20 TerraformRating // cards: Teractor")
    val importer = GameArchiveImporter(source)
    val failure = assertFailsWith<IllegalStateException> { importer.run() }
    assertTrue("20 TerraformRating" in failure.message.orEmpty())
    val green = importer.agents.world.actors.filterIsInstance<Player>().first()
    assertEquals(0, importer.agents[green].count("TerraformRating"))
    assertFailsWith<IllegalArgumentException> {
      GameArchiveImporter(source.replace("// track-cards: Hand", ""))
    }
  }

  @Test
  fun reservedCommentsMustAttachToACommandAndTrackingMustPrecedeTheHeaders() {
    val command = "2 CorporationCard"
    val annotation = "// cards: CrediCor, SaturnSystems"
    val source = opening("$command $annotation")
    val invalid =
        listOf(
            opening("$command\n\n$annotation") to "cards must immediately follow",
            opening("$command\n// source comment\n$annotation") to "cards must immediately follow",
            opening("$command $annotation\n$annotation") to "cards must immediately follow",
            source.replace("\n}", "\n} $annotation") to "cards must annotate a command",
            source.replace("Config {", "Config { $annotation") to "expected a flat Config block",
            source.replace("Green, Pink", "Green, Pink $annotation") to
                "expected a flat Config block",
            source.replace("Green: Setup {", "Green { $annotation") to
                "Cards annotate a command, not a player block",
            source.replace("Green: Setup {", "Green: Setup { $annotation") to
                "Cards annotate a command, not a phase block",
            "// track-cards: Hand\n$source" to "tracking must be declared once before Config",
            "$source\n// track-cards: Hand" to "tracking must be declared once before Config",
        )
    for ((text, message) in invalid) {
      val failure = assertFailsWith<Exception> { GameArchiveImporter(text).run() }
      assertTrue(message in failure.message.orEmpty(), failure.message)
    }
  }

  @Test
  fun revealedCardsReturnWithoutRepeatingTheirNames() {
    // Public Plans uses this reveal-and-return movement; exercise its archive representation.
    val source =
        opening(
            """
            exMachina(2 ProjectCard) // cards: Mine, TitaniumMine
            exMachina(2 ProjectCard<Revealed FROM Hand>) // cards: Mine, TitaniumMine
            exMachina(2 ProjectCard<Hand FROM Revealed>)
            """
                .trimIndent()
        )
    val importer = GameArchiveImporter(source)
    importer.run()
    val config = GameConfig("TharsisMap", "Green", "Pink")
    val text = GameArchiveExporter(importer.agents.world.recording(), config).export()
    assertTrue("// cards:" !in text.lineSequence().single { "Hand FROM Revealed" in it })
    val reimported = GameArchiveImporter(text)
    reimported.run()
    fun movements(importer: GameArchiveImporter) =
        importer.agents.world.events
            .changesSinceSetup()
            .filter { it.notes != null }
            .map {
              "${it.change}|${it.notes}"
            }
    assertEquals(movements(importer), movements(reimported))
    assertEquals(text, GameArchiveExporter(reimported.agents.world.recording(), config).export())
  }

  @Test
  fun selectionSearchAndAutomaticDiscardsRoundTripWithLocalIdentities() {
    val replay =
        StinaGameTest().apply {
          commonSetup()
          stinaSaturnSystemsGame()
        }
    val text = requireNotNull(replay.completedGameArchive())
    assertTrue("Cards {" !in text)
    assertTrue("3 ProjectCard<Selecting> // cards: MassConverter, SecurityFleet, Penguins" in text)
    assertTrue("ProjectCard<Hand FROM Selecting> // cards: MassConverter" in text)
    assertTrue(
        "2 SearchForCard<TagFilter<Class<SpaceTag>>> // cards: SpaceStation, OptimalAerobraking" in
            text
    )
    val importer = GameArchiveImporter(text, ::canonicalCatalog)
    importer.run()
    fun namedMovements(events: List<ChangeEvent>) =
        events
            .filter { it.notes?.contains("Cards: ") == true }
            .map { "${it.change}|${it.notes}" }
            .groupingBy { it }
            .eachCount()
    assertEquals(
        namedMovements(replay.game.events.changesSinceSetup()),
        namedMovements(importer.agents.world.events.changesSinceSetup()),
    )
    assertEquals(
        text,
        GameArchiveExporter(
                importer.agents.world.recording(),
                GameConfig("ElysiumMap, PreludeExpansion", "Me"),
            )
            .export(),
    )
  }
}
