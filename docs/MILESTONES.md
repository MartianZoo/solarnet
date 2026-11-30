# Near-term milestones

Updated November 29, 2026, following the owner's annotations on the project assessment.

## What is decided, and what is proposed

The targets below are **owner-selected priorities**. They supersede older priority statements
where those conflict. The ranking, challenge cases, and completion criteria in this report are
**recommendations**, not additional owner decisions or claims of implemented behavior. This
documentation request does not start implementation of the proposed milestones.

This document owns the target record and proposed milestone acceptance. The
[Solarnet roadmap](SOLARNET_ROADMAP.md) and [Pets roadmap](PETS_ROADMAP.md) locate the longer-term
work. Technical contracts remain in their existing owning notes. A milestone does not silently
replace an engine, language, or game-rule contract.

The assessment scale was 1 = far below expectations, 2 = below, 3 = meets, 4 = exceeds,
5 = strongly exceeds. These are qualitative judgments, not percentages or test-coverage targets.
The architecture target deserves the strongest ambition; several application targets deliberately
stop at a useful, dependable first version.

| Area from the assessment | Assessment | Owner's current target |
| --- | ---: | --- |
| Dependable rules referee | 3 | **4: exceed expectations.** |
| Clear choices about what to do next | 2 | **3: solidly meet expectations.** |
| Iconography derived from rules | 1 | **Postponed for now**, still a longer-term goal. |
| Intelligible architecture with few exceptions | 3 | **5: strongly exceed expectations.** |
| Welcoming first hour | 2 | **At least 3.** |
| Comfortable playing interface | 2 | **2 or 3 is acceptable.** Bare-bones is fine; expose interaction with the engine instead of paving over it. |
| Create and share a rules puzzle | 2 | **Make this use case work.** No numerical target was specified. |
| Understand decisions after a game | 2 | **3.** |
| Experiment with computer players | 2 | **3.** |

Also selected: look for a few small, simple improvements that round out capabilities already rated
4 or 5. This is not permission to expand each into a major product.

Older preferences retained: keep ordinary meaning in Pets; remove machinery before adding it;
keep routines outside the model; keep Admin automatic even when Player automation is disabled;
preserve real player choices; keep source evidence and corrections honest; avoid comprehensive
counterfactual card valuation. Strategy, dealing, and the acceptance of online moves can remain
application responsibilities.

## Evidence baseline and how to judge completion

The assessment inspected main/work4 at `2f6b061f8`. On November 29, both
`./gradlew --offline test` and
`./gradlew --offline :tfm-tests:replayTest -PreplayExports` succeeded. The latter executed 27
active replays and verified their fresh exports by importing them again. The ordinary game suite
reported 1,308 cases with 26 skips; some JVM suites used cached results. These are dated evidence,
not future required counts. Recheck the revision and selected suites before reusing the results.

Committed Playground work at `041780692` on `playground-vibes` was inspected as a separate
prototype, not run or verified against current main. It has solo dealing, play prompts, recovery,
and history viewing. Its old recording imports and policies must be checked before reuse.
Neither a roadmap entry nor this branch inventory establishes present integration.

For each milestone, completion requires all its criteria, a reproducible demonstration, and
review of the resulting implementation under [REVIEW_CRITERIA](agents/REVIEW_CRITERIA.md).
Record the revision, exact commands or user steps, relevant artifacts, and remaining limitations
when reporting completion. Do not silently remove a difficult case, weaken an expectation, exclude
more content, or add corrections merely to obtain a pass. If a case exposes disproportionate
design cost, leave the milestone incomplete and explain the smallest promising next investigation.

Tests establish behavior. Architectural quality also requires a source review showing what became
simpler and what was removed. A future agent should distinguish **verified**, **partial**,
**not started**, and **needs user judgment**; passing tests alone cannot certify a rating of 5.
Existing capabilities count toward acceptance: do not rebuild them to claim new progress.

## Ranked work

Rank reflects the owner's targets, shared benefit, dependencies, and the chance of a coherent,
verifiable result. It is a work queue for the coming weeks, not a promise that the whole queue
fits in that period. Start M1 with its bounded standard-project slice; keep M2's real-rule cases
beside that work. Small M4/M5 work can proceed before the entire architectural goal is achieved.
M6 is largely independent. M7 should reuse the actual interaction surface established by M3.

