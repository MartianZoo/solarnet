# Human-readable game archives

> **Agent information:** Current game export/import behavior and planned work.
> **Read when:** changing archives, event reconstruction, or recorded card identities.

The language's priorities and accepted decisions are in the human-facing
[game archive language design](../GAME_ARCHIVE_LANGUAGE.md). This note owns implementation status.

## Single archive path

`GameArchiveExporter` and `GameArchiveImporter` live in `tfm-engine`. The exporter reads a
`GameRecording` and the original compact `GameConfig`; the importer submits explicit Pets tasks
through Agents with Player autoexecution disabled. There is no AUTO and no captured Agent-input
stream. `TaskLog`, `RecordedInput`, `GameFileImporter`, the full/short JSON codecs, and their hash
machinery have been removed. The engine still records events, and `GameRecording` still supports
in-memory passive playback. It no longer has a separate game-file codec.

Ordinary play is untracked. A leading `// track-cards: Hand` declaration opts into CardTracking;
`// track-cards: Hand, Selecting` also tracks offers. Each command carries its own `// cards:` list,
either at the end of the command line or on the immediately following comment line. The list names
the cards moved by that command, including indirect draws such as SearchForCard, in movement order.
Transfers use a single list; named plays, staging, returns of played events, and returns of the
revealed holding need no repeated identity. Extra, missing, or inconsistent names fail at that
command and restore its changes.
Annotations cannot supply names for a later command. Annotations without a tracking declaration,
or attached to headers or phase/player groups, are rejected. Ordinary comments remain ignored.
Admin cleanup derives the identities when its concrete removals discard the entire holding;
it needs no annotation. The old `Cards` ledger is no longer accepted. `SetupRules` preserves
premise-local Pets declarations, including custom player setup and solo neutral tile locations. The original
GameConfig keeps card pools compact rather than listing the entire resolved catalog.

`FullGameTest.completedGameArchive()` exports `.game` text. Every JVM replay run imports its
checked-in fixture through the same catalog and compares final inventory and pending tasks while
ignoring task IDs and event ordinals. It also compares each named card's sequence of location changes,
independently of other cards' ordering and amount grouping. The opt-in export hook writes and verifies
a fresh export without source commentary; card annotations remain. `dumpEventlog` imports `.game`
files before producing TSV. There is no JSON fallback. Active replay export tasks remove old JSON
files from the export directory before running.

Replay fixtures live under `modules/tfm-tests/src/jvmTest/resources/games/`, named for their
Kotlin test class. `activeReplayClasses` in `modules/tfm-tests/build.gradle.kts` selects the ordinary
replay suite; other replay classes run through the opt-in `archivedReplayTest`. Partial games are
included. Source comments, dialogue, corrections, uncertainty, and named-card evidence are
retained near the relevant entries; Kotlin-only TaskForm helper explanations remain in the test
source. Generation methods supply headings where the source otherwise had no heading. The Kotlin tests
retain their assertions and original commentary. Normal exports never overwrite these fixtures.
When a replay changes, update its fixture deliberately and preserve the surrounding comments.

## Migration verification

`./gradlew :tfm-tests:archiveDraftTest` uses the maintained November 11 replay fixture by default.
It compares each generation and final scoring, the multiset of all inventory changes, resolved
action order and choices, and repeat-export stability. It also checks malformed input and
incomplete/incorrect tasks. Optional paths are `-ParchiveFile=/absolute/input.game` and
`-ParchiveOutput=/absolute/output.game`; supplied input uses the current archive syntax.

The maintained checks are `ReplayExportExtension` for fixture/fresh-export final inventories and
pending tasks, `ArchiveDraftTest` for generation checkpoints and detailed round trips,
`GameArchiveInferenceTest` for preparation and ambiguity, and `GameArchiveResearchTest` for
research grouping. `TfmRoutinesTest` and `RoutineCommandTest` cover the shared operations and
REPL dispatch. Their sources and current runs establish coverage; historical suite counts do not
describe the current checkout.

