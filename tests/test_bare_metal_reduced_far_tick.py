"""Tests for Bare Metal reduced far tick (World.updateEntities consumer).

Source-level checks (no JDK needed, same style as
test_bare_metal_toggle.py) pin the wiring: client-only gate, OFF path
identical to vanilla, critical set, tile entities untouched. A Python
replica of the pure decision in ReducedFarTick.java checks the rule
itself: near/player/critical tick every tick, far ticks exactly 1-in-4,
phases spread so no single tick spikes. The bench
(perfbench.ReducedFarTickBench) runs the same checks against the real
Java class; its JSON output is validated here for consistency.
"""
from pathlib import Path
import json
import re
import unittest

ROOT = Path(__file__).resolve().parents[1]
WORLD = ROOT / "sources/main/java/net/minecraft/world/World.java"
BARE_METAL = ROOT / "sources/main/java/net/lax1dude/eaglercraft/v1_8/BareMetal.java"
DECISION = ROOT / "sources/main/java/net/lax1dude/eaglercraft/v1_8/ReducedFarTick.java"
BENCH = ROOT / "perfbench/src/perfbench/ReducedFarTickBench.java"
BENCH_JSON = ROOT / "docs/perf/reduced-far-tick.json"

INTERVAL = 4
FAR_DIST_SQ = 32.0 * 32.0


def read(path):
    return Path(path).read_text(encoding="utf-8")


def phase(entity_id, interval=INTERVAL):
    h = (entity_id ^ (entity_id >> 16)) & 0xFFFFFFFF
    h ^= h >> 8
    return h & (interval - 1)


def should_tick(enabled, local_player, critical, dist_sq, entity_id, tick):
    if not enabled or local_player or critical:
        return True
    if dist_sq <= FAR_DIST_SQ:
        return True
    return (tick & (INTERVAL - 1)) == phase(entity_id)


class WiringTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.world = read(WORLD)
        cls.bare_metal = read(BARE_METAL)
        cls.decision = read(DECISION)

    def test_constants_are_the_documented_ones(self):
        self.assertIn("FAR_TICK_INTERVAL = 4;", self.bare_metal)
        self.assertIn("FAR_TICK_DISTANCE_SQ = 32.0D * 32.0D;", self.bare_metal)

    def test_decision_class_is_import_free(self):
        # So the bench can compile the exact production decision standalone.
        self.assertNotRegex(self.decision, r"(?m)^import ")

    def test_client_only_gate(self):
        # Integrated server (WorldServer, isRemote=false) must never reduce.
        self.assertRegex(
            self.world,
            r"if \(this\.isRemote\) \{\s*"
            r"Minecraft mc = Minecraft\.getMinecraft\(\);")
        self.assertIn("BareMetal.isReducedFarTickEnabled(mc.gameSettings)",
                      self.world)
        self.assertIn("mc.thePlayer.worldObj == this", self.world)

    def test_off_path_is_vanilla(self):
        # farTickPlayer only set when master+sub ON; skip block requires it.
        self.assertIn("Entity farTickPlayer = null;", self.world)
        self.assertIn("if (farTickPlayer != null && !entity2.isDead) {",
                      self.world)
        # Exactly one place assigns it (inside the gate above).
        self.assertEqual(self.world.count("farTickPlayer = mc.thePlayer;"), 1)

    def test_no_sqrt_no_allocation_in_decision_path(self):
        start = self.world.index("if (farTickPlayer != null")
        block = self.world[start:self.world.index('startSection("tick")', start)]
        code = re.sub(r"//.*", "", block)  # strip comments
        self.assertNotIn("sqrt", code)
        self.assertNotIn("new ", code)
        self.assertIn("dx * dx + dy * dy + dz * dz", block)

    def test_critical_set(self):
        start = self.world.index("private static boolean isCriticalFarEntity")
        body = self.world[start:self.world.index("\n\t}", start)]
        for token in ["entity instanceof EntityPlayer",
                      "entity.riddenByEntity instanceof EntityPlayer",
                      "entity.ridingEntity == localPlayer",
                      "((EntityLivingBase) entity).hurtTime > 0",
                      "entity instanceof IProjectile",
                      "entity instanceof EntityFireball",
                      "entity instanceof EntityTNTPrimed",
                      "entity instanceof EntityFallingBlock",
                      "entity instanceof EntityFishHook"]:
            self.assertIn(token, body, token)

    def test_tile_entities_untouched(self):
        # No far-tick reference inside the blockEntities section.
        start = self.world.index('endStartSection("blockEntities")')
        end = self.world.index('endStartSection("pendingBlockEntities")')
        section = self.world[start:end]
        self.assertNotIn("farTick", section)
        self.assertNotIn("ReducedFarTick", section)

    def test_bench_constants_match_production(self):
        bench = read(BENCH)
        self.assertIn("INTERVAL = 4;", bench)
        self.assertIn("FAR_DIST_SQ = 32.0D * 32.0D;", bench)


