package dev.martianzoo.tfm.engine

import dev.martianzoo.agent.Agents
import dev.martianzoo.pets.Parsing.parse
import dev.martianzoo.pets.ast.ClassName
import dev.martianzoo.pets.ast.ClassName.Companion.cn
import dev.martianzoo.pets.ast.Expression
import dev.martianzoo.pets.types.ClassTable
import dev.martianzoo.state.Actor.Companion.ADMIN
import dev.martianzoo.state.GameEvent.ChangeEvent

/** Card identities belong to the current archive command, never to a later matching movement. */
internal class ArchiveCards(private val agents: Agents, private val selecting: Boolean) {
  private var start = 0
  private var supplied = emptyList<ClassName>()
  private val tracker =
      CardTracking.start(agents, requireSelectingNames = selecting) { missing ->
        val offset =
            agents.world.events
                .changesSince(start)
                .takeWhile { it.ordinal < missing.event.ordinal }
                .filter { needsNames(it, selecting, agents.world.classTable) }
                .sumOf { it.change.count } + missing.event.change.count - missing.count
        supplied.drop(offset).take(missing.count).also {
          require(it.size == missing.count) {
            "Missing // cards: names for ${missing.event.change}"
          }
        }
      }

  fun perform(cards: List<ClassName>, block: () -> Unit) {
    start = agents.world.events.nextOrdinal
    supplied = cards
    try {
      agents.world.timeline.atomic {
        block()
        val actual =
            agents.world.events
                .changesSince(start)
                .filter { needsNames(it, selecting, agents.world.classTable) }
                .flatMap(::names)
        require(actual == cards) { "// cards: expected $cards, moved $actual" }
      }
    } finally {
      supplied = emptyList()
    }
  }

  fun finish() = tracker.requireComplete()

  companion object {
    fun names(event: ChangeEvent): List<ClassName> =
        event.notes
            ?.lineSequence()
            ?.singleOrNull { it.startsWith("Cards: ") }
            ?.removePrefix("Cards: ")
            ?.split(", ")
            ?.map { parse<ClassName>(it) }
            .orEmpty()

    fun needsNames(event: ChangeEvent, selecting: Boolean, classes: ClassTable): Boolean {
      val gain = event.change.gaining
      val loss = event.change.removing
      fun tracked(expression: Expression?): Boolean =
          expression != null &&
              classes
                  .getClass(expression.className)
                  .isSubtypeOf(classes.getClass(cn("CardBack"))) &&
              expression.arguments.any {
                it.className == cn("Hand") || (selecting && it.className == cn("Selecting"))
              }
      val gaining = tracked(gain?.expressionFull)
      val removing = tracked(loss?.expressionFull)
      if (!gaining && !removing) return false
      if (event.actor == ADMIN && gain == null) return false
      // Plays, staging, and returns of played events already carry the face in their types.
      if (
          removing &&
              gain?.expressionFull?.descendantsOfType<ClassName>()?.any {
                classes.getClass(it).isSubtypeOf(classes.getClass(cn("CardFront")))
              } == true
      )
          return false
      if (gaining && loss?.className == cn("PlayedEvent")) return false
      // Public Plans returns the same revealed holding; the tracker already knows its names.
      if (
          gaining &&
              gain?.expressionFull?.arguments?.any { it.className == cn("Hand") } == true &&
              loss?.expressionFull?.arguments?.any { it.className == cn("Revealed") } == true
      )
          return false
      return true
    }
  }
}