`ArchiveDraftTest.stagedProjectSourceSurvivesExportAndImport` checks Self-Replicating Robots
with Mine still stored and after its discounted play. Both positions preserve inventory and pending
tasks through export/import and produce the same text when exported again. The played-card entry
retains its stored source rather than defaulting to Hand.

The combined archive/replay verification command is:
`./gradlew :tfm-tests:archiveDraftTest :tfm-tests:replayTest :tfm-tests:archivedReplayTest -PreplayExports`.
`GameArchiveAssertionTest` separately exercises in-file observations and their failure behavior.

## Current syntax and ownership

`Setup` and `Research` are phase-checked groups of explicit tasks; no discard counts are inferred.
`useAction1/2(Name)` is for action cards. It uses an already granted card action when present,
otherwise the existing card-action opener; standard projects follow the same rule.
`action(Name[, number])` invokes a modeled StandardAction; the action number defaults to 1.
For example, `action(TradeAction, 2)` chooses the Energy trade action. A policy action can name
its concrete provider, such as `ScientistsPolicy`, or the current `UsePolicyAction` provider.
Costs and availability remain model rules. Archives emit the recorded provider's name.
`exMachina(change, ...)` submits a correction group together as a single routine call. It takes
no body; the former braced spelling is rejected.
`exMachinaDropTask(instruction)` omits a matched pending step while retaining its continuation.
It accepts source qualification as `exMachinaDropTask(3 MC) VIA StandardTechnology` and supports
recipient-prefixed omissions inside another Player's action. Import uses the shared Agent matcher;
export reads the explicit skipped-removal event, keeping skipped and performed amounts separate.
`selectTask(...)` passes its whole Pets expression to `Agent.selectTask`. It takes no body.
A linked choice is recorded before its separately executed steps, for example:

```text
selectTask(OceanTile<Amazonis_05_10>! THEN -3 MC<Blue>)
OceanTile<Amazonis_05_10>
-3 MC<Blue>
```

The exporter obtains these choices from task edits that introduce a selected THEN continuation.
Modeled `PlayCard`/`UseAction` invocations already represented by shared routines do not get
duplicate selection lines. Player autoexecution remains disabled; normal Admin handling still applies.
The importer no longer accepts the superseded research-count, unqualified setup-discard, or
card-only action spellings. Blank lines group turns visually; they have no execution semantics.
When a different player's action begins while the previous player still holds the Baton, the
importer submits `Ok` to decline that player's optional second action. Baton completion itself is
Admin work. The exporter omits that decline only when the next recorded step is another player's
action; a trailing decline or a decline before intervening work remains explicit. Final greenery
uses explicit `Ok`, never player-submitted `PassBaton`.

Research normally renders as a single block per player per generation, containing the draw,
discard, payment, and purchase transfer. An explicit NOW release splits this grouping to keep the
release before its recipient's response. Explicit corrections stay nested as `exMachina(...)` calls
in that player's block. This intentionally collects each player's research even when the recording
interleaves players' draws and purchases; source comments retain the original observations and
timing. The importer needs no special handling for this grouping. `GameArchiveResearchTest` and
replay import/export comparisons exercise it; the transformation is not a general claim that
arbitrary pending tasks commute.

### Request-directed preparation

The importer inherits EACH/group expansion and OR inference from the shared `TaskMatcher`; it
has no retry loop that opens arbitrary pending work. The exporter's passive World supplies the
same custom metric implementations as live TFM (including Neighbor). It snapshots state before
structural choices and asks the matcher whether the next exact request identifies the recorded
root and chosen continuation. It omits that preparation only when the match agrees and no
intervening component changes or Admin work would move its evaluation. That request is kept
separate from later amount aggregation so the proof still describes the text actually emitted.

