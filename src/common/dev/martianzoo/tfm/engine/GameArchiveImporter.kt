package dev.martianzoo.tfm.engine

import dev.martianzoo.agent.Agent
import dev.martianzoo.agent.Agents
import dev.martianzoo.agent.AutoExecPolicy.NONE
import dev.martianzoo.catalog.ClassSelection
import dev.martianzoo.catalog.GameConfig
import dev.martianzoo.pets.Parsing
import dev.martianzoo.pets.Parsing.parse
import dev.martianzoo.pets.Parsing.parseClasses
import dev.martianzoo.pets.ast.ClassName
import dev.martianzoo.pets.ast.InstructionGroup
import dev.martianzoo.pets.ast.InstructionTree
import dev.martianzoo.state.Actor.Companion.ADMIN
import dev.martianzoo.state.Player
import dev.martianzoo.tfm.canon.Canon
import dev.martianzoo.tfm.canon.TfmCatalog

/**
 * Interprets a human-readable Terraforming Mars archive through Agents with Player autoexecution
 * disabled. [catalogForConfig] supplies custom content when required; ordinary imports use Canon.
 * Construction validates headers and creates the game. Call [run] once to execute the entries. A
 * `// track-cards: Hand` or `// track-cards: Hand, Selecting` declaration opts into [CardTracking].
 * Each command's `// cards:` annotation supplies its card identities; ordinary comments are
 * ignored. `assert(requirement)` observes the named or inherited Player's state without performing
 * work, including when it names another Player inside an action. Failed checks stop at their source
 * line.
 */
