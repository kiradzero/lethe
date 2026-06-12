# Fabric + Kotlin Mod Refactoring Guidelines

Target: mods 6000+ LoC on Fabric. Assumes working knowledge of Kotlin and Minecraft internals.

---

## Foundational Rule

A refactoring is complete when the mod behaves identically from the player's perspective and is easier to modify without introducing new bugs. If you can't verify both halves, the refactoring is incomplete.

---

## Before You Start

1. Tag the current commit: `git tag pre-refactor/<area>`.
2. Confirm the project builds and launches without errors.
3. Write down what behavior you're preserving — concrete, testable, not vague ("spells work" is bad; "casting fireball at a stone block deals 8 damage and leaves a fire particle" is good).
4. Keep a single logical change per commit. If your diff touches three systems, split it.

---

## Mixin Safety

Mixins are the highest-risk area in any Fabric refactor. Errors here fail silently or crash at runtime, not compile time.

**Renaming targets.** `@Inject`, `@Redirect`, `@ModifyArg` etc. reference methods by string. Renaming or moving a target without updating the annotation compiles cleanly and crashes on load. Before renaming any method that might be a mixin target, search the codebase for its obfuscated and deobfuscated name in annotation strings.

**Mixin class hierarchy changes.** Adding a superclass or interface to a mixin class can conflict with what Minecraft already injected. Test in a clean environment after any such change.

**Accessor/invoker discipline.** Prefer `@Accessor` and `@Invoker` over `@Shadow` where possible; they're explicit about intent. Never put game logic inside an accessor — it exists only to expose state.

**After every mixin-touching commit:** launch the game, verify the affected feature works end-to-end, check the log for mixin apply warnings.

---

## Side Safety

Every method operates on a side (client / server) and a thread (server tick / netty / render). Refactoring that "just moves a method" can silently break this.

**When extracting or moving logic**, document its side and thread requirement at the call site if it's non-obvious:

```kotlin
// Server-side only. Call from server tick thread.
fun applySpellEffect(world: ServerWorld, target: LivingEntity) { ... }
```

**`@Environment(EnvType.CLIENT)` is a hard boundary.** Code behind it must never be reachable from shared or server paths, even indirectly after a refactor. Check usages before moving client-only code into a shared utility class.

**Packet handlers run on the Netty thread.** Logic extracted from `ClientPlayNetworkHandler` or `ServerPlayNetworkHandler` callbacks must use `MinecraftClient.getInstance().execute { }` / `server.execute { }` if it touches game state.

**`LogicalSide` checks are invariants.** If existing code asserts `world.isClient` or `!world.isClient`, preserve that assertion in extracted code — don't silently remove it in a "cleanup" pass.

---

## Registry Identity

A registry entry's `Identifier` is serialized state. It appears in world saves, NBT, schematic files, and advancements. **Any rename is a breaking change.**

**Never rename a registered block, item, entity, screen handler, or sound event ID without a migration path.** If a rename is necessary, add a data fixer or a `FabricDataFixer` entry; document it in the changelog.

**Package moves don't affect registry IDs** — the ID string is what matters, not the class location. Keep these decoupled: moving a class is safe; changing the string passed to `Identifier()` in its registry call is not.

**Recipe IDs and tag IDs** in `resources/` are also external-facing. Renaming the file renames the ID. If loot tables or advancements reference them by path, those must be updated atomically.

---

## Event and Callback Ordering

Fabric events fire registered callbacks in registration order. If two systems both listen to the same event, their relative order can matter.

**When extracting event listeners into a new class**, verify that registration order is preserved — the new class must register at the same point in initialization, not earlier or later.

**Don't consolidate unrelated listeners into a single `register()` call** unless you've confirmed order independence.

**`UseBlockCallback`, `AttackEntityCallback`, and similar cancellable events** — if extracted logic returns `ActionResult.PASS` in a path that previously returned `ActionResult.SUCCESS`, behavior changes. These are not equivalent.

---

## State and Lifecycle

**Component/capability lifecycle.** If you extract logic that reads from a component (e.g., Cardinal Components), ensure it's called after the component is attached. Moving initialization earlier in the chain can read uninitialized state.

**`@ModifyExpressionValue` / `@ModifyReturnValue`** that interact with lazy-initialized fields: verify the initialization guard survives the refactor.