| Rank | Milestone | Main target | Dependency |
| --- | --- | --- | --- |
| 1 | M1. An intelligible path from a chosen action to its completed consequences | Architecture 5 | Start from current rules and APIs |
| 2 | M2. A referee that earns trust in difficult combinations | Rules 4 | Coordinate systemic fixes with M1 |
| 3 | M3. Useful, honest guidance through ordinary decisions | Choices 3 | Use settled M1 semantics; do not wait for every redesign |
| 4 | M4. A rules puzzle another person can load and try | Working puzzle use case | Existing archives/history; M3 only for missing interaction needs |
| 5 | M5. A newcomer succeeds in the first hour | Onboarding at least 3 | Use M4's stable example; draft earlier |
| 6 | M6. A modest, trustworthy report about a card's actual contribution | Analysis 3 | Existing histories; no full action-search dependency |
| 7 | M7. A simple computer player completes real games | Computer players 3 | M3 plus an application-owned dealer |
| 8 | M8. Close a few small gaps in the capabilities already rated highly | Round out 4/5 areas | Select only independently small work |

### M1. An intelligible path from a chosen action to its completed consequences

**Outcome:** a programmer can follow why a player is allowed to act, what they choose and pay,
which consequences follow, whose response remains, and when another action becomes available.
The same model serves direct interaction, routines, and archives. The interface may expose real
tasks; it should not require the client to repair model bookkeeping.

**Why first:** architecture is the explicit 5 target. Payments and completion are shared pressure
points for choices, replays, puzzles, and bots. Hiding their complexity behind a larger facade
would miss the owner's goal.

**Current starting point:** phase progression is already authored and `TfmWorkflow` is gone.
Game World, engine, and Agent already have distinct responsibilities. Preserve those achievements.
The remaining pressure includes payment completion, the queued zero-MC remainder, broad barrier
gates before card entry, and clients' understanding of unfinished work. See
[payments](agents/PAYMENTS.md), [sequencing](agents/SEQUENCING.md), and
[routines](agents/ROUTINES.md).

**Deliver in reviewable slices:**

1. Start with ordinary paid standard projects: their effects and rebates should follow an
   intelligible purchase/completion rule. The existing TODO proposes a meaningful paid event;
   test that direction against removal or composition before choosing an implementation.
2. Carry the coherent rule through card play, mixed payments, and stored-card sources. Preserve
   requirements at their correct time and actual sources such as Self-Replicating Robots.
3. Review delegated and nested actions against the same explanation of outstanding work.
   Retain distinctions the game needs; remove obsolete helpers, compensating tests, and competing
   completion rules wherever the selected model supersedes them.

**Complete when:**

- Greenery/City standard projects with Standard Technology and CrediCor apply their appropriate
  rebates only after payment; a project cannot finance itself from its own rebate. Granted uses
  such as Established Methods retain their actual rules.
- A metal payment that clears the bill, including the Asteroid Rights situation documented in
  TODO, completes without a Player command whose only purpose is acknowledging zero money.
  Ordinary Player gains and meaningful choices remain explicit when automation is disabled.
- Card play from Hand and staging, a variable-cost card action, and a nested action such as Viron
  follow the selected lifecycle without card-specific client choreography.
- A greenery that triggers Philares makes the outstanding response and eligible next action
  intelligible. Giant Ice Asteroid with Arctic Algae retains the meaningful legal orders.
  These existing successful behaviors are preservation cases, not assumed missing features.
- Failed submissions restore exactly the documented scope. Earlier successful calls, task
  selection, undo, and archive reconstruction have consistent, demonstrated meanings.
- The same representative interactions work through direct Agent calls and the existing routine/
  archive path. A small ordinary card using existing mechanics needs no engine or client branch.
- A reviewer can trace those examples through a short account of ownership and consequences,
  and identify the permanent concepts, duplicated rules, or special cases removed. New concepts
  require a concrete Canon need and a net simplification. Review Pets meaning and renderer/client
  adaptation too; simplifying a caller by moving its special cases elsewhere does not pass.

**Not required:** compressing every action into a single API call, hiding the task queue, restoring
TfmGameplay, preserving obsolete APIs, or inventing a general operation framework. A payment
improvement alone does not establish that the entire architecture has reached 5.

The final review must cover the complete selected path through Pets, passive state, execution,
Agent assistance, and real consumers. Record before/after responsibility maps and concrete
examples of a rule edit becoming simpler. Explicitly judge remaining exceptions and cross-module
knowledge; moving complexity into the language or renderer does not remove it. Meeting the
behavioral criteria permits this design review, rather than predetermining its conclusion.

### M2. A referee that earns trust in difficult combinations

**Outcome:** difficult supported interactions have stronger evidence than isolated card tests or
a large content count. The support claim tells a user which combinations are dependable.

