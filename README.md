# Staaaaaaaaaaaack (fork): Dynamic Item Load Management

Experimental Forge 1.20.1 fork of [Staaaaaaaaaaaack by frankV](https://github.com/frank89722/Staaaaaaaaaaaack/tree/04bf4f52185012f5d87e2b21d52953de6074499c), based on the Common and Forge source trees. [MIT license](LICENSE). Install on both server and client **instead of** Staaaaaaaaaaaack, never alongside it. The original mod ID, configuration names and `StxckExtraItemCount` format are retained.

## What changes

- No merging on spawn. Normal pickup is unchanged. Even under load, both entities must have ticked for at least 20 ticks before merging.
- Ordinary drops have **no fixed expiration deadline**. Age stops at 5,999 ticks unless the server permits normal Forge expiry. Fire, void damage, pickup and other non-age removal still apply. Entities with custom lifespans, negative ages, infinite pickup delay or custom subclasses are outside this policy.
- Each server tick, the mod measures elapsed time between Forge tick events and time inside item ticks. It uses a rolling 20-tick average. Above 50 ms per server tick with at least 5 ms in item ticks for 100 consecutive samples, normal neighbour checks can consolidate compatible drops using the configured distances. These initial thresholds are heuristics, not proof of causation. Client frame time, networking and save I/O are not measured separately.
- After 100 further pressured ticks without a successful merge, at most one ordinary drop per server tick may reach natural expiry. It must be at least 6,000 ticks old, in a chunk with at least 16 ordinary drops counted so far this tick, without a merge partner in range or hidden overflow items. Forge can still prevent expiry. A merge restarts the wait; loss of rolling pressure disables both actions. The policy does not search every loaded chunk for possible merges.

**Trade-offs:** Healthy servers can accumulate drops indefinitely. This can increase save size, tracking traffic and client rendering cost. Conversely, persistent server pressure can expire valuable ordinary drops as well as junk. Do not rely on this as storage or death protection. A return to upstream may cause old drops parked at age 5,999 to expire on the next tick. Back up worlds before changing builds and test rollback on a copy.

## Build and test

Use Java 17 and Forge 47.4.29. Run `./gradlew clean verifyFull stageRuntimeJar` for the policy tests and reobfuscated `build/libs/staaaaaaaaaaaack-fork-dynamic-item-load-management-0.1.0.jar`. These tests cover timing and expiry decisions, not actual Forge interactions.

Before deployment, use a disposable world. Check same-block mining drops, pickup by two players, custom lifespans, overflow counts after save/restart and return to upstream. Compare ordinary mining and sustained identical and incompatible piles against upstream on the same server. Verify client overlays and rendering separately. No profiler, client physics mod or modpack is required for the controller.
