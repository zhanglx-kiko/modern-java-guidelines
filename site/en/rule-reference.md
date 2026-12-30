# Rule & Gate Reference (All 130 Rules)

Complete English index of all **130 engineering rules** in the **Modern Java Development Manual (Lingxiao Edition v2.4.5)**. Clicking any `[RULE-ID]` opens the corresponding full clause and any associated examples in the Chinese reference manual (`/guide/...`).

- **Constraint Levels**: **Mandatory** (hard requirement; CI or code-review blocker) · **Recommended** (default engineering choice unless justified).
- **Target JDK Sets**: `All` (`[全版本]`) covers `{8, 21, 25}` plus transitional JDK 11 / 17 modules · `JDK 8`, `JDK 21+` (`{21, 25}`), and `JDK 25` apply to their target `--release` bytecode · `Versioned` selects mutually exclusive primitives per target JDK (transitional JDK 11 / 17 projects use `[JDK 8]` as the baseline plus the [JDK 11 / 17 Transitional Whitelist](/en/getting-started#jdk-11-17-transitional-whitelist), including `List/Set/Map.copyOf` on `JDK 11+`).

---

## Chapter 1 · Programming Rules

### 1.1 Naming Style

| Rule | Level | JDK | Requirement Summary | Primary Gate |
| --- | --- | --- | --- | --- |
| [**[NAM-01]**](/guide/ch01-programming#nam-01) | Mandatory | `All` | Use English identifiers. Internationally recognized proper names such as `alipay` and `renminbi` are allowed. Do not mix pinyin and English or name identifiers in Chinese. Never start or end an identifier with `_` or `$` (except standalone unnamed `_` on `JDK 25`). | Review |
| [**[NAM-02]**](/guide/ch01-programming#nam-02) | Mandatory | `All` | Use `UpperCamelCase` for classes with consistent layer suffixes (`DO`, `DTO`, `VO`, `BO`, `PO`, `Cmd`, `Qry`, `Event`, `Assembler`), `lowerCamelCase` for methods/fields/parameters/locals, and `UPPER_SNAKE_CASE` for `static final` constants. | Review |
| [**[NAM-03]**](/guide/ch01-programming#nam-03) | Mandatory | `All` | Never prefix boolean fields, local variables, DTO/DO properties, or `record` components with `is`. Predicate methods may use `isXxx()`, `hasXxx()`, `canXxx()`, or `shouldXxx()`. Preserve published JavaBean getters, serialized fields, and external protocol names, using explicit adapter mappings when needed. | IDEA SSR / Review |
| [**[NAM-04]**](/guide/ch01-programming#nam-04) | Mandatory | `All` | Use lowercase single-word dot-separated package segments and singular domain package names (e.g., `com.lingxiao.order.domain`). | Review |
| [**[NAM-05]**](/guide/ch01-programming#nam-05) | Recommended | `All` | Name collections and maps after domain semantics and key-value relationships (`ordersByNo`), never generic container names (`list`, `map`, `data`, `res`). | Review |

### 1.2 Formatting & Modern Layout

| Rule | Level | JDK | Requirement Summary | Primary Gate |
| --- | --- | --- | --- | --- |
| [**[FMT-01]**](/guide/ch01-programming#fmt-01) | Mandatory | `All` | Lock formatting with `palantir-java-format` (`PALANTIR` style): 4-space indentation, no tabs, and a 120-column line limit. | Spotless / `.editorconfig` |
| [**[FMT-02]**](/guide/ch01-programming#fmt-02) | Mandatory | `All` | Forbid wildcard `import xxx.*;` in production code and `import module` on JDK 25; test static wildcards allow only JUnit Jupiter `Assertions.*`, AssertJ `Assertions.*`, and `Mockito.*`. | Spotless / IDEA |
| [**[FMT-03]**](/guide/ch01-programming#fmt-03) | Recommended | `JDK 21+` | Use multi-line Text Blocks (`"""`) with closing `"""` on its own line for >2-line SQL, JSON, HTML, XML, or regexes instead of `+ "\n" +` concatenation. | Review |
| [**[FMT-04]**](/guide/ch01-programming#fmt-04) | Recommended | `JDK 21+` | Delegate line wrapping of long `record` headers, `Stream` pipelines, and `CompletableFuture` chains (>120 columns) to `palantir-java-format` without manual column alignment. | Spotless |
| [**[FMT-05]**](/guide/ch01-programming#fmt-05) | Recommended | `All` | Group digits with underscores in numeric literals exceeding 5 decimal digits or hex masks (e.g., `1_000_000L`, `0xFF00_FF00`). | Review |

### 1.3 Constants, Numbers & Monetary Precision

| Rule | Level | JDK | Requirement Summary | Primary Gate |
| --- | --- | --- | --- | --- |
| [**[NUM-01]**](/guide/ch01-programming#num-01) | Mandatory | `All` | Forbid magic values in business logic; model status/error/type codes as `enum` types and use uppercase `L` on `long` literals. | IDEA / Review |
| [**[NUM-02]**](/guide/ch01-programming#num-02) | Mandatory | `All` | Never use `float`/`double` or `new BigDecimal(double)` for money/rates; compare `BigDecimal` via `compareTo == 0`, pass explicit scale + `RoundingMode` to `divide`, and serialize with `toPlainString()`. | IDEA SSR / Sonar `S2111` / PMD |
| [**[NUM-03]**](/guide/ch01-programming#num-03) | Mandatory | `All` | Compare wrapper values via `equals` or `Objects.equals(a, b)`, never `==`. Match wrapper types for comparisons and map lookups. An `Integer` lookup for a `Long` key may miss in a `HashMap` or throw `ClassCastException` in a naturally ordered `TreeMap`. Use `Long` for cross-layer IDs. | IDEA / PMD |
| [**[NUM-04]**](/guide/ch01-programming#num-04) | Mandatory | `All` | Guard against auto-unboxing `NullPointerException` when reading nullable DB aggregates, RPC fields, Map entries, or mixed primitive/boxed ternary expressions (`cond ? 0 : nullableBoxed`). | IDEA / NullAway |
| [**[NUM-05]**](/guide/ch01-programming#num-05) | Mandatory | `All` | Prevent signed integer overflow on untrusted pagination offsets, file sizes, inventory deltas, cent conversions, and TTL math using `Math.addExact`, `subtractExact`, `multiplyExact`, and `toIntExact`. | Review / Unit Test |
| [**[NUM-06]**](/guide/ch01-programming#num-06) | Recommended | `JDK 21+` | Bound values to `[min, max]` with `Math.clamp(value, min, max)` rather than nested `Math.max(min, Math.min(max, val))`. | Sonar `S6885`, `S6913` |
| [**[NUM-07]**](/guide/ch01-programming#num-07) | Mandatory | `All` | Prorate monetary discounts/fees across line items via the largest-remainder method so `sum(shares) == total` and `0 <= share <= lineCap` (never dump all remainder onto one item); partial refunds must return persisted forward-allocated line shares rather than recalculating ratios. | Unit Test / Review |

### 1.4 Local Variable Type Inference & Unnamed Variables

| Rule | Level | JDK | Requirement Summary | Primary Gate |
| --- | --- | --- | --- | --- |
| [**[VAR-01]**](/guide/ch01-programming#var-01) | Mandatory | `JDK 21+` | Use `var` only when the local type is obvious from the right-hand side (`new`, explicit static factories, `try-with-resources`); forbid `var` with diamond `<>`, opaque returns with uninformative names, numeric literals, scopes exceeding 20 lines, or repeated assignments across complex branches. | Sonar `S6212` suggestions / Review |
| [**[VAR-02]**](/guide/ch01-programming#var-02) | Recommended | `JDK 25` | Replace unused `catch` parameters, lambda arguments, `for` elements, resource handles, and `record` pattern components with unnamed variables/patterns `_` (JEP 456). | Sonar `S7467` |

### 1.5 OOP, Records, Sealed Types & Pattern Matching

| Rule | Level | JDK | Requirement Summary | Primary Gate |
| --- | --- | --- | --- | --- |
| [**[DOP-01]**](/guide/ch01-programming#dop-01) | Mandatory | `All` | Annotate all overridden/implemented methods with `@Override`; never expose untyped `Map<String, Object>`, `JSONObject`, or raw `Object` payloads in HTTP/RPC/MQ contracts. | javac / IDEA / PMD / Review |
| [**[DOP-02]**](/guide/ch01-programming#dop-02) | Recommended | `JDK 21+` | Default to `record` for new stateless carriers whose contracts you control (`Req`, `Resp`, `Cmd`, `Qry`, `DTO`, `VO`, `DomainEvent`, value objects). Transitional `JDK 17` permits records. Do not add Lombok data, setter or constructor annotations to records. Consider `@Builder` only for more than five components. | Review |
| [**[DOP-03]**](/guide/ch01-programming#dop-03) | Mandatory | `JDK 21+` | Use `List/Set/Map.copyOf` for defensive copies in `record` compact constructors. Forbid raw array components. Fix `BigDecimal` value-object scales with `setScale(scale, RoundingMode.UNNECESSARY)`. This accepts `1.230` at scale 2. Check textual digit limits separately. Never silently round or normalize with `stripTrailingZeros()`. | Review / Unit Test |
| [**[DOP-04]**](/guide/ch01-programming#dop-04) | Recommended | `JDK 21+` | Model closed multi-branch domain outcomes inside a single deployable unit as `sealed interface` + `record` subtypes handled by exhaustive `switch ->` and record pattern deconstruction without a catch-all `default`. | javac / Sonar `S6878` |
| [**[DOP-05]**](/guide/ch01-programming#dop-05) | Mandatory | `JDK 21+` | Refactor `instanceof` checks followed by explicit casts to `instanceof` type pattern matching (`if (obj instanceof Order o)`). | IDEA / Sonar `S6201` |
| [**[DOP-06]**](/guide/ch01-programming#dop-06) | Recommended | `JDK 25` | Validate or normalize constructor arguments directly in flexible constructor prologues before `super(...)` / `this(...)` (JEP 513) instead of static helper workarounds. | Review |
| [**[DOP-07]**](/guide/ch01-programming#dop-07) | Mandatory | `JDK 25` | Forbid compact source files without an enclosing `class` and instance `void main()` methods (JEP 512) in server applications and shared libraries. | Review |
| [**[DOP-08]**](/guide/ch01-programming#dop-08) | Recommended | `All` | Prefer concrete classes for single-implementation application services. Use interfaces for domain ports, ACL gateways, RPC facades, and shared contracts needed by two or more actual strategy implementations. | Review |
| [**[DOP-09]**](/guide/ch01-programming#dop-09) | Mandatory | `All` | Preserve compatibility for published cross-process protocols, persisted formats, and independently released libraries. Internal types compiled and deployed with the same codebase are outside this boundary. For public `record`s, adding an optional component changes the canonical constructor, reflected component and serialized shape, and generated equality, hash, and string behavior. Keeping the old-signature constructor preserves that constructor linkage only. Under `@NullMarked`, mark a nullable default component `@Nullable`. | Contract Test / Review |
| [**[DOP-10]**](/guide/ch01-programming#dop-10) | Mandatory | `All` | Use constructor injection with `private final` fields. Forbid field and setter injection. Never use Lombok `@SneakyThrows`, `@Data`, `@Cleanup`, `val`, or `@Synchronized`. New projects should enforce these bans in the root `lombok.config`. Existing projects must roll out enforcement in batches and avoid a global switch that breaks compilation. | `lombok.config` / ArchUnit / Sonar `S6813` |

### 1.6 Null Safety (JSpecify `@NullMarked` & `@Nullable`)

| Rule | Level | JDK | Requirement Summary | Primary Gate |
| --- | --- | --- | --- | --- |
| [**[NUL-01]**](/guide/ch01-programming#nul-01) | Mandatory | `All` | Never return `null` from methods returning `List`, `Set`, `Map`, or arrays; return `List.of()` / `Collections.emptyList()` or an empty array (`new String[0]`). | Review |
| [**[NUL-02]**](/guide/ch01-programming#nul-02) | Recommended | `JDK 21+` | For new business modules and public internal libraries, establish JSpecify nullness contracts with per-package `@NullMarked` and explicit `@Nullable` only where null is permitted. `@NullMarked` applies only to its package, so each subpackage needs its own `package-info.java`. Validate deserialization, driver, and unchecked third-party boundaries at runtime; do not mix fragmented `@Nullable` annotation families. | Error Prone + NullAway |
| [**[NUL-03]**](/guide/ch01-programming#nul-03) | Recommended | `All` | Return `Optional<T>` for public cross-layer single-entity queries that may be absent; never use `Optional` for fields, `record` components, parameters, or collection elements, never call unguarded `.get()`, and on `JDK 8` use `!isPresent()` / `orElseThrow(Supplier)` (not `11+` `isEmpty()` or `10+` no-arg `orElseThrow()`). | IDEA / Review |
| [**[NUL-04]**](/guide/ch01-programming#nul-04) | Mandatory | `JDK 21+` | Use a single canonical absence contract per scenario (empty immutable collection, `Optional<T>`, package-private `@Nullable T`, caller-error domain exception `Axxxx` per `[ERR-02]`, or `sealed` result ADT); never chain `.orElse(null)` into `if (x == null)`. | NullAway / Review |

### 1.7 Date, Time & Distributed Clocks

| Rule | Level | JDK | Requirement Summary | Primary Gate |
| --- | --- | --- | --- | --- |
| [**[TIM-01]**](/guide/ch01-programming#tim-01) | Mandatory | `All` | Use `java.time` (`Instant`, `LocalDate`, `LocalDateTime`, `ZonedDateTime`, `Duration`) for all new business code; forbid `Date`, `Calendar`, and `SimpleDateFormat`. | IDEA SSR / Review |
| [**[TIM-02]**](/guide/ch01-programming#tim-02) | Mandatory | `All` | Reuse `static final DateTimeFormatter` constants. Use `yyyy` (or `uuuu` in strict mode) for calendar years, never `YYYY`. Use `HH` for a 24-hour clock and specify the protocol locale for date names, e.g. `Locale.ENGLISH` for full English names. | IDEA / Sonar `S3986` |
| [**[TIM-03]**](/guide/ch01-programming#tim-03) | Mandatory | `All` | Transmit physical instants as UTC epoch milliseconds (`Instant.toEpochMilli()`) or ISO-8601 strings with explicit offset (`Z` / `+08:00`), specify explicit business `ZoneId.of(...)` and JDBC timezones, and forbid `ZoneId.systemDefault()`. | IDEA SSR / ArchUnit |
| [**[TIM-04]**](/guide/ch01-programming#tim-04) | Mandatory | `All` | Measure elapsed durations and timeouts with monotonic `System.nanoTime()`, never wall-clock `System.currentTimeMillis()`. | Review |
| [**[TIM-05]**](/guide/ch01-programming#tim-05) | Mandatory | `All` | Compute calendar shifts (next year, end-of-month, leap years) via `LocalDate.plusYears` / `TemporalAdjusters` instead of hardcoded `365`-day or `30 * 86400_000L` arithmetic. | Review / Unit Test |
| [**[TIM-06]**](/guide/ch01-programming#tim-06) | Mandatory | `All` | Inject thread-safe `java.time.Clock` instead of calling no-arg `now()`, and adjudicate concurrent expiration or ordering with authoritative database time / optimistic versions rather than skewed node clocks. | IDEA Scope / ArchUnit |

### 1.8 Collections & Streams

| Rule | Level | JDK | Requirement Summary | Primary Gate |
| --- | --- | --- | --- | --- |
| [**[COL-01]**](/guide/ch01-programming#col-01) | Mandatory | `All` | Override `equals` and `hashCode` together; never mutate fields participating in `equals`/`hashCode` after inserting an object as a `Set` element or `Map` key. | IDEA / PMD |
| [**[COL-02]**](/guide/ch01-programming#col-02) | Mandatory | `All` | Test emptiness with `isEmpty()` instead of `size() == 0`. Use 2-arg `Collectors.toMap(k, v)` when duplicate keys indicate dirty data or pass a deterministic merge function (forbid `(v1, v2) -> v2` on unordered streams); `Collectors.toMap` rejects `null` values (`NullPointerException`), so check `containsKey` before `put` in a sequential loop (or `LinkedHashMap::put` only on ordered last-wins streams) when `null` values are valid. | IDEA / Review |
| [**[COL-03]**](/guide/ch01-programming#col-03) | Mandatory | `All` | Never call `collection.remove`/`add` inside a `foreach` loop; use `removeIf(...)` or explicit `Iterator.remove()`. | Review |
| [**[COL-04]**](/guide/ch01-programming#col-04) | Mandatory | `All` | `Arrays.asList` is a fixed-size view backed by its array. `set` writes through, resizing fails, and removing an absent value may return `false`. Never cast or retain `subList` views across RPC/cache/long-lived references. Use `toArray(T[]::new)` (`JDK 21+`) or `toArray(new T[0])` (`JDK 8`). | Review |
| [**[COL-05]**](/guide/ch01-programming#col-05) | Mandatory | `Versioned` | Pre-size maps/sets with `HashMap.newHashMap(expectedSize)`, `LinkedHashMap.newLinkedHashMap(expectedSize)`, or `HashSet.newHashSet(expectedSize)` on `JDK 21+` (IDEA SSR `Alt+Enter` auto-fixes explicit-type `new HashMap<K, V>((int) (col.size() / 0.75F + 1.0F))` and flags `new HashMap<>(source.size())`); use `(int) (expectedSize / 0.75F + 1.0F)` on `JDK 8`. | IDEA SSR (`Alt+Enter`) |
| [**[COL-06]**](/guide/ch01-programming#col-06) | Mandatory | `JDK 21+` | Respect `null` rejection (including `contains(null)`) on `List.of`/`Set.of`/`Map.of`/`copyOf`; use `stream.toList()` for unmodifiable read-only lists and `toCollection(ArrayList::new)` when mutation/sorting is needed. | IDEA / Sonar `S6204` |
| [**[COL-07]**](/guide/ch01-programming#col-07) | Recommended | `JDK 21+` | Use `SequencedCollection` methods (`getFirst()`, `getLast()`, `reversed()`, JEP 431) instead of `list.get(0)`, `list.get(list.size() - 1)`, or manual index loops. | IDEA / Sonar `S6876` |
| [**[COL-08]**](/guide/ch01-programming#col-08) | Recommended | `JDK 25` | Use `Stream.gather(Gatherers.windowFixed / windowSliding / scan / fold)` (JEP 485) for batching, sliding windows, and stateful intermediate stream folding instead of mutating external lists inside `forEach`. | Sonar `S7481` / Review |
| [**[COL-09]**](/guide/ch01-programming#col-09) | Mandatory | `All` | Forbid `collection.parallelStream()` on online Web/RPC request paths to prevent starving `ForkJoinPool.commonPool()`. | IDEA Scope / ArchUnit |

### 1.9 Concurrency, Virtual Threads & ScopedValue

| Rule | Level | JDK | Requirement Summary | Primary Gate |
| --- | --- | --- | --- | --- |
| [**[CON-01]**](/guide/ch01-programming#con-01) | Mandatory | `Versioned` | Create bounded, named platform thread pools explicitly (forbid `Executors.newFixedThreadPool`/`newCachedThreadPool`); on `JDK 21+`, use `newVirtualThreadPerTaskExecutor()` for blocking I/O without pooling virtual threads, setting daemon/priority, or running long CPU-bound loops, and throttle downstream concurrency via `Semaphore`. | IDEA SSR / Sonar `S6881` |
| [**[CON-02]**](/guide/ch01-programming#con-02) | Mandatory | `Versioned` | Prevent virtual-thread carrier pinning: on `JDK 21`, forbid blocking I/O or `Object.wait()` inside `synchronized` blocks (use `ReentrantLock`); on `JDK 25` (JEP 491), guard against native/FFM upcall and `<clinit>` pinning. | Sonar `S6906` (`JDK 21`) |
| [**[CON-03]**](/guide/ch01-programming#con-03) | Mandatory | `All` | Call `lock.lock()` immediately before `try` (with zero throwing statements in between) and always call `lock.unlock()` in `finally`. | Review / `lxlock` |
| [**[CON-04]**](/guide/ch01-programming#con-04) | Mandatory | `Versioned` | Propagate auth/trace context safely: clean up `private static final ThreadLocal` via `remove()` in `finally` on `JDK 8/21` (never cache heavy objects in `ThreadLocal` on virtual threads); on `JDK 25`, prefer `ScopedValue` (JEP 506) with a `private static final` key and package-private `where(...).run/call` binding method inside the auth package, always chain `.run(...)`/`.call(...)` on `where(...)`, and never call `orElse(null)`. | IDEA SSR / ArchUnit / Sonar `S8432` |
| [**[CON-05]**](/guide/ch01-programming#con-05) | Mandatory | `All` | Pass an explicit `Executor` to every `CompletableFuture.*Async` call. Bound each chain with a timeout (`orTimeout` on `21+` or timed `get`). Forbid bare `get()`/`join()` without an effective timeout. Handle exceptions and unwrap `CompletionException`. Bound underlying I/O separately. | Review |
| [**[CON-06]**](/guide/ch01-programming#con-06) | Recommended | `All` | Prefer `LongAdder` over `AtomicLong` for high-contention approximate metrics/counters, never for exact balance or inventory enforcement. | Review |
| [**[CON-07]**](/guide/ch01-programming#con-07) | Mandatory | `All` | Forbid `--enable-preview`, `jdk.incubator.*` modules, and withdrawn/preview APIs (`STR."..."`, `StructuredTaskScope`, `StableValue`) in production builds, tests, and runtimes. | Build Config / Review |
| [**[CON-08]**](/guide/ch01-programming#con-08) | Mandatory | `All` | For Redis or external leases guarding a transaction, reject an active outer transaction, acquire with a bounded wait before starting and atomically verify ownership on release in `finally` after commit or rollback. For Redis, atomically verify the unique owner/token on renewal and release, handle TTL expiry, and use a fencing token for external effects as needed. For external leases, check the generation or fencing token on renewal, writes, and external effects. The target must reject stale holders. Acquire PostgreSQL xact advisory locks in the same transaction and connection as the write. They release automatically at transaction end. Pair session locks with unlocks on the same physical connection before returning it to the pool. Keep unique constraints and conditional writes. | Integration Test / Review |
| [**[CON-09]**](/guide/ch01-programming#con-09) | Mandatory | `All` | Keep `ConcurrentHashMap.computeIfAbsent`/`compute`/`merge` mapping functions short and non-blocking. They can block other updates. Never perform RPC/DB I/O or modify the same map inside them. | Review |
| [**[CON-10]**](/guide/ch01-programming#con-10) | Mandatory | `All` | Monitor the `ScheduledFuture`. Log and continue only on recoverable failures. Log and rethrow unexpected runtime exceptions and separately caught `Error` unchanged. Exceptional completion suppresses subsequent runs. Never discard `submit()` futures. Restore the previous MDC via `TaskDecorator` in `finally`. | Review |
| [**[CON-11]**](/guide/ch01-programming#con-11) | Mandatory | `All` | Guard durable tasks against stale workers. Atomically issue a fresh generation or equivalent credential on each claim. Keep the business idempotency key stable. In every write transaction verify task, owner, generation, state and applicable lease at the decision point, including renewals, checkpoints, results, failures, compensation, audit and acknowledgement. Reject stale writes. Fence or isolate external effects. When automatic recovery is required, keep it active across restarts and lease expiry. | Integration Test / Review |

### 1.10 Control Flow, Regex & Boundary Validation

| Rule | Level | JDK | Requirement Summary | Primary Gate |
| --- | --- | --- | --- | --- |
| [**[CTL-01]**](/guide/ch01-programming#ctl-01) | Mandatory | `All` | Always use braces `{}` on `if`/`else`/`for`/`while`/`do` statements and keep nesting depth `<= 3` and cognitive complexity `<= 15`. | IDEA / PMD / Sonar `S134`, `S3776` |
| [**[CTL-02]**](/guide/ch01-programming#ctl-02) | Recommended | `JDK 21+` | Prefer arrow `switch ->` expressions/statements with comma-merged case labels over fall-through colon `switch :` or long `if-else` chains. | Sonar `S6208` |
| [**[CTL-03]**](/guide/ch01-programming#ctl-03) | Mandatory | `All` | Precompile hot-path regular expressions into `private static final Pattern` constants, forbid catastrophic backtracking regexes (ReDoS), and reject oversized inputs up front without silent truncation. | Sonar `S5852` / Review |
| [**[CTL-04]**](/guide/ch01-programming#ctl-04) | Mandatory | `All` | Validate untrusted inputs once at the trust boundary (nullability, max size, numeric range, enum validity, batch caps `<= 200` writes / `<= 500` reads) and avoid redundant defensive null checks inside `@NullMarked` domain layers. Request caps do not bound background work. Apply `[TXN-07]` separately. | Bean Validation / Review |

### 1.11 Comments & Documentation

| Rule | Level | JDK | Requirement Summary | Primary Gate |
| --- | --- | --- | --- | --- |
| [**[CMT-01]**](/guide/ch01-programming#cmt-01) | Mandatory | `All` | Write Javadoc (`/** ... */`, or `///` on `JDK 25`) on public classes, domain ports, `record` contracts, core algorithms, SDK APIs, and every `enum` constant (documenting valid state transitions on state-machine enums), never plain `//` comments. | Review |
| [**[CMT-02]**](/guide/ch01-programming#cmt-02) | Recommended | `JDK 25` | Prefer Markdown documentation comments `///` (JEP 467) over HTML-heavy `/** ... */` in pure `JDK 25` modules. | Review |
| [**[CMT-03]**](/guide/ch01-programming#cmt-03) | Mandatory | `All` | Explain **why** (business invariants, non-obvious trade-offs, protocol quirks) rather than restating **what** each line of code literally does. | Review |
| [**[CMT-04]**](/guide/ch01-programming#cmt-04) | Mandatory | `All` | Delete dead code instead of committing commented-out blocks; format short-term action items as `// TODO(owner, yyyy-MM-dd): cleanup condition`. | Sonar `S125` / `lxtodo` |

---

## Chapter 2 · Exceptions, Error Codes, Resources & Logging

### 2.1 Exception Handling

| Rule | Level | JDK | Requirement Summary | Primary Gate |
| --- | --- | --- | --- | --- |
| [**[EXC-01]**](/guide/ch02-exception-logging#exc-01) | Mandatory | `All` | Never catch `Throwable`. Catch `Error` only at the periodic task boundary in `[CON-10]` to log and rethrow it unchanged. Forbid exceptions for ordinary control flow, empty handlers and fabricated fallback data that hide failures. | IDEA / PMD |
| [**[EXC-02]**](/guide/ch02-exception-logging#exc-02) | Mandatory | `All` | Preserve the original `cause` when wrapping/translating exceptions (`new DomainException(code, msg, cause)`) and never instantiate an exception without throwing it. | PMD / Sonar `S3984` |
| [**[EXC-03]**](/guide/ch02-exception-logging#exc-03) | Mandatory | `All` | Forbid `return`, `break`, `continue`, or unguarded `throw` inside `finally` blocks so primary exceptions are never masked. | IDEA / PMD |
| [**[EXC-04]**](/guide/ch02-exception-logging#exc-04) | Mandatory | `All` | Never swallow `InterruptedException`: rethrow it or immediately call `Thread.currentThread().interrupt()` before translating and exiting. | Sonar `S2142` |

### 2.2 Error Codes & External Response Contracts

| Rule | Level | JDK | Requirement Summary | Primary Gate |
| --- | --- | --- | --- | --- |
| [**[ERR-01]**](/guide/ch02-exception-logging#err-01) | Mandatory | `All` | Standardize external responses through a global exception handler (`Result<T>` for RPC/gateway APIs or RFC 9457 `ProblemDetail` for REST APIs). | Review / Contract Test |
| [**[ERR-02]**](/guide/ch02-exception-logging#err-02) | Mandatory | `All` | Define 5-character error codes (`00000` success; `Axxxx` client/caller, `Bxxxx` internal service, `Cxxxx` third-party/downstream) as `enum` constants rather than ad-hoc strings. | Review |
| [**[ERR-03]**](/guide/ch02-exception-logging#err-03) | Mandatory | `All` | Sanitize outward-facing error messages: never leak stack traces, `SQLException` text, table/column names, internal IPs, or filesystem paths to callers (correlate via `traceId`). | Security Review / Test |

### 2.3 Resource Lifecycle, Network Timeouts & Locale Safety

| Rule | Level | JDK | Requirement Summary | Primary Gate |
| --- | --- | --- | --- | --- |
| [**[RES-01]**](/guide/ch02-exception-logging#res-01) | Mandatory | `All` | Close locally owned streams (including `Files.list`/`walk`/`lines`/`find` and `response.body()` `InputStream` handles, since `HttpResponse` itself is not `AutoCloseable`) via `try-with-resources`; never manually `close()` shared container-managed clients or Spring `Connection`s. | IDEA / PMD `CloseResource` / Sonar `S2093`, `S2095` where available |
| [**[RES-02]**](/guide/ch02-exception-logging#res-02) | Mandatory | `All` | Specify `StandardCharsets.UTF_8` explicitly on byte/string conversions, file I/O, stream readers/writers, and `JDK 10+` URL encoding/decoding (`JDK 8` `URLEncoder`/`URLDecoder` passes `"UTF-8"`). | IDEA / Review |
| [**[RES-03]**](/guide/ch02-exception-logging#res-03) | Mandatory | `All` | Configure both connect and read/request timeouts on all outbound HTTP/RPC/storage calls; reuse `java.net.http.HttpClient` as a singleton with an explicit bounded/throttled `.executor(...)` and enforce body-streaming deadlines. A timeout leaves the outcome of a write uncertain. Reconcile under `[TXN-06]`. | Review |
| [**[RES-04]**](/guide/ch02-exception-logging#res-04) | Mandatory | `All` | Specify the protocol locale explicitly. Use `Locale.ROOT` for locale-neutral formatting and case conversions, `Locale.ENGLISH` for English date names. Preserve exact identifiers. Never format protocol numbers with `String.formatted(...)`. Use `toPlainString()` for money. | IDEA Scope / PMD |

### 2.4 Structured Logging

| Rule | Level | JDK | Requirement Summary | Primary Gate |
| --- | --- | --- | --- | --- |
| [**[LOG-01]**](/guide/ch02-exception-logging#log-01) | Mandatory | `All` | Code strictly against the SLF4J facade (`LoggerFactory.getLogger`); forbid `System.out`, `System.err`, `printStackTrace()`, and direct Logback/Log4j2/`java.util.logging` imports. | IDEA SSR / ArchUnit / PMD |
| [**[LOG-02]**](/guide/ch02-exception-logging#log-02) | Mandatory | `All` | Use `{}` parameterized placeholders (never `+` concatenation; pass `Throwable` last without `{}`), and guard expensive `debug`/`trace` arguments with `isDebugEnabled()` or SLF4J 2 `log.atDebug()...addArgument(() -> ...)` (never pass `Supplier` lambdas to `log.debug("{}")`). | Review |
| [**[LOG-03]**](/guide/ch02-exception-logging#log-03) | Mandatory | `All` | Align log levels with alerting: reserve `ERROR` for actionable system faults and `C`-class downstream failures; log expected `A`-class validation/auth/precondition rejections at `WARN`. | Review |
| [**[LOG-04]**](/guide/ch02-exception-logging#log-04) | Mandatory | `All` | Lower layers must propagate failures without logging them twice. Log once at the trust boundary. For periodic tasks the outer handler logs and rethrows as required by `[CON-10]`. | Review |
| [**[LOG-05]**](/guide/ch02-exception-logging#log-05) | Mandatory | `All` | Prevent CRLF log injection (`\r`/`\n` escaping or structured JSON encoders) when logging untrusted inputs, and never dump full unmasked HTTP/RPC payloads or large collections. | Sonar `S5145` / Review |

---

## Chapter 3 · Unit & Contract Testing

### 3.1 Test Design, Frameworks & Compatibility

| Rule | Level | JDK | Requirement Summary | Primary Gate |
| --- | --- | --- | --- | --- |
| [**[TST-01]**](/guide/ch03-testing#tst-01) | Mandatory | `All` | Enforce the AIR principles: **Automatic** assertions (zero manual `System.out` inspection), **Independent** execution (no shared mutable state or ordering assumptions), and **Repeatable** determinism. | Maven / Gradle Test |
| [**[TST-02]**](/guide/ch03-testing#tst-02) | Mandatory | `All` | Cover **BCDE** cases: **Border** (empty, zero, max batch, leap/expiry edges), **Correct** inputs, **Design** invariants, and **Error** paths (invalid inputs, concurrency conflicts, downstream faults). | Review / Coverage |
| [**[TST-03]**](/guide/ch03-testing#tst-03) | Mandatory | `All` | Use JUnit Jupiter, AssertJ and Mockito. Forbid JUnit 4 in new tests and name tests semantically (`shouldBehaviorWhenCondition`). Await explicit signals with timeouts and use Awaitility for polling. Never rely on `Thread.sleep` for synchronization. | Review / `lxtest` |
| [**[TST-04]**](/guide/ch03-testing#tst-04) | Recommended | `JDK 21+` | Keep domain unit tests pure in-memory with zero Spring context startup; verify SQL mappers, rollbacks, unique indexes, and caches via slice tests + Testcontainers. | Test Suite |
| [**[TST-05]**](/guide/ch03-testing#tst-05) | Mandatory | `Versioned` | Use `@MockitoBean` / `@MockitoSpyBean` on Spring Boot `3.4+` and `4.x` (`@MockBean` / `@SpyBean` are removed in Boot 4); keep the Boot 4 BOM's JUnit Jupiter 6 instead of downgrading it, and use JUnit 5 + Mockito 4.x on `JDK 8`. With inline MockMaker on `JDK 21+`, explicitly attach a compatible `-javaagent` in Surefire (`mockito-core` on `5.14.0+`, matching `byte-buddy-agent` earlier). For real commit constraints, `AFTER_COMMIT` hooks, and concurrent updates, enter through the real service proxy without an outer test transaction and clean up test data. | IDEA Scope / Surefire |
| [**[TST-06]**](/guide/ch03-testing#tst-06) | Mandatory | `All` | For changes to published HTTP/MQ/Redis contracts or a Spring Boot 3 (Jackson 2) to Boot 4 (Jackson 3) upgrade, verify deserialization against historical sanitized payloads. Cover amount and date/time formats, unknown enum values, missing fields, and explicit `null`; do not rely only on same-version mapper round trips. | Contract Test |
| [**[TST-07]**](/guide/ch03-testing#tst-07) | Mandatory | `All` | Prove the intended concurrency, ordering, failure, recovery or migration occurred. Assert bounded waits, injected faults, intermediate events and worker outcomes. Check committed relationships, external effects and unaffected data against independent expectations. Replay original requests against stored receipts. Keep regression tests that fail before the fix and pass after it. | Integration Test / Review |

---

## Chapter 4 · Architecture & Multi-Version Build Governance

### 4.1 Layered Architecture & Dual-Track Models

| Rule | Level | JDK | Requirement Summary | Primary Gate |
| --- | --- | --- | --- | --- |
| [**[ARC-01]**](/guide/ch04-architecture-build#arc-01) | Recommended | `All` | Enforce unidirectional 4-layer dependencies (`adapter -> application -> domain <- infrastructure`) with ArchUnit; keep `domain` free of framework/ORM/outer-layer imports. Assess domain, build, deployment and transaction boundaries separately. Consider local transactions for joint rollback, as with avatar approval and file references. Weigh independent scaling, releases and isolation against migration, retries, compensation and reconciliation. Revisit boundaries when routine changes require repeated cross-service repairs. | ArchUnit / Review |
| [**[ARC-02]**](/guide/ch04-architecture-build#arc-02) | Mandatory | `JDK 21+` | For new, internally controlled models, separate mutable persistence/aggregate classes (`DO`/`PO`/JPA `@Entity`) from immutable `record` contracts (`Req`, `Resp`, `Cmd`, `Qry`, `DTO`, `VO`, `DomainEvent`). Preserve compatibility for published contracts or external callers under `[DOP-09]`. Never leak `DO`/`PO` entities across APIs, and forbid `BeanUtils.copyProperties` in core business flows (use explicit `Assembler` or MapStruct). | IDEA SSR / Review |

### 4.2 Build Toolchains & JVM Baselines

| Rule | Level | JDK | Requirement Summary | Primary Gate |
| --- | --- | --- | --- | --- |
| [**[BLD-01]**](/guide/ch04-architecture-build#bld-01) | Mandatory | `All` | Lock all 5 build dimensions (Maven/Gradle wrapper, `JDK 21/25` daemon host `JAVA_HOME`, compiler JDK, `--release` bytecode target, and test runtime JDK). | CI Build |
| [**[BLD-02]**](/guide/ch04-architecture-build#bld-02) | Mandatory | `All` | Use `maven-toolchains-plugin` + `<release>` in Maven, declare explicit `<annotationProcessorPaths>` on `JDK 23+` / `JDK 25` (where implicit processor discovery is disabled), and align processor versions (e.g., Lombok `1.18.42+` on `JDK 25`) with the compiler `javac` JDK. | `pom.xml` / CI |
| [**[BLD-03]**](/guide/ch04-architecture-build#bld-03) | Mandatory | `All` | Declare explicit `java.toolchain.languageVersion` and `annotationProcessor` configurations in `build.gradle.kts`, lock `wrapper` versions in VCS, and use **Gradle `9.1.0+`** when running on or targeting `JDK 25`. | Gradle Check |
| [**[JVM-01]**](/guide/ch04-architecture-build#jvm-01) | Mandatory | `All` | Match framework generations and container flags to the target JDK. For container memory support, JDK 8 `8u372+` covers cgroup v1/v2; `8u191`–`8u362` covers cgroup v1. Use G1 on JDK 8, both `-XX:+UseZGC -XX:+ZGenerational` on JDK 21, and `-XX:+UseZGC` for generational ZGC on JDK 25. JDK 25 may use generational Shenandoah when supported by the build. Never copy startup scripts across generations blindly. | Deployment Check |
| [**[JVM-02]**](/guide/ch04-architecture-build#jvm-02) | Mandatory | `All` | On production container JVMs (JDK 8 requires `8u92+`), configure `-XX:+ExitOnOutOfMemoryError`, `-XX:+HeapDumpOnOutOfMemoryError`, and `-XX:HeapDumpPath=...`; mount persistent dump storage and restrict access to sensitive memory data. | Deployment Check |
| [**[SDK-01]**](/guide/ch04-architecture-build#sdk-01) | Mandatory | `All` | Compile `xxx-common-core` with a `JDK 8` toolchain. Exclude the Servlet API, transitive runtime Lombok dependencies and version-specific Spring dependencies. Maintain separate `JDK 21+` Boot 3 and Boot 4 starter modules or release lines. Use Multi-Release JARs for optional `21/25` optimizations. | Build / Packaging |
| [**[SDK-02]**](/guide/ch04-architecture-build#sdk-02) | Mandatory | `All` | Keep the shared core framework-neutral. Isolate Boot 3/Jackson 2 and Boot 4/Jackson 3 adapters and test each under its BOM. During temporary coexistence, bind each channel explicitly to one mapper and document exit criteria. Test migration with historical payloads. Fail startup or builds on missing dependencies, ambiguous bindings, or incompatible payloads. | Startup / Integration / Review |

---

## Chapter 5 · MySQL, Transactions & Caching

### 5.1 Schema, Indexing & Dynamic SQL Safety

| Rule | Level | JDK | Requirement Summary | Primary Gate |
| --- | --- | --- | --- | --- |
| [**[SQL-01]**](/guide/ch05-mysql-transaction#sql-01) | Mandatory | `All` | Use `utf8mb4` and lowercase `snake_case`. Match identifier equality across Java, SQL and unique indexes. Map `is_xxx` flags explicitly to `Boolean` without `is`. Use `decimal` or signed `bigint` minor units for money. Require `id` (signed `bigint` recommended), `gmt_create`, `gmt_modified` and table/column comments. | Schema Review |
| [**[SQL-02]**](/guide/ch05-mysql-transaction#sql-02) | Mandatory | `All` | Enforce business uniqueness (order numbers, idempotency keys, tenant-scoped codes) with database `UNIQUE` indexes (`uk_*`) over `NOT NULL` columns, using `delete_token` (`0` vs row `id`) rather than `is_deleted` on soft-deleted unique tables. | DDL / Integration Test |
| [**[SQL-03]**](/guide/ch05-mysql-transaction#sql-03) | Mandatory | `All` | Forbid `SELECT *`, joins across `> 3` tables, mismatched join column types/collations, `IN (...)` lists exceeding `500` items, functions/arithmetic/leading wildcards (`LIKE '%x'`)/implicit type conversions on indexed columns, and raw deep `LIMIT offset, size` pagination (use seek pagination or covering-index deferred joins). Also budget all bind parameters per statement under `[TXN-07]`. | SQL Review |
| [**[SQL-04]**](/guide/ch05-mysql-transaction#sql-04) | Recommended | `JDK 21+` | Project read-only pagination and reporting queries directly into immutable `record` DTOs in MyBatis 3.5+ or Spring Data JPA 3/4. | Review |
| [**[SQL-05]**](/guide/ch05-mysql-transaction#sql-05) | Mandatory | `All` | Never wrap core `UPDATE`/`DELETE` `WHERE` predicates (`id`, order key, `tenant_id`) inside dynamic `<if>` tags, validate non-empty lists before `IN <foreach>`, and register `BlockAttackInnerInterceptor` in MyBatis-Plus. | Interceptor / Mapper Test |
| [**[SQL-06]**](/guide/ch05-mysql-transaction#sql-06) | Mandatory | `All` | Preserve invariants across dialects. For a single database, document the engine, version, encoding, collation and capabilities. No extra abstraction is required. Multiple engines require a Dialect/Repository boundary, capability matrix and versioned migrations per engine. Test new or changed dialects on real target databases, including conflicts, locking, migrations and persisted results. H2 alone is insufficient. | Integration / Review |

### 5.2 Transactions, Caching, Atomic Updates & Outbox

| Rule | Level | JDK | Requirement Summary | Primary Gate |
| --- | --- | --- | --- | --- |
| [**[TXN-01]**](/guide/ch05-mysql-transaction#txn-01) | Mandatory | `All` | Enforce the 4 transaction laws: declare `@Transactional(rollbackFor = Exception.class)`, invoke through the Spring proxy (no `this.` self-invocation), perform **zero remote HTTP/RPC/MQ I/O inside active transactions**, and eliminate avoidable N+1 calls. Check locks and connections retained by a suspended transaction. `REQUIRES_NEW` must never wait for resources only its caller can release. | Sonar `S2229` / Review |
| [**[TXN-02]**](/guide/ch05-mysql-transaction#txn-02) | Mandatory | `JDK 21+` | Keep HikariCP `maximum-pool-size` sized to downstream DB capacity (`10` to `50`) with tight `connection-timeout` when enabling virtual threads; never scale DB pool size with virtual-thread concurrency. | Config Review |
| [**[TXN-03]**](/guide/ch05-mysql-transaction#txn-03) | Recommended | `All` | Prefix Redis keys with tenant/domain + schema version (`trade:order:v2:{tenantId}:{orderId}`), add TTL jitter against cache avalanches, and follow Cache-Aside write ordering: **update the database first and delete cache after transaction commit** (with retry or bounded staleness if deletion fails). | Review |
| [**[TXN-04]**](/guide/ch05-mysql-transaction#txn-04) | Mandatory | `All` | Mutate balances, inventory, coupons, and state machines via atomic conditional SQL `UPDATE ... WHERE` predicates and verify affected rows. For an expected single-row update, `rows == 0` may persist a rejection receipt only when no business table has already been changed; after prior table changes, it must roll back. `rows > 1` or any other unexpected count must roll back. | Concurrency Test / Review |
| [**[TXN-05]**](/guide/ch05-mysql-transaction#txn-05) | Mandatory | `All` | Make retryable writes, payment/refund callbacks, and message consumers idempotent with a DB unique key exactly on `tenant_id + verified_actor + biz_op + request_key`; compare business parameters separately and never append request data or its digest to that key. Replay the first persisted result including business rejections, and reject mismatches. After MySQL deadlock `1213` or lock-wait timeout `1205`, roll back the entire transaction before retrying through the entry point with the original key, and bound retry counts. Persist critical events in the same transaction's **Transactional Outbox**, then deduplicate by event ID in the consumer transaction; `afterCommit` may wake the Outbox dispatcher but must not publish critical events directly. | Integration Test / Review |
| [**[TXN-06]**](/guide/ch05-mysql-transaction#txn-06) | Mandatory | `All` | For durable external writes, define stable identity, success evidence and recovery ownership. Persist intent or guarantee discoverability before critical writes. Reconcile unknown outcomes by original identity before retry or cleanup. In-memory callbacks alone cannot guarantee recovery. Guard compensation against changes to ownership, version and references. | Integration Test / Review |
| [**[TXN-07]**](/guide/ch05-mysql-transaction#txn-07) | Mandatory | `All` | Eliminate avoidable per-item SQL, Redis and RPC calls. Batch reusable reads. Allow necessary per-item writes only for independent transactions, failure isolation, ownership or idempotency checks, or single-item APIs. Bound source reads, candidates, bind parameters, memory, concurrency, timeouts, retries, results and error storage. Never slice an unbounded in-memory result. Advance a stable cursor only across a contiguous prefix of completed or durably handed-off work. Handoff requires a persistent, replayable work item and an independent recovery path. Commit progress atomically with the result or handoff, or guarantee safe replay. Count only completed items as done. | Integration Test / Review |

---

## Chapter 6 · Secure Coding

### 6.1 Injection, Files, Cryptography, Secrets & Access Control

| Rule | Level | JDK | Requirement Summary | Primary Gate |
| --- | --- | --- | --- | --- |
| [**[SEC-01]**](/guide/ch06-security#sec-01) | Mandatory | `All` | Prevent SQL injection: always bind parameters (`#{}` in MyBatis, `PreparedStatement` `?`), and validate any dynamic table/sort identifiers (`${}`) against a hardcoded enum whitelist. | Sonar `S2077` |
| [**[SEC-02]**](/guide/ch06-security#sec-02) | Mandatory | `All` | Forbid untrusted deserialization (`ObjectInputStream`, `XMLDecoder`, Fastjson `AutoType`, and global Jackson `activateDefaultTyping`); disable DTDs and external entities (XXE) explicitly per XML parser type. | Security Review / Test |
| [**[SEC-03]**](/guide/ch06-security#sec-03) | Mandatory | `All` | Prevent path traversal, symlink escape, and Zip Bombs on server-controlled upload/archive paths: write server-generated names (`CREATE_NEW`) under a private root, normalize `target = realRoot.resolve(input).normalize()` verifying `target.startsWith(realRoot) && !target.equals(realRoot)`, reject `Files.isSymbolicLink` segments, verify `toRealPath().startsWith(realRoot)` on the nearest existing ancestor, reject archive symlinks/hardlinks, and enforce streamed max-entries, per-entry, and total-byte caps. | Sonar `S2083` / Test |
| [**[SEC-04]**](/guide/ch06-security#sec-04) | Mandatory | `All` | Use `SecureRandom` for tokens/salts/IVs, forbid MD5/SHA-1/DES/3DES/RC4/ECB, use `SHA-256`+, encrypt symmetrically with `AES/GCM/NoPadding` (fresh 12-byte IV per call), hash passwords with Argon2id/BCrypt, and prefer `javax.crypto.KDF` (`HKDF-SHA256`, JEP 510) for high-entropy key derivation on `JDK 25`. | IDEA Scope / Sonar `S2245`, `S5542` |
| [**[SEC-05]**](/guide/ch06-security#sec-05) | Mandatory | `All` | Maintain zero hardcoded credentials/keys/tokens in code, configs, or tests (inject via KMS/env), and override `toString()` on credential/PII carriers to mask sensitive fields. | Sonar `S2068`, `S6418` |
| [**[SEC-06]**](/guide/ch06-security#sec-06) | Mandatory | `All` | Prevent IDOR by reading actor/tenant identity solely from the verified security context (never client `userId`/`buyerId`/`tenantId`), and block SSRF + DNS rebinding on outbound URLs: enforce `https` + port whitelist, disable HTTP redirects, validate **all** resolved A/AAAA records to reject loopback, RFC1918, `169.254.0.0/16`, `100.64.0.0/10`, `0.0.0.0/8`, `198.18.0.0/15`, multicast, IPv6 loopback/link-local/ULA/mapped, and 6to4/Teredo/NAT64 ranges, and pin the validated IP. | Security Test / Review |

---

## Chapter 7 · AI Coding Agent Rules

### 7.1 Anti-Hallucination & Clean Diff Discipline

| Rule | Level | JDK | Requirement Summary | Primary Gate |
| --- | --- | --- | --- | --- |
| [**[AGT-01]**](/guide/ch07-ai-coding#agt-01) | Mandatory | `All` | Enforce zero API hallucinations (forbid `STR."..."`, `StructuredTaskScope`, `StableValue`, `ScopedValue.orElse(null)`), exact `jakarta.*` vs Java SE `javax.sql.*`/`javax.crypto.*` namespaces, Spring Boot 4 Jackson 3 (`tools.jackson.*`) awareness, and zero unapproved dependencies. | javac / Step-0 Probe |
| [**[AGT-02]**](/guide/ch07-ai-coding#agt-02) | Mandatory | `All` | Use guard clauses and clear loops instead of deeply nested Streams. Omit redundant step comments. Never build speculative `Strategy`/`Factory`/`Abstract` layers. The Rule of Three is a heuristic. Two existing implementations may share an interface. Never split code into numbered files, empty layers, pointless interfaces or meaningless helpers to meet size, method count or score targets. | Review |
| [**[AGT-03]**](/guide/ch07-ai-coding#agt-03) | Mandatory | `All` | Keep diffs focused and preserve published contracts. Confirm unresolved monetary rounding, discount stacking, concurrency conflict policies and idempotency scope before coding. Address oversized legacy code within scope. Agents cannot approve, extend or reuse expired exceptions. Only if the user confirms the project is not in service, old data is disposable and no earlier release needs support, update all controlled callers and remove legacy paths and cross-version upgrade tooling together. Breaking changes are permitted within that scope. Preserve current safeguards and recovery. Data destruction requires separate authority. | Diff Review |

### 7.2 Cross-Generation Matrices & Delivery Verification

| Rule | Level | JDK | Requirement Summary | Primary Gate |
| --- | --- | --- | --- | --- |
| [**[AGT-04]**](/guide/ch07-ai-coding#agt-04) | Mandatory | `Versioned` | Lock code generation to the target column (`[JDK 8]`, `[JDK 21]`, or `[JDK 25]`) across Streams, `HashMap` sizing, `SequencedCollection`, `Gatherers`, `Optional` (`JDK 8` `isPresent()`/`orElseThrow(Supplier)` vs `21+` `isEmpty()`/no-arg `orElseThrow()`), `switch`, unnamed `_`, concurrency, `ScopedValue`, explicit protocol locales, constructor prologues, and SLF4J `atDebug()`. | Step-0 / javac |
| [**[AGT-05]**](/guide/ch07-ai-coding#agt-05) | Mandatory | `JDK 21+` | Select the right Java construct per model role: `record` for new DTO/Cmd/Qry/VO/ValueObject/Event contracts, `sealed interface` + `record` for intra-service ADTs, and `class` for ORM entities and stateful Aggregate Roots. | Review |
| [**[AGT-06]**](/guide/ch07-ai-coding#agt-06) | Mandatory | `All` | Treat the 8 items as impact-selected check categories. Mark unaffected categories not applicable and environment- or permission-blocked checks unverified. Run the configured `./mvnw verify` or `./gradlew check`; for a legacy module without the full plugin setup, use `./mvnw test`. Check `[CON-11]`, `[TXN-06]`, `[TXN-07]` and any approved line exceptions. Report ordering or fault evidence, independent expectations, actual outcomes and unverified cases under `[TST-07]`. | CI / Agent DoD |
| [**[AGT-07]**](/guide/ch07-ai-coding#agt-07) | Recommended | `All` | Commit a concise repository-level `AGENTS.md` / `CLAUDE.md` guardrail file ([`ai/AGENTS.en.md`](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/ai/AGENTS.en.md) for English repos, [`ai/AGENTS.md`](https://github.com/zhanglx-kiko/modern-java-guidelines/blob/main/ai/AGENTS.md) for Chinese repos). | Repo Setup |

### 7.3 AI Anti-Patterns, Complexity Thresholds & Architecture Duties

| Rule | Level | JDK | Requirement Summary | Primary Gate |
| --- | --- | --- | --- | --- |
| [**[AGT-08]**](/guide/ch07-ai-coding#agt-08) | Mandatory | `All` | Reject all **23 high-frequency AI anti-patterns** (redundant `@NullMarked` null checks, `Optional.ofNullable` abuse, log-and-rethrow, raw `RuntimeException`, swallowed interrupts, `new BigDecimal(double)`, no-arg `now()`, remote I/O inside `@Transactional`, inner distributed locks, read-modify-write balance updates, trusting a client-supplied `buyerId`, etc.). | IDEA Scope / Review |
| [**[AGT-09]**](/guide/ch07-ai-coding#agt-09) | Mandatory | `All` | Enforce quantitative complexity caps: method length `<= 80` LOC (aim `<= 40`), file length `<= 500` LOC, `<= 5` parameters on business methods and ordinary class constructors (Spring DI constructors exempt; `> 5`-component `record`s use compact constructors `public R { ... }`, with optional `@Builder` per `[DOP-02]`), `<= 3` nesting levels, `<= 15` cognitive complexity, lambda length `<= 5` LOC, zero nested ternaries, and no public boolean flag parameters. Exclude blank and comment-only lines. Review cohesion, independent reasons to change, transactions, state, dependencies and testability. Separate distinct responsibilities. Only method or file LOC may exceed the cap with item-specific approval for regular, single-purpose code that would cost more to maintain if split. Record scope, measured LOC, rationale, evidence, approver and review triggers. All other limits still apply. | PMD / Sonar `S138`, `S104`, `S107`, `S3776` / Review |
| [**[AGT-10]**](/guide/ch07-ai-coding#agt-10) | Mandatory | `All` | Express each invariant in exactly one architectural layer (`adapter` `@Valid` wire format -> `domain` constructor/aggregate self-consistency -> `application` short-transaction state/balance checks) and apply `[TXN-07]` to batch reads, necessary per-item writes and recovery cursors. | Review |
| [**[AGT-11]**](/guide/ch07-ai-coding#agt-11) | Recommended | `All` | Include a structured delivery summary (target JDK/Boot baseline, transaction/lock/idempotency boundaries, compatibility impact, and executed verification commands) on complex multi-module, financial, or security-sensitive changes. | PR / Agent Handoff |

---

## Appendix · CI Gate Execution Standard

| Rule | Level | JDK | Requirement Summary | Primary Gate |
| --- | --- | --- | --- | --- |
| [**[GATE-01]**](/guide/appendix-gates#gate-01) | Mandatory | `All` | Set the source version per module, bind one Java profile per SonarQube project, verify imported rules and thresholds, and cover missing rules with additional checks. Run full Spotless, PMD, NullAway, ArchUnit, and tests in `./mvnw verify` / `./gradlew check` by default. A PR-specific incremental Spotless task may use `ratchetFrom("origin/main")`; main-branch pushes and scheduled main-branch checks must also run the full check. Block merges on New Code Blocker/Critical (MQR High) or confirmed Mandatory rule violations. Keep `S138` and `S104` thresholds and findings. Resolve only individually approved LOC exceptions and rerun the gates. | CI Pipeline |
