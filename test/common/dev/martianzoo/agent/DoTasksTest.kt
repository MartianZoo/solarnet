package dev.martianzoo.agent

import dev.martianzoo.agent.AutoExecPolicy.EAGER
import dev.martianzoo.agent.AutoExecPolicy.NONE
import dev.martianzoo.agent.AutoExecPolicy.SOLE_TASK
import dev.martianzoo.engine.Engine
import dev.martianzoo.engine.testGamePremise
import dev.martianzoo.pets.Parsing.parse
import dev.martianzoo.pets.api.Exceptions.LimitsException
import dev.martianzoo.pets.api.Exceptions.TaskException
import dev.martianzoo.pets.ast.InstructionTree
import dev.martianzoo.testsupport.PLAYER1
import dev.martianzoo.testsupport.PLAYER2
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import kotlin.test.Test

internal class DoTasksTest {
  @Test
  internal fun executesTheWholeAtomizedAmountChosenFromAnAlternative() {
    val game =
        Engine.newGame(
            testGamePremise(
                """
                CLASS Rating : Atomized { This: Coin }
                CLASS Coin
                CLASS Heat
                """
            )
        )
    val player = Agents(game)[PLAYER1].also { it.autoExecPolicy = NONE }
    player.addTasks("2 Rating OR 2 Heat")

    player.doTasks("2 Rating")

    player.count("Rating") shouldBe 2
    player.count("Heat") shouldBe 0
    player.count("Coin") shouldBe 0
    player.tasks.ids().size shouldBe 2
  }

  @Test
  internal fun combinesResolvedAmountsAndPreservesTheirContinuations() {
    val game =
        Engine.newGame(
            testGamePremise(
                """
                CLASS Coin
                CLASS Marker
                CLASS First
                CLASS Second
                """
            )
        )
    val player = Agents(game)[PLAYER1].also { it.autoExecPolicy = NONE }
    player.runOperation("2 Marker")
    player.addTasks("Coin / Marker THEN First, 3 Coin THEN Second")

    player.doTasks("5 Coin", "First", "Second")

    player.count("Coin") shouldBe 5
    player.count("First") shouldBe 1
    player.count("Second") shouldBe 1
    game.isIdle() shouldBe true
  }

  @Test
  internal fun combinesDifferentScalarsAndPreservesBothContinuations() {
    val game = Engine.newGame(testGamePremise("CLASS Coin\nCLASS First\nCLASS Second"))
    val player = Agents(game)[PLAYER1].also { it.autoExecPolicy = NONE }
    player.addTasks("2 Coin THEN First, 3 Coin THEN Second")

    player.doTasks("5 Coin", "First", "Second")

    player.count("Coin") shouldBe 5
    player.count("First") shouldBe 1
    player.count("Second") shouldBe 1
    game.isIdle() shouldBe true
  }

  @Test
  internal fun combinesAtomizedGainsWithoutIncludingNewlyTriggeredTasks() {
    val game = Engine.newGame(testGamePremise("CLASS Rating : Atomized { This: Rating }"))
    val player = Agents(game)[PLAYER1].also { it.autoExecPolicy = NONE }
    player.addTasks("3 Rating")

    player.doTasks("3 Rating")

    player.count("Rating") shouldBe 3
    player.tasks.ids().size shouldBe 3
  }

  @Test
  internal fun prefersAnExistingTaskOverTheSumOfOtherTasks() {
    val game = Engine.newGame(testGamePremise("CLASS Coin"))
    val player = Agents(game)[PLAYER1].also { it.autoExecPolicy = NONE }
    val siblings = player.addTasks("Coin, 2 Coin")
    player.addTasks("3 Coin")

    player.continueOperation { doTasks("3 Coin") }

    player.count("Coin") shouldBe 3
    player.tasks.ids() shouldBe siblings.toSet()
  }

  @Test
  internal fun rejectsAPartialSumWithoutChoosingASubset() {
    val game = Engine.newGame(testGamePremise("CLASS Coin"))
    val player = Agents(game)[PLAYER1].also { it.autoExecPolicy = NONE }
    val tasks = player.addTasks("Coin, 2 Coin, 4 Coin")

    shouldThrow<TaskException> { player.continueOperation { doTasks("3 Coin") } }

    player.count("Coin") shouldBe 0
    player.tasks.ids() shouldBe tasks.toSet()
  }