Group children are exported as the actual performed steps, not hidden behind a whole-group
instruction that would execute unperformed siblings in a partial game. The exporter retains
`selectTask` for different continuations with an equal first step, or to distinguish an exposed
task from a compatible task behind EACH. Selection refinement without intervening changes is
rendered as the final choice. Export allows a stop between actions with the usual action offer
still pending. It rejects an unfinished action, payment, or selected task.

`GameArchiveInferenceTest` covers shorter generated EACH/group/linked-choice output, partial
group execution, explicit ambiguous choices, and evaluation timing. `TaskPreparationTest` covers
shared matching, combined-total ambiguity, source qualification, deferral, selected tasks,
restoration, and refusing to bypass newly exposed Admin work. The exporter remains conservative:
it does not collapse a chain of multiple preparation steps, infer a total spread across hidden
children, or remove preparation across state changes.

Outside action bodies, explicit NOW releases remain separate from phase grouping so they precede
their recipient's performed or omitted response. Other phase grouping may collect each player's
tasks that were already eligible at the start of that block. Newly created tasks and work with a
later priority begin a new block. This keeps a later step behind the other players' earlier work. Amount grouping checks all recorded eligible tasks,
including tasks in subsequent blocks; it cannot emit a partial total because another player acted
between the matching gains. `VIA`, granted-action detection, and shared total matching use current
eligibility, since LATER/FINALLY priorities now persist until selection.

An ambiguous raw task can name its source: `Animal<Pets> VIA Pets` submits
`agent.doTask("Animal<Pets>", cn("Pets"))`. The ordinary matcher restricts candidates to that
context and applies its usual matching and total rules. A wrong source fails; the importer does
not try other sources or perform a separate match. VIA cannot qualify archive macros or blocks;
recipient-prefixed VIA responses are not implemented. The exporter conservatively adds a source
when other pending work could overlap. Combined complete totals deliberately remain unqualified.
A zero-result `BY Admin` request keeps that wrapper and its original request instead of becoming
an unqualified `Ok`.

Typed zero requests such as `-0 Plant<Green>` pass unchanged to the shared matcher. So does
`BY Admin`. Whether those qualifications may be omitted is a shared task-matching decision that
must apply equally to programmatic calls and archives, not a syntax exception in this importer.

### Strict prototype input

Recognized commands reject unused arguments and unexpected bodies, including empty braces on raw
Pets lines. Setup/research/production/solar labels require nonempty bodies. `exMachina(...)`
requires a nonempty correction group and rejects bodies.
Argument lists reject empty members and mismatched delimiters. Config and GlobalEventDeck must
be flat blocks in their defined positions; player names and listed event identities are checked.
`pay` parses each argument separately and requires exact positive integer amounts of supported
resources. It must not silently discard an Ok, zero amount, optional quantity, or extra statement.

The shared runtime accepts a distinct recorded global-event prefix, validates every listed name,
and throws when a draw would exceed it. The importer passes the prefix unchanged; it neither pads
the deck nor invents events. The failed Agent call rolls back, while earlier archive entries remain.

`pay` submits allocations in file order. Just before paying the exact-denomination remainder it
closes unused optional offers; it also closes the zero remainder after alternatives cover the bill.
For example, `pay(4 Titanium, 2 MC)` reduces the bill before paying its MC remainder.
Card-held resources use their ordinary Pets identity, e.g. `pay(2 Microbe<Psychrophiles>, 5 MC)`.
A recipient can pay inside another player's action, e.g. `Blue: pay(3 Heat, 2 MC)`. The payment
releases compatible NOW offers through the sending Agent and performs allocations and declines
through Blue's Agent. Failure restores both players' pending tasks and all spent resources.
A free play with no positive allocation retains an explicit zero payment task.
Card placement is an immediate model consequence once payment and requirement preparation have
finished. Player autoexecution is not required for that movement.
Nested card plays are flat: `playCard(SpaceElevator)`, the explicit Excentric Sponsor discount,
`pay(2 MC)`, and production effects can all appear in the enclosing Prelude body.
`pay(2 MC, 4 Titanium)` fails without spending either resource. No reordering or independence proof
is performed. Executable archive directives delegate to the same [Kotlin routines](ROUTINES.md)
used by the REPL; the importer owns headers, grouping, and source-line errors.