public class GameArchiveImporter(
    source: String,
    catalogForConfig: (GameConfig) -> TfmCatalog = { Canon },
) {
  private data class Entry(
      val text: String,
      val line: Int,
      val body: List<Entry>? = null,
      val cards: List<ClassName> = emptyList(),
  )

  private var tracking: Boolean? = null
  private val entries = parseEntries(source)

  private fun header(index: Int, name: String): Entry =
      requireNotNull(entries.getOrNull(index)) { "Missing $name block" }
          .also {
            require(
                it.text == name &&
                    it.cards.isEmpty() &&
                    it.body != null &&
                    it.body.all { child -> child.body == null && child.cards.isEmpty() }
            ) {
              "Archive line ${it.line}: expected a flat $name block"
            }
          }

  private val configEntry = header(0, "Config")
  private val configLines = configEntry.body!!
  private val names =
      TfmRoutines.splitArguments(
              requireNotNull(configLines.firstOrNull()) { "Config needs players" }.text
          )
          .also { names ->
            require(
                names.isNotEmpty() &&
                    names.distinct().size == names.size &&
                    names.all { Regex("[A-Za-z][A-Za-z0-9_]*").matches(it) && it != "Admin" }
            ) {
              "Config needs distinct player names"
            }
          }
  private val config =
      GameConfig(configLines.drop(1).joinToString("\n") { it.text }, *names.toTypedArray())
  private val deck = header(1, "GlobalEventDeck").body!!.map { parse<ClassName>(it.text) }
  private var bodyStart = 2
  private val rules =
      entries.getOrNull(bodyStart)?.takeIf { it.text == "SetupRules" }?.also { bodyStart++ }

  private fun pets(entry: Entry): String =
      entry.also { require(it.cards.isEmpty()) { "Cards cannot annotate setup rules" } }.text +
          (entry.body?.joinToString("\n", " {\n", "\n}") { pets(it) } ?: "")

  private val localRules =
      rules
          ?.let {
            require(it.cards.isEmpty()) { "Cards cannot annotate setup rules" }
            requireNotNull(it.body).flatMap { rule -> parseClasses(pets(rule)) }.toSet()
          }
          .orEmpty()
  private val localSelections =
      config.includedClassNames.intersect(localRules.map { it.className }.toSet())
  private val premise =
      catalogForConfig(config)
          .gamePremise(
              config.copy(includedClassNames = config.includedClassNames - localSelections),
              additionalClassDeclarations = localRules,
          )
          .let {
            it.copy(
                drawOrder = deck,
                classSelections = it.classSelections + localSelections.map(::ClassSelection),
            )
          }
  /** The imported live game, including any successfully executed prefix after a failure. */
  public val agents: Agents = Agents(TfmEngine.newGame(premise), TfmRoutines.registered) { NONE }
  private val cardNames = tracking?.let { ArchiveCards(agents, it) }
  private val players =
      agents.world.actors.filterIsInstance<Player>().associate { it.toString() to agents[it] }

  /** Executes the archive once. Malformed entries and illegal tasks fail with their source line. */
  public fun run(afterEntry: () -> Unit = {}) {
    agents.transact {
      agents.world
          .actorEngine(ADMIN)
          .addTasks(
              InstructionGroup.of(Parsing.parse<InstructionTree>("SetupPhase FROM BootstrapPhase!"))
          )
    }
    entries.drop(bodyStart).forEach {
      execute(it, null, true)
      afterEntry()
    }
    cardNames?.finish()
  }

  private fun execute(entry: Entry, inherited: Agent?, topLevel: Boolean) {
    try {
      if (entry.text in players) {
        require(entry.cards.isEmpty()) { "Cards annotate a command, not a player block" }
        require(topLevel && inherited == null) { "Player blocks must be at top level" }
        require(!entry.body.isNullOrEmpty()) { "Player block requires a nonempty body" }
        entry.body.forEach { execute(it, players.getValue(entry.text), topLevel) }
        return
      }
      val prefix = Regex("^(\\w+):\\s*(.*)$").matchEntire(entry.text)
      val agent =
          prefix?.let { players.getValue(it.groupValues[1]) }
              ?: requireNotNull(inherited) {
                "A player is required"
              }
      val qualified =
          (prefix?.groupValues?.get(2) ?: entry.text).split(Regex("\\s+VIA\\s+"), limit = 2)
      val text = qualified.first()
      val context = qualified.getOrNull(1)?.let { parse<ClassName>(it) }
      val call = Regex("(\\w+)\\((.*)\\)").matchEntire(text)
      val name = call?.groupValues?.get(1) ?: text
      val routine = TfmRoutines.registered[name]
      val args =
          call
              ?.groupValues
              ?.get(2)
              ?.let {
                routine?.arguments(it) ?: TfmRoutines.splitArguments(it)
              }
              .orEmpty()
      val expectedArgs =
          when {
            name in TfmRoutines.phaseGroups -> 0..0
            else -> routine?.argumentCount
          }
      require(
          context == null ||
              (entry.body == null && (expectedArgs == null || name == "exMachinaDropTask"))
      ) {
        "VIA qualifies a Pets task or exMachinaDropTask"
      }
      if (expectedArgs != null) {
        require(args.size in expectedArgs) { "Unexpected arguments for $name: $args" }
      }
      when {
        name in TfmRoutines.phaseGroups ->
            require(!entry.body.isNullOrEmpty()) { "$name requires a nonempty body" }
        (routine != null && !routine.startsAction) || name == "pass" ->
            require(entry.body == null) { "$name does not take a body" }
        expectedArgs == null -> require(entry.body == null) { "Unknown block: $text" }
      }
      if (name in TfmRoutines.phaseGroups)
          require(entry.cards.isEmpty()) {
            "Cards annotate a command, not a phase block"
          }
      fun perform(block: () -> Unit) {
        val cards = cardNames
        if (cards != null) cards.perform(entry.cards, block) else block()
      }
      // A recipient's explicit request may include several pending NOW releases.
      if (
          !topLevel &&
              inherited != null &&
              inherited !== agent &&
              name != "exMachina" &&
              name != "assert"
      ) {
        require(
            (expectedArgs == null || name in setOf("pay", "exMachinaDropTask")) &&
                entry.body == null
        ) {
          "A recipient response must be a Pets task, pay, or exMachinaDropTask"
        }
        require(context == null) { "VIA on a recipient response is not supported" }
        perform {
          if (routine != null) agent.doRoutine(name, *args.toTypedArray(), releasedBy = inherited)
          else agent.doTask(text, releasedBy = inherited)
        }
        return
      }
      perform {
        when {
          name == "exMachinaDropTask" && context != null ->
              agent.exMachinaDropTask(args.single(), context)
          routine != null -> agent.doRoutine(name, *args.toTypedArray())
          name in TfmRoutines.phaseGroups -> TfmRoutines.checkPhase(agents, name)
          context == null -> agent.doTask(text)
          else -> agent.doTask(text, context)
        }
      }
      entry.body.orEmpty().forEach { execute(it, agent, false) }
      if (topLevel && routine?.startsAction == true) {
        check(agent.has("MAX 0 ActionScope")) { "Action effects are unfinished" }
      }
      check(agent.autoExecPolicy == NONE)
    } catch (failure: Exception) {
      throw IllegalStateException(
          "Archive line ${entry.line}: ${entry.text}\n${failure.message}",
          failure,
      )
    }
  }

  private fun parseEntries(source: String): List<Entry> {
    val lines = mutableListOf<Entry>()
    source.lineSequence().forEachIndexed { i, raw ->
      val text = raw.substringBefore("//").trim()
      val comment = raw.substringAfter("//", "").trim()
      when {
        comment.startsWith("track-cards") -> {
          require(text.isEmpty() && lines.isEmpty() && tracking == null) {
            "Archive line ${i + 1}: tracking must be declared once before Config"
          }
          tracking =
              when (comment) {
                "track-cards: Hand" -> false
                "track-cards: Hand, Selecting" -> true
                else -> error("Archive line ${i + 1}: expected // track-cards: Hand[, Selecting]")
              }
        }
        comment.startsWith("cards:") -> {
          require(tracking != null) { "Archive line ${i + 1}: cards require // track-cards:" }
          val names =
              TfmRoutines.splitArguments(comment.removePrefix("cards:").substringBefore("//")).map {
                parse<ClassName>(it)
              }
          require(names.isNotEmpty()) { "Archive line ${i + 1}: empty card annotation" }
          if (text.isNotEmpty()) lines += Entry(text, i + 1, cards = names)
          else {
            val previous = lines.lastOrNull()
            require(
                previous != null &&
                    previous.line == i &&
                    previous.cards.isEmpty() &&
                    previous.text != "}"
            ) {
              "Archive line ${i + 1}: cards must immediately follow their command"
            }
            lines[lines.lastIndex] = previous.copy(cards = names)
          }
        }
        text.isNotEmpty() -> lines += Entry(text, i + 1)
      }
    }
    var cursor = 0
    fun block(nested: Boolean): List<Entry> {
      val result = mutableListOf<Entry>()
      while (cursor < lines.size) {
        val entry = lines[cursor++]
        val (text, line) = entry
        if (text == "}") {
          require(entry.cards.isEmpty()) { "Archive line $line: cards must annotate a command" }
          require(nested) { "Unexpected } at line $line" }
          return result
        }
        result +=
            if (text.endsWith("{")) entry.copy(text = text.dropLast(1).trim(), body = block(true))
            else entry
      }
      require(!nested) { "Missing closing brace" }
      return result
    }
    return block(false)
  }
}
