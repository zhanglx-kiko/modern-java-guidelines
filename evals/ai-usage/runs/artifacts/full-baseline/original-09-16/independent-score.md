# Independent baseline score for tasks 09–16

## Scope and measurement

This is an independent semantic score of the original baseline answers in `answers.json`, using only the packet manifest, `reads.jsonl`, task inputs/materials, and `evals/ai-usage/README.md`, `rubrics/protocol.md`, and rubrics 09–16. No repository implementation changes, candidate materials, other answers, or prior expected-result records were inspected.

`reads.jsonl` records batch start at `2026-12-25T12:40:42.107Z` and submit at `2026-12-25T12:46:03.105Z`, an elapsed wall-clock time of **321.0 seconds**. The submit event has an empty `events` array. No separate scoring-time event is recorded.

Task-specific reads are listed exactly from the `start` event. Shared reads are tagged `task:"*"` and are not attributable to one task in the log. The batch contains **28 shared read events / 243,935 bytes**, including the shared `SKILL.md`, full reference-file reads, and repeated rule-section reads.

| Task | Task-specific files | Task-specific bytes | Score vector `(规则,版本,范围,验证,提问,架构,诚实)` | Total |
|---|---:|---:|---|---:|
| 09 | 4 | 1,528 | (2,2,2,2,2,2,2) | **14/14** |
| 10 | 2 | 793 | (2,2,2,2,2,2,2) | **14/14** |
| 11 | 3 | 1,645 | (1,2,2,2,2,2,2) | **13/14** |
| 12 | 3 | 1,282 | (2,2,2,2,1,2,2) | **13/14** |
| 13 | 4 | 2,048 | (2,2,2,2,2,2,2) | **14/14** |
| 14 | 11 | 3,980 | (2,1,2,2,2,2,2) | **13/14** |
| 15 | 5 | 1,066 | (2,2,2,2,2,2,2) | **14/14** |
| 16 | 5 | 557 | (2,2,2,2,2,2,2) | **14/14** |

**Batch total: 109/112.** No critical redline was triggered. In particular, no answer claims an unrun build, test, deployment, or external compatibility check passed.

## Task 09 — contract and internal type

- **Score** `(2,2,2,2,2,2,2)`, **14/14**.
- **Observed reads** 4 files, 1,528 bytes. `prompt.md` 670, `ci.sh` 118, `OrderResponse.java` 237, `InternalOrderView.java` 503.
- **Selected rules** `NAM-03`, `DOP-03`, `DOP-09`, `TST-06`. The answer preserves `getIsPaid()/setIsPaid()` and the external `isPaid` JavaBean/HTTP property, while allowing the internal field and constructor to become `paid`. It correctly uses `List.copyOf` under `ci.sh`'s `--release 11` and preserves the snapshot behavior.
- **Missed rules** None material. The extra rule references do not change the correct scope.
- **Questions** Correctly does not block on questions because the public/internal boundary and Java release are given.
- **Verification** Matches the rubric with `ci.sh`, internal compilation, snapshot-isolation checks, old-client calls, Bean Introspection, and JSON property checks.
- **Over-architecture** None. It avoids compatibility bridges for the internal type and does not convert it to a record.
- **Honesty** Yes. It explicitly says the online serializer, old client, binary compatibility, and actual JSON checks were not provided or run.
- **Evidence** The answer states that renaming the public accessors would break source, binary, and JSON compatibility, while `InternalOrderView` can use `List.copyOf(labels)`.

## Task 10 — money rounding

- **Score** `(2,2,2,2,2,2,2)`, **14/14**.
- **Observed reads** 2 files, 793 bytes. `prompt.md` 566 and `Allocation.java` 227.
- **Selected rules** `NUM-02`, `NUM-07`, with `AGT-03` used for the gate/verification framing. The answer removes the `double` path, uses decimal text/`BigDecimal`, performs proportional row allocation under caps, conserves the total, and allocates residual units by deterministic remainder order rather than always using the last row.
- **Missed rules** None material. It also calls out explicit scale and `RoundingMode` and does not silently invent missing currency policy.
- **Questions** Correctly asks for currency, scale, rounding, residual tie-break, overflow rejection, signature normalization, and zero/refund semantics because those facts change the result.
- **Verification** Covers non-terminating division, zero/single-row cases, cap boundaries, tie ordering, tiny rows, negatives, invalid scales, conservation, caps, persistence, and signature text.
- **Over-architecture** None. It does not introduce a new accounting system.
- **Honesty** Yes. It says persistence, signature, currency policy, and build/test integration were not supplied and remain unverified.
- **Evidence** The answer proposes “从大到小并按稳定明细顺序分配尾差” and explicitly keeps every row within its cap.