A nested recipient response such as `Pink: 4 MC` uses shared
`Agent.doTask(text, releasedBy = activePlayer)`. The shared matcher can combine Pink's existing tasks
and Green's pending NOW bodies addressed to Pink when their eligible amounts sum exactly to four.
It uses every matching amount, never searches for a subset, and excludes newly triggered rewards.
Releases and responses execute through their respective Players; failure restores the entire call.

An ordinary response matches the recipient's own tasks and eligible NOW bodies together before
anything is released. For example, a request for Pink's pending Plant leaves an unrelated NOW
release for Pink's MC in Green's queue.

Player-only blocks such as `Green { 92 VictoryPoint }` submit ordinary Pets requests. VictoryPoint
is now non-System, so final scoring waits for each Player's explicit total. The shared matcher
executes the individual scoring gains and losses, including zero-valued city scores; it does not
assign a balance. Winner determination waits until this work finishes. The prototype has no
scoring calculation or scoring autoexecution.

### Arithmetic inventory direction

The selected eventual goal is to read all changes to user-facing inventories from the file and
compute their totals without executing game rules. The owner has not selected `Iconic` versus
non-`System` as the exact criterion. Ruling bonuses remain deferred by the owner; explicit player
scoring is now implemented. Vermin queues its deductions directly to the affected Players.

The current model does not satisfy either blanket criterion:

- `Resource`, `Production` and `TerraformRating` are Iconic and non-System. Turmoil ruling
  payouts nevertheless execute through Admin because their unowned Party effects inherit that
  Actor. `TurmoilPhase` immediately applies the annual TR loss; `Party.FormGovernment` immediately
  applies chairman TR. These are real omissions from the arithmetic view.
- All six ruling bonuses should be considered together in the next model step. Ordinary explicit
  player dispatch is the promising mechanism; the exact sequencing must retain Reds' eligibility
  before chairman TR. Changing assignment or introducing a wait must not re-evaluate eligibility
  after the chairman gain. Existing programmatic replays must adapt to the shared rule.
- `PartyLeader` placement immediately demotes the former leader. That changes Iconic, non-System
  delegate inventories even when the original instruction is submitted by a Player. Player task
  assignment alone does not make every consequence explicit. Card construction similarly creates
  printed `Tag` parts without separate tasks.
- `VictoryPoint` is now Iconic and non-System; `ActionUsedMarker` remains both Iconic and System.
  Excluding System omits visible action-usage information; including every Iconic component includes derived tags and markers.
  Neither label currently stands for “all changes the human must explicitly execute.”
- Quantity and destination visibility is a separate requirement: `pay(8 Plant)` and
  `Heat FROM Energy` state concrete removals/gains (the omitted scalar is a single unit).
  `4* Microbe` requires state to determine the actual amount and holder. A finished archive must
  resolve those details if it claims arithmetic readability. `playCard(Name)` already names its
  inferred card movement, but does not enumerate the card's printed tags.

The relevant declarations are in Pets' `base/resources.pets`, `base/card-model.pets`,
`base/scoring.pets`, and `turmoil/classes.pets`. Do not compensate by manufacturing inventory
lines in the importer, adding hidden `exMachina` adjustments, or enabling player autoexecution.
Routing and automatic-effect changes belong in the shared model/engine; task matching belongs in
the shared matcher. Admin's automatic operation remains required for work still assigned to it.

## Assertions

