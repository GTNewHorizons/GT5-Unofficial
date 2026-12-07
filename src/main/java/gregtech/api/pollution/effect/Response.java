package gregtech.api.pollution.effect;

@FunctionalInterface
public interface Response {

    double at(double value);

    static Response constant(double result) {
        return value -> result;
    }

    static Response points(double... valueResultPairs) {
        if (valueResultPairs.length < 4 || valueResultPairs.length % 2 != 0) {
            throw new IllegalArgumentException("Expected at least two value/result pairs");
        }
        double[] values = new double[valueResultPairs.length / 2];
        double[] results = new double[values.length];
        for (int i = 0; i < values.length; i++) {
            values[i] = valueResultPairs[2 * i];
            results[i] = valueResultPairs[2 * i + 1];
            if (!Double.isFinite(values[i]) || !Double.isFinite(results[i])) {
                throw new IllegalArgumentException("Values and results must be finite");
            }
            if (i > 0 && values[i] <= values[i - 1]) {
                throw new IllegalArgumentException("Values must be strictly increasing");
            }
        }
        return value -> {
            if (value <= values[0]) return results[0];
            for (int i = 1; i < values.length; i++) {
                if (value <= values[i]) {
                    double t = (value - values[i - 1]) / (values[i] - values[i - 1]);
                    return results[i - 1] + t * (results[i] - results[i - 1]);
                }
            }
            return results[results.length - 1];
        };
    }
}
