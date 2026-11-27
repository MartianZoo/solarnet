# Engine interaction contract

This document describes the current implementation in this checkout. It separates engine
transactions from the surrounding Agent call and from whole game actions. Historical experiments,
owner decisions, and verification evidence are retained in
[ENGINE_TRANSITION_RESULTS.md](ENGINE_TRANSITION_RESULTS.md). Possible changes appear only in the
[appendix](#appendix-further-work-under-consideration).

## Responsibility and scope

The engine interprets submitted instructions, enforces the modeled rules, and maintains reversible
game state, including mandatory Admin execution. Agents exist only for Players and supply
client-facing assistance and configured Player automatic behavior. The Agents session owns
application-input checks and grouped-call rollback. The engine does not authenticate callers;
[ADVERSARIAL.md](ADVERSARIAL.md) describes the surrounding application's responsibilities.

Admin has no Agent and no client to supply choices. It remains an Actor with an ActorEngine for
task assignment, event attribution, and administrative engine commands. The required automatic behavior is the work that supported
Canon rules actually assign to Admin. Setup supplies information that rules cannot determine:
Turmoil's event order (which may be a recorded prefix) and solo neutral tile locations are in the
resolved premise and exported game files. Drawing beyond the supplied event order fails. Admin
draws the next event and handles neutral delegate placement without incoming event identities or
delegate choices.

Player inference is a limited convenience, not a promise to solve every underspecified request.
Players can supply more specific instructions. Supporting hypothetical Admin tasks or general
Player choice search is not a completeness requirement. Neither an engine transaction nor an Agent
call proves that all remaining tasks of a game action can eventually finish.

## State, transactions, and calls

A World contains component counts, tasks, effects, and event history on a single reversible timeline.
Calls are serial. Checkpoints and nested restoring scopes refer to that same timeline; they are not
concurrent transactions. Restoration is limited to retained engine history and engine-owned state.
Arbitrary Kotlin side effects, application state, and external notifications are not undone.

An **engine transaction** performs a command attributed to an Actor. Its work includes task edits,
requested changes, required-part construction, dependent removals, recursive immediate (`::`)
effects, invariant checks, and admission of resulting tasks. Invariants are checked after each
elementary change and its immediate consequences; a later ordinary group member cannot repair an
earlier member's invalid result. Direct mandatory `Die` fails when admitted.

A task command finishes eligible Admin work in separate transactions before returning. Selection
and narrowing also finish transfers to Admin. A selected Player task retains priority. Queue edits
and corrections remain primitives: adding or removing a task does not itself execute its body;
a session call handles resulting eligible Admin work. Internal interpretation trials deliberately
stop at their tested transaction and do not execute newly queued Admin tasks.

An **Agent call** runs the requested engine work, mandatory Admin work, configured Player automatic
work, and applicable application/completion checks. These may be several transactions. For example,
using AI Central can run System bookkeeping and return with its Player draw task still pending.
A pass can trigger production and the next generation before returning.

`doTask` and `doTasks` must not return successfully without completing every instruction named in
their text arguments. They reject text containing `THEN`: callers submit the current step and then
submit later steps separately. A current step can create child tasks or enqueue a `THEN`
continuation without executing that later work. For example, executing an `EACH` task can finish the
named `EACH` instruction by creating its individual child tasks.

`doTasks(a, b, c)` is a sequence of individually atomic `doTask` calls. If `c` throws, its changes
are restored, `a` and `b` remain completed, and later arguments are not attempted. The failed call
returns no result. A successful call reports the combined changes and surviving new tasks across
all steps. An empty sequence does nothing. The event history retains successful steps; a failed
later step does not erase them.

Each engine task command restores its transaction and subsequent mandatory Admin transactions on
an escaping `Throwable`. Other Agent mutation
calls restore the entire call on an escaping failure, including successful earlier transactions
in that call. An enclosing operation or Agent call still restores its whole block when failure
escapes, even if it originated in `doTasks`. A task-submission failure caught inside an operation
block restores the failed step but retains earlier steps. A later failed call does not automatically undo
an earlier call that already returned successfully.
For example, requesting AI Central's nonexistent second action fails without consuming its valid
first action. [Timeline](../../src/common/dev/martianzoo/engine/Timeline.kt) specifies restoration
limits; [EX_MACHINA.md](EX_MACHINA.md) describes corrections separately.

`TaskResult` covers retained changes throughout the call, in event order, and spawned tasks still
pending at return. Changes restored before return are not reported as retained results. The event
log preserves the detailed transaction history.

## Identifying the permitted task

Task matching reads descriptions; it does not execute competing tasks to choose the successful
permission. It combines the submitted instruction with a pending task's restrictions. A task ID
identifies an exact task, and a context component's class can disambiguate otherwise matching tasks.

Calculated matching is supported when unique. Gates and metric wrappers can be omitted from the
submitted text, but the engine still checks their requirements and amounts. A failed gate can
identify the intended task so the actual unmet requirement can be reported. A request naming a
map tile is distinct from a request creating the map area itself.

Several matching tasks are interchangeable only when their functional data agree: instruction,
continuation, assignee, selection, and deferral. IDs and originating causes do not distinguish
otherwise equivalent tasks; the executed task's actual cause remains in history. Different
continuations require disambiguation even when the immediate reward is identical.
When matching offers differ only in their instruction, prefer a strictly narrower offer if the
matched instruction and preparation steps agree. This uses Pets narrowing without executing
candidates. For example, taking Pets' animal preserves Viral Enhancers' plant-or-animal choice.
Incomparable offers and different continuations still require disambiguation.

`TaskMatcher` supplies the same read-only matching to execution and archive rendering. A request
can identify work inside EACH, an OR arm, or a group. It must identify a unique structural path
among both directly available work and work behind containers. Opening that path and performing
the requested child is a single restoring command; other children remain pending. No ordinary
change or THEN tail is executed to search for a match. OR arms permitting the same operation
remain equivalent when their only difference is an already satisfied gate on that operation. Existing selection, priority, actor, and
context restrictions still apply. A container with its own continuation or newly exposed eligible
Admin work must currently be opened explicitly. `selectTask` chooses from currently exposed work
without opening containers; it can explicitly choose the complete shorter arm of an OR whose
other arm has the same head and a different continuation.

The read-only instruction evaluator is shared with execution, rather than reimplemented by the
exporter. A match establishes permission compatibility, not successful effects or invariant
checks. Execution still validates the requested change and restores all preparation on failure.

Separate pending tasks are separate permissions. Agent can translate an explicitly submitted
resource total into several permitted changes, as with production income. Each change retains its
own effects and follow-up work; the engine does not replace them with a net change or choose among
permissions by trying their outcomes.

The shared total matcher includes matching zero-valued calculations, so a final VP total also
consumes cities that score zero. Scoring gains and losses are Player tasks; ending the game waits
for them before determining the multiplayer winner.

`recipient.doTask(text, releasedBy = activePlayer)` extends the same amount matching to current
NOW bodies addressed to that recipient. It executes each release and recipient response through
the corresponding Agent, records those steps separately, and restores the entire call on failure.
The candidate snapshot excludes newly triggered rewards; a combined request must equal the whole
matching total. For a non-total request, ordinary matching compares the recipient's own tasks
with available NOW bodies before releasing any work. Participating Player autoexecution is
suppressed during the explicit steps.

## Selection, narrowing, and execution

Selection chooses pending work; narrowing supplies a compatible choice. Both can retain partial
choices in the selected task without executing its component changes. Choosing a target can permit
further evaluation, including its AMAP amount. No transaction stays open while a person chooses.
Evaluated and closed instructions can still fail when executed.

Agent task-instruction strings accept the `EACH` shorthand specified in `Agent` to identify an
applicable container without copying its formula or looking up its ID.

Groups, `EACH`, and dispatches exposed by selection retain their parent until execution. Executing
that parent admits its children and consumes it. Ordinary initial admission still normalizes literal
groups into independent tasks, removes literal zero/Ok work, and separates eligible sequences.
A group submitted for execution processes its own admitted member IDs, not unrelated reactions or
continuations. Transfer to a different Actor stops the submitting Actor from executing that work.

Ordinary task additions and dropping a different task are refused while a task is selected.
Dropping the selected task is an explicit correction facility, not an in-game way around priority.
`exMachina` remains available and preserves selected choices and already calculated amounts.
`exMachinaDropTask` uses ordinary request matching to omit the current step while retaining its
bound continuation; see [correction handling](EX_MACHINA.md#omitting-an-evidenced-task).

### Linked instructions

A `THEN` instruction remains joined while a shared type or amount required by its current step is
unbound. A caller may identify and narrow it by its first step alone when that identifies a unique
task. The engine carries the first step's type and X bindings into every later step. For example,
`-2X Foo THEN 3X Bar` accepts `doTask("-4 Foo")` and leaves `6 Bar` pending; `-3 Foo` cannot bind an
integer X and fails. `Task.bindXTo` can also explicitly bind X. A first-step request may omit its
gate; the engine retains that condition and checks it after shared choices are bound.

For example, a normal blue-card action is offered as use the chosen action card, then mark that same
card used. A caller can submit `UseAction<AiCentral, Action1>`; the engine binds the later
`ActionUsedMarker<AiCentral>` consistently. Supplying Inventors Guild for that later step would be
incompatible. TaskForm can construct the complete binding from a guided choice.

After binding, the task exposes its current instruction and stores its continuation separately.
The caller can then narrow or execute just that current instruction without repeating the
continuation. The continuation is admitted when the task finishes, without special priority; it
does not wait for reactions queued by that task. Nested composition follows the existing Pets
restriction that a group cannot be a left operand of `THEN`; no second continuation slot exists.
See [SEQUENCING.md](SEQUENCING.md) for authored sequencing and [TASK_HANDLING.md](TASK_HANDLING.md)
for the automatic normalization inventory.

## Determining an executable instruction

After identifying a task, the engine combines its restrictions with the request and evaluates gates,
metrics, dependencies, and supported forced deductions. When choices still need narrowing, its finite
transaction analysis covers fixed mandatory/optional gains and removals, full-form transmutation
pairs, and OR alternatives composed of those changes. Optional changes include zero and every
positive amount through the authored count. Unbound X and unsupported forms are not searched by
inventing an amount range.

Each candidate is tried in a disposable World through its complete requested transaction. This
includes immediate effects, required/dependent parts, final checks, continuation admission, and
transaction-completion dispatch of eligible deferred instructions. Trials leave the source World
and its listeners untouched.
Custom Kotlin effect objects and their external side effects are not copied.

- A complete analysis with exactly a single successful closed instruction permits execution.
- Multiple distinct successes require a more specific request, even if their resulting counts agree.
- No successful candidate in a complete analysis rejects the request.
- Unsupported or unfinished analysis reports `IncompleteAnalysisException`; it is not proof of
  impossibility or uniqueness. This is a subtype of `NotFullySpecifiedException`, so callers that
  distinguish incomplete analysis check the subtype. There is no elapsed-time cutoff.

For example, a city request may evaluate to Normal City when Capital cannot complete the requested
transaction. Land Claim's immediate cube removal participates in tile-placement validation.
Protected Habitats' direct rejection participates when its task is admitted.

**Newly queued tasks are not executed to prove a candidate.** This includes subsequent Admin work.
A candidate can succeed and then encounter a later Admin failure, which restores the enclosing
Agent call. This distinction prevents task order from becoming a way to choose the interpretation
of the original request.

The finite analysis is shared by explicit Player execution and Admin. Its implementation does not
constitute a general Player inference promise. [QUANTIFIERS.md](QUANTIFIERS.md) owns quantity rules:
AMAP uses current capacity, while mandatory and optional positive changes can be validated through
immediate effects that repair a temporary violation.

## Which task acts next

| Priority | Work |
| --- | --- |
| P0 | The selected task, for any Actor |
| P1 | Ordinary Admin tasks |
| P2 | Ordinary Player tasks |
| P3 | LATER tasks, Admin before Player |
| P4 | FINALLY tasks, Admin before Player |

Selected work excludes competing tasks. If the selected task becomes System work needing no narrowing or has
an explicit Admin assignment, Admin executes that same selected task. Separately created Admin
work waits for it to finish. A selected Player task takes precedence over ordinary Admin work.

### Admin's choices and retries

The engine always runs eligible Admin work; Player policy and replay settings cannot disable it. Admin attempts
eligible tasks FIFO at the earliest pending deferral. After a success it starts a fresh pass,
retrying earlier failures. A complete nonempty pass with no success throws, even if Player work
could make a task executable. An unfixed
choice, false gate, or unavailable change does not authorize returning control to ordinary Player
work. On a stalled pass, missing application input takes precedence, then incomplete analysis,
then a retained rule failure. Escaping failure restores the whole engine command and, when
enclosed in a session call, that entire call.

Direct engine calls provide mandatory processing and recovery. The session passes its application
check through the enclosing `ActorEngine.transact` call; the check runs after each Admin attempt.
`InputRequiredException` allows retry after other Admin progress. Checks remain scoped to that
session call: independent engine calls and speculative worlds do not acquire them. A session/call
scope must enclose attributed engine transactions. Starting `transact` inside an already-open
`transaction` is rejected before its block runs; otherwise Admin events could join the Player
transaction or outlive the session's input check.
Admin finishes when no eligible Admin work remains or selected Player work takes priority.
Deferred Admin work participates only when no earlier work remains anywhere in the World.

Pending tasks retain their `LATER` or `FINALLY` priority until selected. `LATER` is eligible only
while no ordinary task remains; `FINALLY` is eligible only while neither ordinary nor `LATER`
work remains. Selection makes that task ordinary and selected (P0); it does not promote siblings.
If execution queues earlier work, that work delays the remaining deferred tasks. Newly admitted
work at the same deferral shares its priority with existing work; there are no deferred batches.
Eligible nested LATER/FINALLY dispatch instructions are performed at transaction completion.

Solar Probe's deferred flip waits for its draw and other ordinary work.
[Canon game flow](../../pets/docs/agents/GAME_FLOW.md#baton-action-offers-and-rotation) describes
how Baton uses these priorities to complete turns.

### Task handoffs during an active Player's turn

NOW and SOON distinguish immediately selected recipient work from ordinary queued recipient work.
The active Player chooses when to release each selected task to its recipient. That Player then
narrows and executes through their own Agent while the active Player retains the baton. Each
release is a separate task handoff, even when a later task belongs to the same bonus. An
instruction-side `BY` change of assignee is not, by itself, this kind of handoff. The active Player
cannot supply the recipient's choice.

Pluto colony bonuses use this ordering: the active Player starts the owner's draw/discard chain;
PlutoLock protects that owner's unfinished bonus. Another bonus for the same owner cannot begin
until the first is completed. Another owner's bonus has its own lock. The active Player also
schedules the later offered handoff. Philares resource choices likewise belong to its owner.

## Agent policies, call helpers, and corrections

Each Agent belongs to an Agents session. That session supplies Player policies and application
validation; separate sessions sharing a World do not inherit each other's settings. AutoExecLoop
runs optional Player policies; the engine finishes eligible Admin work around commands. Players
default to NONE, leaving their work pending until explicitly submitted; Admin remains automatic.
SOLE_TASK and EAGER remain configurable Player policies; EAGER can choose successful Player work in queue order. This is
existing behavior, not a guarantee that Player choices are strategically equivalent.

The current `runOperation`/`beginOperation`/`continueOperation`/`completeOperation` helpers retain
the existing decision marker and FINALLY-based completion convention. Their grouping remains under
API review; it is not a separate game lifecycle. Nested calls share the
World's restoration depth, with outermost completion/application callbacks. Missing application
card information remains distinct from an engine choice.

`Agent.exMachina` is the correction entry point. It allows System edits, runs required construction,
dependent removal and immediate effects, suppresses ordinary `:` effects, and checks final structural
validity. Explicit `SOON` dispatches inside `::` add pending work. It rejects added unfinished
MustCleanUp work. It preserves existing tasks, their selected choices, and previously calculated
amounts. There is no separate `sneak` command or completion
hook that leaves earlier changes committed after callback failure. See [EX_MACHINA.md](EX_MACHINA.md).

## Appendix: further work under consideration

These items are not claims of implemented behavior or requirements to build a general solver.

- **Canon-driven Admin analysis:** extend inference only when an actual supported Admin task needs
  it. Keep incomplete analysis distinct from a rule failure. Measure actual expensive cases before
  adding work limits. Player inference may remain limited or be reduced.
- **Player assistance:** menus that prove their choices, safe automatic policies, whole-action
  completion search, and outcome comparison belong to [DECISION_GRAPH.md](DECISION_GRAPH.md) and
  [AGENT_CONTRACT.md](AGENT_CONTRACT.md). Project Eden can place greenery on the only remaining
  legal city space and fail later; avoiding that choice requires looking at later tasks.
- **Legacy Agent call grouping:** reconsider the existing decision/FINALLY conventions and the
  remaining engine callback coordinator only against concrete callers; no replacement framework is selected.
- **Corrections and undo:** correction-time recalculation and a separate undo checkpoint for a NOW
  recipient remain open. Current recipient undo can return to before the active Player's handoff.
- **Model sequencing:** audit ordering-only immediate effects in payments, wild-tag setup, and
  government formation. Also investigate an amount evaluation that turns a THEN head into a group;
  current group admission releases its continuation, and no Canon failure has been established.
- **AMAP and diagnostics:** investigate actual Canon cases before changing capacity semantics.
  Distinguishing an Admin model defect from a rejected Player request, and whether a later failure
  ever needs to undo an earlier completed call, remain design questions.

Bounded follow-ups are recorded in [TODO.md](../../TODO.md). Historical implementation steps and
superseded open decisions are evidence in the results document, not additional requirements.