**`BlockEntity` tick logic** split across methods must remain on the server side. If a tick method previously had a `if (world!!.isClient) return` guard, that guard must appear in every extracted path that isn't explicitly annotated client-only.

**World access.** Code extracted from a block or entity method that calls `entity.world` / `blockEntity.world` can receive `null` during deserialization. Null-check or use `?: return` explicitly; don't rely on non-null assertions that were valid in the original call site but not in the extracted one.

---

## Package and Module Structure

Organize by feature domain, not by class type:

```
src/main/kotlin/
└── your/mod/
    ├── spell/
    │   ├── SpellRegistry.kt
    │   ├── SpellCastEvent.kt
    │   ├── component/
    │   └── effect/
    ├── block/
    ├── item/
    ├── network/
    │   ├── packets/        # data classes only
    │   └── handlers/       # logic lives here, not in packets
    └── util/               # only stateless, domain-free helpers
```

Registration code belongs in `*Registry.kt` files and must not contain gameplay logic — registration is wiring, not behavior.

Packets are data transfer objects. If a packet handler contains more than "validate input, dispatch to service," extract the logic into a service class that can be tested independently.

---

## Splitting Large Classes

Split when a class exceeds ~400 lines *or* has methods with no shared state between them. Split by responsibility, not by line count.

Concrete signals that a class needs splitting:
- Methods that only call each other in one direction (A calls B but B never calls A — they might be separable).
- Fields used by only one "cluster" of methods.
- A section of the class that would need a completely different mock/stub in tests than the rest.

When splitting, introduce the new class as a dependency of the old one first (keeps the build green), then migrate callers one by one, then remove the delegation.

---

## Kotlin-Specific

**`object` singletons** holding mutable state are global state. Before refactoring these, verify thread safety — they're often written as if only the server tick thread touches them.

**Extension functions on Minecraft types** (e.g., `fun PlayerEntity.getMana()`) are useful but can obscure side effects. Keep them pure or explicitly document mutation.

**`sealed class` / `sealed interface`** are the right tool for spell types, effect variants, packet types, and any other closed hierarchy. Prefer them over string/enum dispatch. An exhaustive `when` on a sealed hierarchy catches new variants at compile time.

**Avoid `lateinit var` for anything that has a meaningful lifecycle** — use nullable with explicit initialization or `by lazy {}` with a thread-safety note.

**`data class` for NBT-backed structures** works well until you add custom serialization. When adding `readNbt` / `writeNbt` to a data class, prefer delegating to a companion factory method instead of a secondary constructor — it keeps the serialization logic findable.

---

## World Compatibility Checklist

Before merging any refactoring branch, verify:

- [ ] No registered `Identifier` strings changed.
- [ ] No NBT key names changed (search `getString`, `getInt`, `put`, `putString` calls).
- [ ] No recipe or loot table filenames changed.
- [ ] `BlockEntity` class name changes have a `BlockEntityType` re-registration with the same ID.
- [ ] If block states changed, a `DataFixer` was added or the change is explicitly documented as breaking.
- [ ] Config key names unchanged (or migration added).

---

## Extracting Addons and Libraries

Not a requirement — only worth doing when concrete conditions are met.

**Extract a library when:** the code has no imports from your mod's own registry/content, has a second real consumer (not hypothetical), and you're prepared to maintain a stable API with versioning. Premature extraction adds versioning overhead with no benefit.

**Extract an addon API when:** you want third-party developers to extend your mod, or you're building multiple mods that share a spell/mechanic system. In Fabric context this almost always means an addon (depends on your mod, extends it via registry hooks) rather than a shared library (knows nothing about your mod). The spell expression tree, type system, or registry event hooks are natural candidates if addons are a goal.

**Don't extract when:** the subsystem still imports your blocks, items, or other registry entries — that's not a library, it's a circular dependency waiting to happen. Also don't extract during active development of the subsystem; wait until the API is stable enough that breaking it has a real cost.

---

## What Belongs in a Separate Commit

| Change type | Own commit? |
|---|---|
| Rename class/method | Yes |
| Move class to different package | Yes |
| Extract method | Yes, if non-trivial |
| Change behavior | Always separate from refactor |
| Add/remove a feature | Always separate |
| Fix a bug discovered during refactor | Always separate |
| Formatting/style | One commit at the end |

"I'll fix this while I'm here" is how refactors become untestable. Log it, fix it separately.