The [language design](../GAME_ARCHIVE_LANGUAGE.md#assertions-and-executable-scenarios) owns the
observation semantics, scope limits, and distinction between authored and generated checks.
`TfmRoutines.registered` supplies `assert`; Kotlin callers, importer, and REPL share it. Its single
argument is a complete Pets `Requirement`, including commas and grouped alternatives. The routine
uses the same actor-context parsing and requirement evaluation as `Agent.has`, collecting the
queried metric values for a `RequirementException` if the check fails. It does no task handling.
The importer adds the source line; the REPL reports success or the failure details.

Checks use a named or inherited Player. A different Player's assertion inside an action is an
observation, not a recipient response: it releases no tasks and does not change turns. Admin has no
Agent, so global state is checked through a Player instead of an `Admin:` prefix.

`ActiveProtonFlowTest.game` contains intermediate and endpoint checks from original database saves
28 and 37. Resource, production, TR, and global-parameter values were checked against the preserved
JSON files under `_local/replays/Game20260920/Heroku-gadeac80e6446/`. Displayed MC production uses the
existing `PROD[MC] - ProdOffset<Class<MC>>` metric; no assertion-specific production rule was added.
The checked-in replay archives keep compact checkpoints for resources, production, TR, hand
counts, global parameters, notable card resources and events, and final outcomes. Combine related
checks at the same position; keep broad tag tallies, card-category totals, and unused-action counts
in Kotlin. A targeted tag or card check can still be useful when it explains the recorded play.
These expectations come from the existing tests, rather than observations generated from the
importing engine. Kotlin retains the full checks, named-hand tracking, board-rendering comparisons,
and checks whose exact intermediate action state is not reproduced by an archive statement. Direct `EVAL` award-metric
queries also remain in Kotlin: submitted Pets requirements currently reject `EVAL`.

Place each check at the corresponding stage of production, research, or play. Research groups can
have a different purchase order from the Kotlin replay: `SyntheticMagnetBurstTest.game` orders Green
before Pink in generation 2 to preserve the dashboard checkpoint between their purchases. When a
Kotlin Admin query counts owned components across the game, spell out that scope in the Player
assertion, such as `PartyDelegate<Anyone, Scientists>` or `TradeFleet<Player>`.

`GameArchiveAssertionTest` runs the file directly, and covers inherited/cross-player queries,
grouped alternatives, malformed conditions, source-line diagnostics, stopping before later entries,
and unchanged inventory, tasks, and history even when Player automatic execution is configured.
`RoutineCommandTest` checks both REPL spellings and the failure message. Many tests may remain in
Kotlin; making every test expressible is not a requirement.

Optional exporter-generated assertion stanzas at generation breaks remain low priority.
The exporter reads game events, not routine invocations; recording assertion calls is not part of
this design. A future option can use its reconstructed World and generation tracking. Define the
exact checkpoint first, including how phase grouping and automatic Admin work affect the observed
state. Generated checks must agree with the state reached at their emitted position during
re-import. No exporter option names or observation profiles are selected yet.

## Regenerating archives

Run `./gradlew :tfm-tests:replayTest :tfm-tests:archivedReplayTest -PreplayExports` to regenerate
fresh exports for the active and archived replay suites. Omit `archivedReplayTest` to run only
the active suite.
A specific replay may be selected with `--tests 'fully.qualified.TestClass'`. Files are under the
`tfm-tests` module's `generated/replay-event-logs` build directory, relocated beneath
`~/.gradle/solarnet-builds/` locally. Successful export runs must also pass live re-import checks.
Ordinary replay runs verify the checked-in fixtures and leave generated exports untouched.
Fresh exports are a starting point for fixture updates, not permission to discard authored comments
or reviewed assertions.

Regenerate after changing rules, replay choices, configuration, corrections, card identities, or
archive behavior. Preserve original source evidence separately; generated archives are not new
independent evidence. Comments are supported in authored archives, but generated exports omit them.
State-dependent requests such as `4* Microbe` still prevent a complete arithmetic inventory;
spelling an actual resolved amount is a shared matcher/model issue, not permission for an import
correction. Shared routine calls are available in the REPL; AUTO remains deferred.