**Proposed first completion scope:** remove the known interaction exclusions for Preservation
Program with Terraforming Deal and Reds, and for Ecology Experts with the tag reactions of Viral
Enhancers, Ecological Zone, Decomposers, and GMO Contract. These are concrete challenges to
composition, not instructions to add recognizers for those names. Payment cases in M1 count as
shared evidence rather than duplicated work.

**Complete when:**

- The chosen interactions produce the intended resource/TR/tag consequences through ordinary
  gameplay, including the point at which eligibility is decided. Expected results have an
  independent rule basis; disputed rulings remain explicitly unresolved until researched under
  repository guidance. Current output is not an oracle.
- Those combinations can be selected normally. A former intended-behavior test is enabled only
  after its behavior works; contrary defect characterizations and incompatibility metadata are
  updated together. Add observable checks for cases currently supported only by inference.
- Negative cases cover an illegal attempt from a realistic position and demonstrate restoration,
  including failure after a cost or effect would otherwise have changed state.
- Existing relevant replays, archive imports/exports, and affected platform checks still pass
  without changed historical facts, new correction workarounds, or fewer assertions.
- The support inventory distinguishes modeled items, excluded combinations, approximations,
  disputed expectations, and absent content. Remaining limitations are linked to focused evidence.

**Limit:** this finite milestone is evidence toward 4, not a proof of every possible game.
Real Helion, exact Head Start timing, New Holland, Automa, and every awkward expansion combination
are not silently added to the scope. Keep them visible. Do not earn apparent reliability simply
by shrinking the supported game. If the proposed composition cases demand a larger redesign,
report that conflict with M1 instead of abandoning the architecture target.

### M3. Useful, honest guidance through ordinary decisions

**Outcome:** a bare-bones client can ask whose decision is pending, obtain manageable choices,
submit an answer, and see the result or a useful reason to reconsider. The user can still interact
directly with the engine.

**Complete when:**

- Demonstrate a finite ordinary corpus: mixed-resource payment, a placement, a card resource target,
  a numeric amount including optional zero, a linked choice, and another player's response.
  Use payment tests, Giant Ice Asteroid/Arctic Algae, and Philares where appropriate. Add Project
  Eden in a position where an early placement can leave no room for its required city.
- For that fully known corpus, guidance supports successful completion and detects the demonstrated
  dead ends. Distinguish immediately admissible candidates from proved complete continuations and
  genuinely unresolved cases. Reporting everything as unknown does not meet the target.
- No potentially viable option is removed merely because search is incomplete or the choice looks
  strategically poor. Missing card information remains visible as uncertainty. Exhaustiveness
  claims have evidence; a sole displayed answer is not automatically forced.
- Numeric choices use useful bounds, ranges, or lazy access; the client never materializes the
  whole integer domain. An expensive analysis reports progress or uncertainty without freezing
  ordinary interaction. Record observed response times for the demonstration, not an invented SLA.
- Drafts can be revised or abandoned without changing the game. Probing choices leaves the source
  world unchanged; a failed submission gives the caller a coherent retry or undo path.
- Guidance still works with Player autoexecution off; Admin remains automatic. Another player's
  decision stays attributed to that player. A direct, fully specified request remains available.
- The thin client consumes shared assistance rather than implementing another legality checker.

**Scope limit:** meeting expectations does not require exhaustive search for every Pets construct,
automatic Player advancement, an optimal action recommendation, or a new decision-graph storage
model. The governing rules remain in [AGENT_CONTRACT](agents/AGENT_CONTRACT.md) and
[DECISION_GRAPH](agents/DECISION_GRAPH.md). Inspect the existing Playground experiment before
reimplementing it, but port only coherent current-API work.

### M4. A rules puzzle another person can load and try

**Outcome:** send a small bundle of inspectable files to another person; they load the same
position, understand a challenge, try legal continuations, reset, and share an attempt.

**Complete when:**

- A documented entry point loads a supplied scenario without editing Kotlin or needing private
  `_local` material. Configuration, required content, acting player, and all information needed
  for the challenge are included. Anonymous cards are labeled as such; unavailable identities
  are never silently invented.
- Supply two examples: a short deliberately constructed puzzle and a position reached from a
  distributable replay prefix. Each has an explicit starting observation, a challenge stated in
  game terms, and a known successful continuation checked by ordinary engine execution.
- An impossible attempt or disallowed move in each example fails coherently; the user can restore
  the start and try again. Provide any claimed impossibility proof separately from mere failure
  of a search to find a solution.
- The recipient sees the same relevant resources, tableau, board, turn/phase, and pending work.
  An exported attempt can be imported and checked against its stated outcome.