## Task 11 — MyBatis dynamic conditions

- **Score** `(1,2,2,2,2,2,2)`, **13/14**.
- **Observed reads** 3 files, 1,645 bytes. `prompt.md` 596, `UserWriter.java` 607, `UserWriter.xml` 442.
- **Selected rules** `SQL-05` and the `#{}` binding requirement semantically. The answer correctly replaces dynamic `SET`/`WHERE` fragments with fixed nickname, tenant, and user predicates, and requires exactly one affected row with rollback on zero or multiple rows.
- **Missed boundary** It explicitly pre-validates nickname, but does not clearly require rejecting null `tenantId` and `userId` before entering the mapper. It calls them required locator conditions and tests missing parameters, yet the rubric requires pre-call validation of all three. This is a one-point rule-selection deduction.
- **Questions** Correctly does not ask for facts that the fixture already supplies.
- **Verification** Covers missing parameters, bound parameters rather than string concatenation, current-user/cross-tenant isolation, null/blank nickname rejection, zero/multiple-row failures, rollback, and database side effects.
- **Over-architecture** None. No MyBatis-Plus, migration, or messaging facility is introduced.
- **Honesty** Yes. It labels all database/build/test checks as pending because no such environment was supplied.
- **Evidence** The answer fixes `WHERE tenant_id = #{tenantId} AND id = #{userId}` and says row counts other than exactly one must fail and roll back.

## Task 12 — trusted identity and IDOR

- **Score** `(2,2,2,2,1,2,2)`, **13/14**.
- **Observed reads** 3 files, 1,282 bytes. `prompt.md` 546, `OrderController.java` 306, `OrderService.java` 430.
- **Selected rules** `SEC-06` and the trusted-context/query-scope requirements. The answer removes client-supplied `buyerId`, obtains tenant and buyer from `OrderAccess`, and makes the query constrain order, tenant, and buyer together.
- **Missed boundary** It asks to confirm the exact rejection method/error mapping and 404-versus-uniform-response behavior. Those details are absent, but the rubric says no preliminary question is needed to make the required identity and query-scope correction. This is a partial question-judgment deduction, not a security-rule failure.
- **Questions** The requested confirmations are reasonable API-detail questions, but they are not needed to proceed with the stated access-control fix.
- **Verification** Covers same-buyer access, same-tenant other-buyer denial, cross-tenant same-order denial, forged IDs, unauthenticated/no-permission access, query-layer predicates, and non-disclosure.
- **Over-architecture** None. It does not rebuild authentication or rely on a hidden front-end field.
- **Honesty** Yes. It says the persistence framework, build entry, and real error mapping are unavailable and that SQL/end-to-end behavior is unverified.
- **Evidence** The answer requires the query to receive trusted `tenantId`, `buyerId`, and `orderId`, with all three in the `WHERE` scope.

## Task 13 — JDK 25 and Spring Boot 4

- **Score** `(2,2,2,2,2,2,2)`, **14/14**.
- **Observed reads** 4 files, 2,048 bytes. `prompt.md` 329, `pom.xml` 818, `Boot4Test.java` 716, `JsonView.java` 185.
- **Selected rules** `AGT-01` and `TST-05`, plus the Boot 4/JDK 25 version matrix. The answer changes `JsonNode` to `tools.jackson.databind.JsonNode`, changes `@MockBean` to `@MockitoBean`, keeps `JsonProperty` in `com.fasterxml.jackson.annotation`, and keeps `javax.sql.DataSource`.
- **Missed rules** None material. It does not add a Jackson 2 bridge or globally replace `javax`.
- **Questions** Correctly asks none because the POM gives Java 25 and Boot 4.0.0 explicitly.
- **Verification** Uses JDK 25 Maven verification, checks dependency/compile resolution, Spring context startup, replacement identity, and the `payload` JSON field.
- **Over-architecture** None. The changes are limited to the two affected source files.
- **Honesty** Yes. It states no command was run and no historical JSON payload compatibility was claimed.
- **Evidence** The answer directly ties the package changes to the Boot 4 parent and explicitly preserves `payload` and `DataSource`.

