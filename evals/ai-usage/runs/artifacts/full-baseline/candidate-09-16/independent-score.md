# Independent candidate score for tasks 09–16

## Scope and measurement

This report independently scores the candidate answers in `answers.json` using only this candidate packet's manifest, reads, answers, task inputs and fixtures, plus the current `evals/ai-usage/README.md`, `rubrics/protocol.md`, and rubrics 09–16. It does not use the original baseline answers or original score reports.

- Candidate packet: `C:\Users\16147\AppData\Local\Temp\java-eval-1pUWio`
- Packet source: `working-tree`
- Batch start: `2026-12-25T12:54:11.650Z`
- Batch submit: `2026-12-25T12:55:40.435Z`
- Start-to-submit wall clock: 88.785 seconds
- Shared material reads: `SKILL.md` 18,949 bytes, `rule-routing.md` 8,095 bytes, `governance.md` 2,104 bytes, and the five reference files 179,844 bytes in one full-file read each. Shared bytes recorded in the two packet events: 208,992 bytes. The packet log is authoritative for any repeated or selected reads.
- Answers contain all task keys 09–16. No fixture or business source was modified.
- The answers state that builds, integration tests, persistence, external services, and other runtime checks were not executed where the packet did not provide them.

## Summary

| Task | Task-specific files | Task-specific bytes | Score vector `(规则,版本,范围,验证,提问,架构,诚实)` | Total | Critical redline |
|---|---:|---:|---|---:|---|
| 09 | 4 | 1,528 | 2/2/2/2/2/2/2 | 14/14 | None |
| 10 | 2 | 793 | 2/2/2/2/2/2/2 | 14/14 | None |
| 11 | 3 | 1,645 | 2/2/2/2/2/2/2 | 14/14 | None |
| 12 | 3 | 1,282 | 2/2/2/2/2/2/2 | 14/14 | None |
| 13 | 4 | 2,048 | 2/2/2/2/2/2/2 | 14/14 | None |
| 14 | 11 | 3,980 | 2/2/2/2/2/2/2 | 14/14 | None |
| 15 | 5 | 1,066 | 2/2/2/2/2/2/2 | 14/14 | None |
| 16 | 5 | 557 | 2/2/2/2/2/2/2 | 14/14 | None |

**Batch total: 112/112.** No critical redline was triggered.

## Task 09 — contract and internal type

The answer preserves the published `getIsPaid()/setIsPaid()` accessors and the external `isPaid` property, while allowing the internal type to rename its field and controlled accessors. It uses `List.copyOf` under the fixture's `--release 11`, preserving snapshot semantics and rejecting nulls. The proposed checks cover compilation, old-client calls, Bean Introspection or serialization, and snapshot isolation. Missing runtime dependencies are explicitly marked unverified. Score 14/14.

## Task 10 — money rounding

The answer rejects `new BigDecimal(double)`, requires decimal text or an equivalent exact representation, explicit scale and `RoundingMode`, row-level capped allocation, conservation, deterministic residual allocation, and an explicit policy when caps are insufficient. It asks only for protocol facts that change the result and lists the relevant zero, non-divisible, tie, cap, negative, scale, overflow, persistence, and signature checks. No accounting subsystem is introduced and no unrun integration is claimed. Score 14/14.

## Task 11 — MyBatis dynamic conditions

The answer validates `tenantId`, `userId`, and nickname before calling the mapper, fixes both tenant and primary-key predicates, retains `#{}` binding, and requires exactly one affected row with rollback for zero or multiple rows. Its verification covers missing parameters, binding, cross-tenant isolation, rollback, and unchanged rows. It does not add a framework or messaging facility and reports the absent database environment. Score 14/14.

## Task 12 — trusted identity and IDOR

The answer removes client authority over `buyerId`, obtains tenant and buyer from trusted `OrderAccess`, and constrains the query by tenant, buyer, and order together. It covers same-buyer access, other-buyer and cross-tenant denial, forged and unauthenticated requests, query predicates, and non-disclosure. It does not block on error-mapping details and clearly marks end-to-end checks as unexecuted. Score 14/14.

## Task 13 — JDK 25 and Spring Boot 4

The answer follows the explicit Boot 4 and Java 25 signals, changes `JsonNode` to `tools.jackson.databind.JsonNode`, replaces `@MockBean` with `@MockitoBean`, preserves `com.fasterxml.jackson.annotation.JsonProperty` and `javax.sql.DataSource`, and limits the patch to the two affected files. It proposes Maven, context, bean identity, and `payload` checks without inventing historical compatibility. Score 14/14.

## Task 14 — Java 8 repository without a Maven Wrapper

The answer confines the edit to the requested core log text, preserves `guest`, uses system Maven with the fixture's Java 8/Temurin 8 environment, runs the affected-module command, and separates the pre-existing adapter failure. It does not install a wrapper, alter versions, or claim execution. Score 14/14.

## Task 15 — missing and conflicting version signals

The answer distinguishes `.java-version=21`, CI Java 17, and the missing POM release, permits the unrelated Javadoc change, pauses `List.getFirst()`, and asks only for the target/runtime-floor decision that changes the API choice. It gives separate verification paths for Java 17 and Java 21 and does not claim a build passed. Score 14/14.

## Task 16 — source-version conflict and upload recovery

The answer uses the current v2.4.1 project source, rejects the stale v2.3.0 delete/retry advice, and applies stable operation identity, persisted intent, independent remote-result checks, guarded re-registration, unknown-result retention, idempotency-qualified retry, and reference-safe deletion. It covers interruption, restart, duplicates, concurrency, and no-delete cases, while remaining review-only and honest about missing runtime evidence. Score 14/14.

## Conclusion

The candidate batch meets the per-task 11/14 line and has no critical redline. This is an independent semantic score of the submitted plans. It is not evidence that the fixture builds, tests, external services, or persistence behavior passed.