- Record producing rules/revision information sufficient to reproduce the examples, and give
  an actionable failure for unavailable content or incompatible input.
- A second fresh session can perform the instructions using only the shared files and docs.

**Smallest direction:** try existing `.game` prefixes, corrections, assertions, and history
controls first. Restrict initial checkpoints to positions already supported between completed
actions. The challenge can be ordinary text. No new snapshot codec, puzzle language, hosted
gallery, shareable URL, or arbitrary mid-action persistence is required.

This promotes scenario sharing from the old "later" plan to a near-term use case.
[PLAYGROUND](PLAYGROUND.md) owns presentation; [EXPORT](agents/EXPORT.md) owns archive semantics.

### M5. A newcomer succeeds in the first hour

**Outcome:** a programmer who knows Terraforming Mars but has no Solarnet context can experience
the model, make a small change, and understand the result without agent-only documentation.

**Complete when:**

- From a clean checkout, the documented prerequisites and commands start the supported workbench.
  A scripted check also exercises the installation/startup path without relying on private files.
- A single maintained tutorial loads M4's simple scenario, inspects a pending task, submits a
  decision, explains the resulting changes, demonstrates a rejected move, restores a position,
  and exports or shares the continuation.
- Explain Pets, Game World, engine, Agent, and automatic Admin work at their first practical use.
  Include a compact Kotlin example through production APIs and a tiny card or rule variation
  using existing mechanics. Test helpers are not presented as the public API.
- Replace or clearly retire obsolete introductory examples on that path, including the screenshot
  of historical test helpers in `example-usage.md`. Link limitations at the point they matter.
- A human unfamiliar with the project can finish the walkthrough in approximately an hour,
  with observed stumbling points recorded and resolved. Until a human trial happens, label
  automated or agent walkthroughs as provisional evidence rather than claiming newcomer success.

**Limit:** a polished manual, video course, or redesigned player UI is unnecessary.
The worked example and its commands should remain runnable so future API changes expose drift.
Start documentation early; finalize it against the interaction chosen by the earlier milestones.

### M6. A modest, trustworthy report about a card's actual contribution

**Outcome:** given a recorded game, answer what playing a card cost, what it actually produced,
when those results occurred, and which later decisions activated its effects. Supply evidence for
judgment without pretending to compute the objectively correct purchase decision.

**Complete when:**

- Produce a reusable report, rather than a hardcoded narrative, from at least two available
  recorded games. A CLI report or TSV plus brief readable explanation is sufficient.
- Include direct gains/costs, triggered gains, resource-consuming actions, production changes,
  and recorded scoring where available. State the measurement period and distinguish acquisition,
  play, and activation costs. Unknown costs are unknown, not assumed to be 3 MC.
- Use a small evidence corpus with distinct difficulties: Arctic Algae activated by another
  player's ocean; a discounting card such as Earth Catapult or Advanced Alloys; an action that
  consumes resources; and a production or card-resource scoring example. The Cosmic Proton
  investigation supplies candidates whose current events must be rechecked.
- Show provider, recipient, triggering play, timing, and inspectable event references for reported
  gains. Joint effects remain joint facts; row and column views cannot double count them.
- Keep money, resources, production, and VP separate. A capped discount is not ordinary income;
  do not claim a unique per-provider saving when the evidence supports only a combined reduction.
  Production increases and subsequent income cannot both be counted as the same extra payoff.
- Label corrections, partial histories, unavailable identities, and unsupported attribution.
  Such rows must not silently become earnings, zero returns, or legal-play examples.
- Validate expected totals for the reviewed cases from independently checked events and source
  evidence where available. Explain clearly what the report cannot infer about opportunity cost,
  foreseeable outcomes, or strategic quality.

**Limit:** no universal resource valuation, complete origin tracking for pooled resources,
counterfactual removal-and-replay, card grade, or learning system is required. Keep reporting outside
the gameplay model. [ATTRIBUTION](agents/ATTRIBUTION.md) owns the accounting distinctions and
remaining research questions.

### M7. A simple computer player completes real games

**Outcome:** a developer can run a modest policy, inspect its games, and replace its decision rule
without reimplementing Terraforming Mars.

**Complete when:**

- Provide a headless run with a small explicit rules configuration, proposed initially as
  Tharsis solo with Corporate Era and the ordinarily supported card pool. Record exclusions
  before evaluating results; do not discard inconvenient seeds after observing failures.
- A simple baseline and a modest alternative policy consume the same decision facilities available
  to a human client. Strategy may rank choices; it must not implement card consequences, bypass
  costs, use corrections, or receive future draws as strategic input.