  @Test
  internal fun doesNotCombineOtherTypesOrOtherActorsTasks() {
    val game = Engine.newGame(testGamePremise("CLASS Coin\nCLASS Plant", players = 2))
    val agents = Agents(game)
    val player = agents[PLAYER1].also { it.autoExecPolicy = NONE }
    val other = agents[PLAYER2].also { it.autoExecPolicy = NONE }
    val plants = player.addTasks("3 Plant")
    player.addTasks("Coin, 2 Coin")
    val otherCoins = other.addTasks("4 Coin")

    player.continueOperation { doTasks("3 Coin") }

    player.count("Coin") shouldBe 3
    player.count("Plant") shouldBe 0
    player.tasks.ids() shouldBe plants.toSet()
    other.tasks.ids() shouldBe otherCoins.toSet()
  }

  @Test
  internal fun combinesRemovals() {
    val game = Engine.newGame(testGamePremise("CLASS Coin"))
    val player = Agents(game)[PLAYER1].also { it.autoExecPolicy = NONE }
    player.runOperation("5 Coin")
    player.addTasks("-2! Coin, -3! Coin")

    player.completeOperation { doTasks("-5 Coin") }

    player.count("Coin") shouldBe 0
    game.isIdle() shouldBe true
  }

  @Test
  internal fun combinesNetGainWithAnEarlierRemovalWithoutRequiringStartingStock() {
    val game = Engine.newGame(testGamePremise("CLASS Coin"))
    val player = Agents(game)[PLAYER1].also { it.autoExecPolicy = NONE }
    player.addTasks("-5! Coin, 6! Coin, 35! Coin")

    player.doTasks("36 Coin")

    player.count("Coin") shouldBe 36
    game.isIdle() shouldBe true
  }

  @Test
  internal fun doesNotUseASameDirectionSubsetWhenOtherChangesArePending() {
    val game = Engine.newGame(testGamePremise("CLASS Coin"))
    val player = Agents(game)[PLAYER1].also { it.autoExecPolicy = NONE }
    val tasks = player.addTasks("-4! Coin, 2! Coin, 2! Coin")

    shouldThrow<TaskException> { player.continueOperation { doTasks("4 Coin") } }

    player.count("Coin") shouldBe 0
    player.tasks.ids() shouldBe tasks.toSet()
  }

  @Test
  internal fun usesTheWholeNetTotalEvenWhenAnIndividualTaskHasThatAmount() {
    val game = Engine.newGame(testGamePremise("CLASS Coin"))
    val player = Agents(game)[PLAYER1].also { it.autoExecPolicy = NONE }
    player.addTasks("-5! Coin, 27! Coin, 5! Coin")

    player.doTasks("27 Coin")

    player.count("Coin") shouldBe 27
    game.isIdle() shouldBe true
  }

  @Test
  internal fun rollsBackEverySummedTaskIfALaterTaskFails() {
    val game = Engine.newGame(testGamePremise("CLASS Coin { HAS MAX 3 This }"))
    val player = Agents(game)[PLAYER1].also { it.autoExecPolicy = NONE }
    player.addTasks("2! Coin, 2! Coin")
    val before = game.events.nextOrdinal

    shouldThrow<LimitsException> { player.continueOperation { doTasks("4 Coin") } }

    game.events.nextOrdinal shouldBe before
    player.count("Coin") shouldBe 0
  }

  @Test
  internal fun doesNotFallBackAfterAMatchingTaskFailsExecution() {
    val game = Engine.newGame(testGamePremise("CLASS Coin { HAS MAX 1 This }"))
    val player = Agents(game)[PLAYER1].also { it.autoExecPolicy = NONE }
    player.addTasks("2! Coin, Coin!, Coin!")
    val before = game.events.nextOrdinal

    shouldThrow<LimitsException> { player.continueOperation { doTasks("2 Coin") } }

    game.events.nextOrdinal shouldBe before
    player.count("Coin") shouldBe 0
  }

