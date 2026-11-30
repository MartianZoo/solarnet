# FAQ

### What are the goals of this engine?

The [November 29 target record and proposed milestones](MILESTONES.md) capture the current
priorities. The owner-selected targets supersede older priority statements; the suggested work
order and detailed completion criteria are recommendations.

The defining tier is exceptional software and language design: a small, precise semantic model;
ordinary game meaning expressed through Pets rather than card-specific orchestration; and one source
capable of driving execution, natural language, iconography, and analysis. Exact source-backed
replays are indispensable evidence that this model actually works across a whole game.
Architecture should strongly exceed expectations, and rules fidelity should exceed them.
Making actions and payments an intelligible lifecycle is the proposed first area of work.
Derived iconography remains a longer-term goal and is postponed for now.

Choice guidance and the newcomer's first hour should at least meet expectations. Creating and
sharing a rules puzzle should work. Basic post-game analysis and simple computer-player experiments
are also near-term goals, each aiming to meet expectations. The playing interface can remain
bare-bones and expose the engine's actual interactions.

An independent executable conformance suite, excellent diagnostics for incorrect Pets, generative
testing, and material performance improvements remain valuable broader directions. Small, simple
finishing improvements to capabilities already rated highly are worthwhile.

Broad official-card completeness, general reuse, fan material, and comprehensive strategic
analytics should not distort the core design. Useful first versions of the selected puzzle,
analysis, and computer-player use cases are sufficient; they do not imply a polished game service
or a sophisticated AI program.

The REgo PLastics command-line interface is intentionally just a way to interact with the
low-level engine; turning it into a polished player interface is not a goal.

### Could this engine be used for other games?

Any board game with entirely discrete mechanics *can* be implemented on Solarnet, but it wouldn't necessarily be a good fit.

It's true that the game engine itself doesn't really know anything about plants, city tiles, action cards, etc. All that comes from the `.pets` and `.json5` files. Nevertheless, everything about the engine and the Pets language has designed toward TfM's peculiarities -- the deep mechanical nature of the game. I would expect most other games would probably feel "shoehorned in". Still, it might be worth doing that shoehorning anyway; I'm really not sure. The perfect candidate would be a game that relies heavily on triggered effects and... counting things. Again, not really a high priority.

### Why is using the REPL such a pain in the ass?

You're speaking directly to the engine API, and the engine is extremely low-level. It doesn't care about being easy to use.

### Where are the rest of the cards?

There are currently over 570 cards supported. The full inventory and remaining card and non-card components are listed at [what is supported](../pets/docs/what-is-supported.md).

### Does Solarnet use any house rules?

Only for a few exceptionally minor edge cases. They are listed in the [incompatibilities table](../pets/docs/what-is-supported.md#incompatibilities).

### What about Turmoil?

Turmoil is largely implemented, including all its Global Events and all six parties. The
[support inventory](../pets/docs/what-is-supported.md) lists the remaining card exceptions.

### Could I add my own fan cards?

See the [Pets FAQ](../pets/docs/faq.md#could-i-add-my-own-fan-cards).

### What could potentially get built around this?

The shared semantic source is central to Solarnet. The current milestones select a modest
post-game report, runnable shared puzzles, and a simple computer-player experiment; the broader
possibilities below remain longer-term directions.

* The same semantic source should drive execution, icon grammar, natural language, and analysis.
  This single-sourcing was what initially drew me into all this. It would be cool if from looking at
  a card you *know* how it has to work, because it could hardly do otherwise.
* Logfile analysis. Solarnet logs are a fully detailed record of the game, in a very analyzable form. For example, for any card, you could pretty easily find out how much that card actually "paid out" over the course of the game. It would be great to build a queryable database out of this stuff.
* I hope it might be good for training AI players. Since the cards are fully introspectable (i.e. code can use the Pets AST API directly), the AIs could make use of cards they'd never seen before.
* Parity tests between it and any other engine out there. Whether that turns up bugs in this engine, that engine, or both, it'll be a useful activity.
* Fan cards and fan variants, of course... *eventually*. We must focus on the core stuff for now.
* The optimized engine alluded to above.

### Can we please improve the error messages? They're almost mocking me.

See the [Pets FAQ](../pets/docs/faq.md#can-we-please-improve-the-error-messages-theyre-almost-mocking-me).

### What do the FryxFolk think of this project?

They haven't responded yet.

### Why is it in Kotlin?

Several reasons

* I needed to learn it for my job
* It interoperates well with Java, Javascript, and other things
* It's an awesome language
* IntelliJ IDEA is an incredible product