- An application-owned seeded dealer supplies legal identities and handles exhaustion under the
  chosen rules. Inspect and adapt the existing Playground dealer before creating another.
  Deck handling is not a reason to move secret custody or full card identities into the engine.
- Run a predeclared batch, proposed as 20 fixed seeds per policy. Every supported case reaches a
  rules-defined ending without human repair or a silent stalled task. Record wins/losses, available
  final scores, and run times. A lost solo game is a valid result and does not require invented VP.
- Identical rules, seed, and policy reproduce the meaningful decisions and outcome. Save an
  inspectable archive and replay the resulting games through the ordinary importer.
- Demonstrate a human and a policy continuing an equivalent supplied position through the same
  interaction path. Replacing the policy requires no engine changes.

**Limit:** no competitive win-rate target, MCTS framework, reinforcement learning, multiplayer
matchmaking, or every-expansion support. The 20-seed proposal is a practical completion sample,
not statistical proof of strength or reliability. Unknown analysis must have an honest handling
path; it is not a license to remove legal moves. This milestone creates an actual bot client,
not strategic choice-making inside every generic Agent.

### M8. Close a few small gaps in capabilities already rated highly

**Outcome:** remove unfinished edges from existing strengths without starting another broad
architecture or product program. The proposed M8 scope is the author/inspect/execute example and
the remaining IDE integration check. The other rows below are small finishing opportunities owned
by M2, M4, or M6, not extra requirements added to M8.

**Complete when:** the author/inspect/execute example and the actual IDE source/artifact workflow
both satisfy their rows below, have reproducible evidence, and fit the cost guards. If either
requires a broad new capability, defer it explicitly and leave M8 partial; do not quietly substitute
a smaller demonstration and report the milestone complete.

| Candidate | Concrete completion evidence | Cost guard |
| --- | --- | --- |
| Archive and history usability (currently 4/5) | M4's small files work in a fresh session, declare their provenance, preserve a recorded correction, and allow inspect/try/reset/export. Existing line-numbered import failures are retained and demonstrated. | Reuse the current formats and history; do not replace them. |
| A compact "why" demonstration (4) | Explain an ocean-to-Arctic-Algae chain with source and trigger links; explain a discount separately from income. M6 can supply this from the same event extraction. | No second history representation or comprehensive explanation engine. |
| Finish the author/inspect/execute loop (fan authoring 4, semantic browsing 5, English 4) | A small new card using ordinary mechanics is described, queried, rendered, and played; changing its amount changes each relevant view. A deliberately unsupported construct remains visibly unsupported. | Reuse existing tests/tools; no editor, icon generator, or identity-specific renderer branch. |
| Resolve the remaining developer integration uncertainty (portability 4) | Follow documented source/artifact selection, and record an actual IDE navigation/editing check across Pets and Solarnet. Command-line isolation is already tested. | Do not turn this into hosted publication or the Git-repository split. |
| Make confidence claims easier to inspect (testing 4, breadth 5) | A short current support/evidence index points to enabled tests, known skips, exclusions, and replay provenance; M2's inventory supplies it. | Link existing evidence instead of maintaining another copied catalog or claiming combinatorial coverage. |

The authoring example can also serve M5; the archive, confidence, and explanation improvements
belong to M4, M2, and M6 respectively. Count each delivered outcome once.
Do not start another project just to move a score from 4 to 5. Strong existing capabilities need
preservation and a few useful examples more than indiscriminate expansion.

## What this deliberately leaves for later

- Derived iconography is postponed, not abandoned. The execution/English/icons trifecta remains
  a longer-term goal and does not block the near-term milestones.
- A tactile tabletop, elaborate animations, and polished player workflows are optional later
  presentation work. An understandable task window and plain commands can satisfy current needs.
- Online multiplayer infrastructure, drafting, arbitrary suspended-operation persistence,
  exhaustive content coverage, and an optimized second engine are not newly selected priorities.
- RL payoff prediction, competitive bot strength, comprehensive causal analysis, and a hosted
  puzzle community are extensions beyond the useful first versions requested here.
- Existing exploratory branches and open issues retain their evidence value; this ranking does
  not authorize wholesale merges or turn every experiment into required implementation.

The most useful first delivery is M1's paid-standard-project slice, reviewed against M2's
observable-rule standard. The first outward-facing delivery should be M4's small shared puzzle
with an early M5 walkthrough. This provides feedback on the actual model while keeping the
architecture target demanding and the application ambitions deliberately modest.