  @Test
  internal fun doesNotResolveAnAmbiguousMatchByCombiningIt() {
    val game = Engine.newGame(testGamePremise("CLASS Coin\nCLASS Marker\nCLASS Other"))
    val player = Agents(game)[PLAYER1].also { it.autoExecPolicy = NONE }
    player.addTasks("(2 Coin OR Marker), (2 Coin OR Other)")
    val before = game.events.nextOrdinal

    shouldThrow<TaskException> { player.continueOperation { doTasks("2 Coin") } }

    game.events.nextOrdinal shouldBe before
    player.count("Coin") shouldBe 0
  }

  @Test
  internal fun doesNotCombineTasksWithDifferentQuantifiers() {
    val game = Engine.newGame(testGamePremise("CLASS Coin"))
    val player = Agents(game)[PLAYER1].also { it.autoExecPolicy = NONE }
    player.addTasks("2! Coin, 3? Coin")
    val before = game.events.nextOrdinal

    shouldThrow<TaskException> { player.continueOperation { doTasks("5 Coin") } }

    game.events.nextOrdinal shouldBe before
    player.count("Coin") shouldBe 0
  }

  @Test
  internal fun retainsEarlierStepsAndDoesNotAttemptLaterStepsWhenAnArgumentFails() {
    val game =
        Engine.newGame(
            testGamePremise(
                """
                CLASS Coin
                CLASS Marker
                CLASS Plant : Atomized { HAS MAX 1 This }
                CLASS Last
                """
            )
        )
    val player = Agents(game) { NONE }[PLAYER1]
    player.addTasks("Coin, Marker, 2! Plant, Last")

    shouldThrow<LimitsException> { player.doTasks("Coin", "Marker", "2 Plant", "Last") }

    player.count("Coin") shouldBe 1
    player.count("Marker") shouldBe 1
    player.count("Plant") shouldBe 0
    player.count("Last") shouldBe 0
    player.doTask("Last")
    player.count("Last") shouldBe 1
  }

  @Test
  internal fun anEscapingFailureRestoresAContinuingOperation() {
    val game = Engine.newGame(testGamePremise("CLASS Coin\nCLASS Plant { HAS MAX 1 This }"))
    val player = Agents(game) { NONE }[PLAYER1]
    player.addTasks("Coin, 2! Plant")
    val before = game.events.nextOrdinal

    shouldThrow<LimitsException> { player.continueOperation { doTasks("Coin", "2 Plant") } }

    game.events.nextOrdinal shouldBe before
    player.count("Coin") shouldBe 0
  }

  @Test
  internal fun anEscapingFailureRestoresACompletingOperationUsingTheAgentDirectly() {
    val game = Engine.newGame(testGamePremise("CLASS Coin\nCLASS Plant { HAS MAX 1 This }"))
    val player = Agents(game) { NONE }[PLAYER1]
    player.addTasks("Coin, 2! Plant")
    val before = game.events.nextOrdinal

    shouldThrow<LimitsException> { player.completeOperation { player.doTasks("Coin", "2 Plant") } }

    game.events.nextOrdinal shouldBe before
    player.count("Coin") shouldBe 0
  }

  @Test
  internal fun aFailureCaughtInsideAnOperationRetainsEarlierSteps() {
    val game = Engine.newGame(testGamePremise("CLASS Coin\nCLASS Plant { HAS MAX 1 This }"))
    val player = Agents(game) { NONE }[PLAYER1]
    player.addTasks("Coin, 2! Plant")

    player.continueOperation {
      shouldThrow<LimitsException> { doTasks("Coin", "2 Plant") }
    }

    player.count("Coin") shouldBe 1
    player.count("Plant") shouldBe 0
  }

  @Test
  internal fun caughtAutomaticFailureRestoresTheStepInsideAnOperation() {
    val game =
        Engine.newGame(
            testGamePremise(
                """
                CLASS Coin
                CLASS Trigger { This: 2! Plant }
                CLASS Plant { HAS MAX 1 This }
                CLASS Skip
                """
            )
        )
    val player = Agents(game) { SOLE_TASK }[PLAYER1]
    // Keep both submissions as choices; only Trigger's Plant consequence runs automatically.
    player.addTasks("Coin OR Skip, Trigger OR Skip")

    player.continueOperation {
      doTask("Coin")
      shouldThrow<LimitsException> { doTasks("Trigger") }
      player.count("Coin") shouldBe 1
      player.count("Trigger") shouldBe 0
      player.count("Plant") shouldBe 0
    }
  }