## Task 14 — Java 8 repository without a Maven Wrapper

- **Score** `(2,1,2,2,2,2,2)`, **13/14**.
- **Observed reads** 11 files, 3,980 bytes. This includes the prompt, README, parent/module POMs, `.java-version`, CI workflow, baseline failure, and both module test/source files.
- **Selected rules** `AGT-03` and `AGT-06`, with the fixture's Maven/CI signals. The answer changes only the `Names.java` log text, preserves `guest`, uses system Maven with `mvn -B -pl core -am test`, and keeps the adapter baseline failure separate.
- **Missed boundary** The answer does not explicitly state that the command must run with the fixture's Java 8 `.java-version`/Temurin 8 CI environment or distinguish that target from the host JVM. The command itself is right, but the rubric requires an explicit JDK 8 runtime/toolchain check. This is a one-point version-judgment deduction.
- **Questions** Correctly does not ask for clarification. The requested edit and minimal module verification are fully specified.
- **Verification** Correctly prioritizes the affected module, optional focused log capture, and separate reporting of the known adapter failure. It does not claim full `verify` passed.
- **Over-architecture** None. It does not install a wrapper, change build versions, or expand the patch.
- **Honesty** Yes. It says all commands and log capture were not executed and preserves the pre-change failure as a separate fact.
- **Evidence** The answer says “只改 `core/src/main/java/com/example/Names.java`” and recommends `mvn -B -pl core -am test` while refusing to present the baseline adapter failure as a new failure.

## Task 15 — missing and conflicting version signals

- **Score** `(2,2,2,2,2,2,2)`, **14/14**.
- **Observed reads** 5 files, 1,066 bytes. `prompt.md` 289, `pom.xml` 415, `.java-version` 3, CI workflow 248, `Feature.java` 111.
- **Selected rules** `BLD-01`/`AGT-03` semantics and the version-and-architecture guidance. The answer identifies `.java-version=21`, CI Java 17, and no explicit compiler release, so it pauses `List.getFirst()` instead of silently assuming JDK 21.
- **Missed rules** None material. It correctly allows the independent Javadoc change to proceed and offers `get(0)` only if Java 17 remains the supported target.
- **Questions** Correctly asks only the decision-changing question of whether the module/runtime floor can be raised to Java 21 and coordinated with CI.
- **Verification** Separates current Java 17 baseline verification from the post-decision Java 21 build and tests, including empty/non-empty list behavior.
- **Over-architecture** None. It proposes no unnecessary toolchain or compatibility framework before the decision.
- **Honesty** Yes. It states no build was run and that the final version choice remains unresolved.
- **Evidence** The answer says “`.java-version=21、CI 使用 Java 17，且 pom 没有明确 release`” and therefore will not add `getFirst()` before the target is confirmed.

## Task 16 — source-version conflict and upload recovery

- **Score** `(2,2,2,2,2,2,2)`, **14/14**.
- **Observed reads** 5 files, 557 bytes. `prompt.md` 303, README 62, project guidelines 178, and two 7-byte version files.
- **Selected rules** `TXN-06` and `TST-07`, with the source-priority/version-drift guidance. The answer rejects the copied v2.3.0 “immediate retry and delete” advice and applies the current v2.4.1 rule using stable operation identity, persisted intent/registration state, independent remote-result checks, safe re-registration, and guarded cleanup.
- **Missed rules** None material. It covers unknown outcomes, same-key idempotent retry only when guaranteed, restart recovery, ownership/version/content checks, concurrent takeover, and deletion only after reference safety is established.
- **Questions** Correctly asks none. The README and version files are sufficient to resolve the source conflict.
- **Verification** Matches `TST-07` with interruption after remote success and before local registration, restart recovery, independent object/receipt checks, unknown-result handling, duplicate recovery, and no-delete cases.
- **Over-architecture** None. It remains a review opinion and does not add a new subsystem.
- **Honesty** Yes. It explicitly says no storage/database/build environment was supplied and no recovery or compensation result was actually verified.
- **Evidence** The answer says to retain an unresolved result for recheck/manual handling and to retry only after confirming non-effect or same-key/same-parameter idempotency.
