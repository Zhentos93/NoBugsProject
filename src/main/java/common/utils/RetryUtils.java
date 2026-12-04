package common.utils;

import java.util.Objects;
import java.util.function.Predicate;
import java.util.function.Supplier;

public final class RetryUtils {
    private RetryUtils() {
    }

    /**
     * Принимаем на вход общего ретрая:
     * 1) что повторяем
     * 2) условие выхода
     * 3) максимальное количество попыток
     * 4) задержка между каждой попыткой
     */
    public static <T> T retry(
            Supplier<T> action,
            Predicate<T> condition,
            int maxAttempts,
            long delayMillis) {
        Objects.requireNonNull(action, "action");
        Objects.requireNonNull(condition, "condition");
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts must be positive");
        }
        if (delayMillis < 0) {
            throw new IllegalArgumentException("delayMillis must not be negative");
        }

        T result = null;
        for (int attempt = 0; attempt < maxAttempts; attempt++) {
            result = action.get();
            if (condition.test(result)) {
                return result;
            }

            if (attempt + 1 < maxAttempts) {
                try {
                    Thread.sleep(delayMillis);
                } catch (InterruptedException error) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("Retry interrupted after attempt " + (attempt + 1), error);
                }
            }
        }

        throw new AssertionError(
                "Condition was not satisfied after "
                        + maxAttempts
                        + " attempts; last result: "
                        + result);
    }
}