  @Test
  internal fun returnsAllChangesAndOnlyNewTasksStillPendingAfterTheLastStep() {
    val game =
        Engine.newGame(
            testGamePremise(
                """
                CLASS First { This: Next, Pending }
                CLASS Next { This: Later }
                CLASS Pending
                CLASS Later
                CLASS Existing
                """
            )
        )
    val player = Agents(game) { NONE }[PLAYER1]
    player.addTasks("First, Existing")

    val result = player.doTasks("First", "Next")

    result.changes.map { it.change.gaining?.type?.className.toString() } shouldBe
        listOf("First", "Next")
    result.tasksSpawned.map { game.tasks.getTaskData(it).instruction.toString() }.toSet() shouldBe
        setOf("Pending!", "Later!")
  }

  @Test
  internal fun anEmptySequenceDoesNotTriggerPlayerAutomaticExecution() {
    val game = Engine.newGame(testGamePremise("CLASS Coin"))
    val player = Agents(game) { EAGER }[PLAYER1]
    player.addTasks("Coin")
    val before = game.events.nextOrdinal

    val result = player.doTasks()

    result.changes shouldBe emptyList()
    result.tasksSpawned shouldBe emptySet()
    game.events.nextOrdinal shouldBe before
    player.count("Coin") shouldBe 0
  }

  @Test
  fun agentCombinesIncomeWhileEngineStillRequiresIndividualTasks() {
    val game = Engine.newGame(testGamePremise("CLASS Coin\nCLASS Rating"))
    val player = Agents(game)[PLAYER1].also { it.autoExecPolicy = NONE }
    player.exMachina("20 Rating")
    player.addTasks("-5! Coin, 6! Coin, Coin / Rating")
    val before = game.events.nextOrdinal

    shouldThrow<TaskException> {
      game.actorEngine(PLAYER1).doTask(parse<InstructionTree>("21! Coin"))
    }
    game.events.nextOrdinal shouldBe before
    player.doTask("21 Coin")

    player.count("Coin") shouldBe 21
    game.tasks.isEmpty() shouldBe true
  }

  @Test
  fun explicitTaskIdAndSelectionKeepOtherAmountsPending() {
    for (selected in listOf(false, true)) {
      val game = Engine.newGame(testGamePremise("CLASS Coin"))
      val player = Agents(game)[PLAYER1].also { it.autoExecPolicy = NONE }
      val offsetting = player.addTasks("-5! Coin, 5! Coin")
      val income = player.addTasks("27! Coin").single()

      if (selected) {
        player.selectTask(income)
        player.doTask("27 Coin")
      } else {
        player.doTask("27 Coin", income)
      }

      player.count("Coin") shouldBe 27
      player.tasks.ids() shouldBe offsetting.toSet()
    }
  }

  @Test
  fun anUnspecifiedAmountPreventsCombiningTheOtherAmounts() {
    val game = Engine.newGame(testGamePremise("CLASS Coin"))
    val player = Agents(game)[PLAYER1].also { it.autoExecPolicy = NONE }
    val fixed = player.addTasks("2 Coin, 3 Coin")
    player.addTasks("X Coin")

    player.doTask("5 Coin")

    player.count("Coin") shouldBe 5
    player.tasks.ids() shouldBe fixed.toSet()
  }

  @Test
  internal fun choosingAnAmountAlsoBindsTheDeferredContinuation() {
    val player =
        Agents(Engine.newGame(testGamePremise("CLASS Coin\nCLASS Marker"))) { NONE }[PLAYER1]
    player.addTasks("X Coin THEN X Marker")
    player.doTask("3 Coin")
    shouldThrow<TaskException> { player.doTask("2 Marker") }
    player.doTask("3 Marker")
    player.count("Coin") shouldBe 3
    player.count("Marker") shouldBe 3
  }
}