class DecisionRuleTests(unittest.TestCase):
    TICKS = 400

    def count(self, **kw):
        return sum(1 for t in range(self.TICKS)
                   if should_tick(tick=t, **kw))

    def test_off_ticks_everything(self):
        for dist_sq in (0.0, FAR_DIST_SQ, 128.0 ** 2):
            self.assertEqual(self.count(enabled=False, local_player=False,
                                        critical=False, dist_sq=dist_sq,
                                        entity_id=12345), self.TICKS)

    def test_near_and_boundary_tick_every_tick(self):
        for dist_sq in (0.0, 16.0 ** 2, FAR_DIST_SQ):  # exactly 32 included
            self.assertEqual(self.count(enabled=True, local_player=False,
                                        critical=False, dist_sq=dist_sq,
                                        entity_id=12345), self.TICKS)

    def test_far_ticks_exactly_one_in_four(self):
        for entity_id in (0, 1, 7, 100000, 999999):
            self.assertEqual(self.count(enabled=True, local_player=False,
                                        critical=False,
                                        dist_sq=FAR_DIST_SQ + 1.0,
                                        entity_id=entity_id),
                             self.TICKS // INTERVAL, entity_id)

    def test_player_and_critical_always_tick(self):
        far = 128.0 ** 2
        self.assertEqual(self.count(enabled=True, local_player=True,
                                    critical=False, dist_sq=far,
                                    entity_id=1), self.TICKS)
        self.assertEqual(self.count(enabled=True, local_player=False,
                                    critical=True, dist_sq=far,
                                    entity_id=1), self.TICKS)

    def test_phases_spread_no_spike(self):
        # Sequential ids (how the game hands them out): perfectly even.
        counts = [0] * INTERVAL
        for i in range(2900):
            counts[phase(100000 + i)] += 1
        self.assertEqual(counts, [725] * INTERVAL)
        # Stride-4 ids (would synchronise a naive id & 3): still spread,
        # worst phase within 10% of the mean.
        counts = [0] * INTERVAL
        for i in range(2900):
            counts[phase(100000 + i * 4)] += 1
        self.assertLessEqual(max(counts), 2900 / INTERVAL * 1.10, counts)
        self.assertGreaterEqual(min(counts), 2900 / INTERVAL * 0.90, counts)

    def test_per_tick_total_is_flat(self):
        # Bench workload shape: 1100 always-tick + 2900 far.
        per_tick = []
        for t in range(self.TICKS):
            n = 1100 + sum(1 for i in range(2900)
                           if should_tick(True, False, False, 64.0 ** 2,
                                          100000 + i, t))
            per_tick.append(n)
        self.assertEqual(min(per_tick), max(per_tick))
        self.assertEqual(max(per_tick), 1100 + 725)


class BenchJsonTests(unittest.TestCase):
    def test_json_consistent_with_workload(self):
        data = json.loads(read(BENCH_JSON))
        w = data["workload"]
        always = 1 + w["near_le_32_blocks"] + w["far_critical"]
        self.assertEqual(data["entity_ticks_off"],
                         w["entities"] * w["ticks"])
        self.assertEqual(data["entity_ticks_on"],
                         always * w["ticks"]
                         + w["far_33_to_128_blocks"] * w["ticks"] // INTERVAL)
        self.assertEqual(data["per_tick_on"]["max"],
                         data["per_tick_on"]["min"])  # no spike tick
        self.assertEqual(sum(data["phase_counts_sequential_ids"]),
                         w["far_33_to_128_blocks"])


if __name__ == "__main__":
    unittest.main()
