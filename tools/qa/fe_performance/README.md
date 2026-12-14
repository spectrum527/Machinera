# NeoForge 26.2 grid comparison

Run the benchmark from the Machinera repository root. Supply a NeoForge 26.2.0.95 development server launcher whose `unix_args.txt` uses a local `-cp` class path, a Java 25 home, an accepted `eula.txt` in the launcher directory and an archived 3.9.9 mod JAR. The 4.0.0 candidate defaults to the local release build. The two production JARs stay intact. The script compiles the small probe as a separate test mod.

```sh
python3 tools/qa/fe_performance.py \
  --launcher build/fe/matrix1/26.2 \
  --java-home "$JAVA_HOME" \
  --legacy ../Ecolera/.mhera-libs/mhera-neoforge-26.2-3.9.9.jar \
  --output build/fe/grid-comparison
```

Each run needs a new output directory. Use `--reverse` to change the order of the two versions. To compare another candidate against the same initial world, pass `--seed-world build/fe/grid-comparison/seed/world` from an earlier run. That world contains the probe alone. Never use a production save.

The first server preloads 32 chunks in a flat world. Each tested server starts in its own directory with an identical copy of that world. Each uses three logical CPUs, G1, a 1 GiB initial heap, a 2 GiB maximum heap and an accelerated target of 200 ticks per second. The default workload runs for 100 warm-up ticks followed by 1,000 measured ticks. Only the measured ticks count towards the energy and timing results.

| Workload | Setup |
|---|---|
| Idle | 20 empty MFSU donors and 20 empty receivers on 20 separate lines, each eight glass fibre cables long |
| Loaded | The same lines with all 20 donors initially charged to capacity |
| Churn | One cable removed or replaced each tick in a rotating sequence on 19 of the loaded lines |
| Shared | 20 full donors and 20 receivers on two 58-segment buses connected by a single 15-segment trunk |
| Cross chunk | 20 parallel 120-segment lines across 32 forced chunks, 2,400 segments in total |

The timing window starts in the high-priority server pre-tick event and ends in the low-priority post-tick event. It includes deliberate topology changes and level settlement. Setup, explicit collections and sample export occur outside the timed interval. Both versions report donor debit and receiver uptake in FE. The harness scales legacy energy by four. A 4.0 imbalance or an inactive loaded network fails the run.

`summary.csv` lists tick duration in milliseconds, with the median and nearest-rank P95 and P99. The raw files in each version directory include nanoseconds, heap samples, per-phase energy and counters. `run.json` records hashes, settings and runtime versions. The heap columns use live JVM usage before and after the workload and after an explicit collection. Short samples can reveal allocation spikes. A long soak test is needed to evaluate slow leaks.

The 4.0 counters come from `FeNetwork.statistics()`. Version 3.9.9 exposes no counters. The test reads the identity of a cached route on the unchanged first lane after each tick. A new object indicates a rebuild. Every rebuild in that version computes routes once per cached source. The legacy counts are lower bounds because multiple rebuilds within one tick can appear as a single replacement. Both versions measure steady-state activity after the warm-up.
