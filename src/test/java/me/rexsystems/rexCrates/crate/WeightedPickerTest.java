package me.rexsystems.rexCrates.crate;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WeightedPickerTest {

    private record Entry(String id, double weight) {
    }

    @Test
    void zeroAndNegativeWeightsAreNeverPicked() {
        WeightedPicker<Entry> picker = new WeightedPicker<>(List.of(
                new Entry("never", 0), new Entry("negative", -5), new Entry("always", 1)), Entry::weight);
        Random random = new Random(7L);
        for (int i = 0; i < 1_000; i++) {
            assertEquals("always", picker.pick(random).id());
        }
    }

    @Test
    void emptyPickerReturnsNull() {
        WeightedPicker<Entry> picker = new WeightedPicker<>(List.of(new Entry("none", 0)), Entry::weight);
        assertTrue(picker.isEmpty());
        assertNull(picker.pick(new Random(1L)));
    }

    @Test
    void percentMatchesWeightShare() {
        WeightedPicker<Entry> picker = new WeightedPicker<>(List.of(
                new Entry("a", 30), new Entry("b", 70)), Entry::weight);
        assertEquals(30.0, picker.percent(30), 1e-9);
        assertEquals(70.0, picker.percent(70), 1e-9);
        assertEquals(0.0, picker.percent(0), 1e-9);
    }

    @Test
    void picksFollowTheWeights() {
        WeightedPicker<Entry> picker = new WeightedPicker<>(List.of(
                new Entry("common", 75), new Entry("rare", 20), new Entry("epic", 5)), Entry::weight);
        Random random = new Random(42L);
        Map<String, Integer> counts = new HashMap<>();
        int rolls = 200_000;
        for (int i = 0; i < rolls; i++) {
            counts.merge(picker.pick(random).id(), 1, Integer::sum);
        }
        assertEquals(0.75, counts.get("common") / (double) rolls, 0.01);
        assertEquals(0.20, counts.get("rare") / (double) rolls, 0.01);
        assertEquals(0.05, counts.get("epic") / (double) rolls, 0.01);
    }

    @Test
    void edgeRollsLandInsideTheRange() {
        WeightedPicker<Entry> picker = new WeightedPicker<>(List.of(
                new Entry("first", 1), new Entry("last", 1)), Entry::weight);
        assertEquals("first", picker.pick(fixed(0.0)).id());
        assertEquals("last", picker.pick(fixed(0.999999)).id());
    }

    private static Random fixed(double value) {
        return new Random() {
            @Override
            public double nextDouble() {
                return value;
            }
        };
    }
}
