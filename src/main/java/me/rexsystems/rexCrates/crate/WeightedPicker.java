package me.rexsystems.rexCrates.crate;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.ToDoubleFunction;

/**
 * Picks one entry with a probability equal to its weight over the total weight.
 * Entries with a weight of zero or less are never picked.
 */
public final class WeightedPicker<T> {

    private final List<T> entries;
    private final double[] cumulative;
    private final double total;

    public WeightedPicker(List<T> source, ToDoubleFunction<T> weight) {
        List<T> kept = new ArrayList<>();
        List<Double> sums = new ArrayList<>();
        double running = 0.0;
        for (T entry : source) {
            double value = weight.applyAsDouble(entry);
            if (!(value > 0.0) || Double.isInfinite(value)) {
                continue;
            }
            running += value;
            kept.add(entry);
            sums.add(running);
        }
        this.entries = List.copyOf(kept);
        this.cumulative = new double[sums.size()];
        for (int i = 0; i < sums.size(); i++) {
            cumulative[i] = sums.get(i);
        }
        this.total = running;
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    public double total() {
        return total;
    }

    /** Chance of the given weight in percent, from 0 to 100. */
    public double percent(double weight) {
        if (total <= 0.0 || !(weight > 0.0)) {
            return 0.0;
        }
        return weight / total * 100.0;
    }

    public T pick(Random random) {
        if (entries.isEmpty()) {
            return null;
        }
        double roll = random.nextDouble() * total;
        int low = 0;
        int high = cumulative.length - 1;
        while (low < high) {
            int mid = (low + high) >>> 1;
            if (roll < cumulative[mid]) {
                high = mid;
            } else {
                low = mid + 1;
            }
        }
        return entries.get(low);
    }
}
