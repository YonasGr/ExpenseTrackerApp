package com.expensetracker.ui;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.Observer;

import java.util.Objects;

/**
 * Small LiveData combinators with plain Java functional interfaces. They behave like
 * {@code Transformations.map / switchMap / distinctUntilChanged}, but avoid the overload ambiguity
 * those have for Java lambdas in recent lifecycle versions.
 */
public final class LiveDataUtil {

    public interface Mapper<I, O> {
        O apply(I input);
    }

    public interface Switcher<I, O> {
        LiveData<O> apply(I input);
    }

    public interface Combiner<A, B, O> {
        O apply(A first, B second);
    }

    private LiveDataUtil() {
    }

    /** A LiveData that emits {@code mapper} applied to every value of {@code source}. */
    public static <I, O> LiveData<O> map(LiveData<I> source, Mapper<I, O> mapper) {
        MediatorLiveData<O> result = new MediatorLiveData<>();
        result.addSource(source, value -> result.setValue(mapper.apply(value)));
        return result;
    }

    /**
     * A LiveData that follows the LiveData {@code switcher} returns for the latest value of
     * {@code trigger}, dropping the previous one. Used to re-run a query when a filter changes.
     */
    public static <I, O> LiveData<O> switchMap(LiveData<I> trigger, Switcher<I, O> switcher) {
        MediatorLiveData<O> result = new MediatorLiveData<>();
        result.addSource(trigger, new Observer<I>() {
            @Nullable
            private LiveData<O> current;

            @Override
            public void onChanged(I value) {
                LiveData<O> next = switcher.apply(value);
                if (next == current) {
                    return;
                }
                if (current != null) {
                    result.removeSource(current);
                }
                current = next;
                if (next != null) {
                    result.addSource(next, result::setValue);
                }
            }
        });
        return result;
    }

    /** A LiveData that emits once both sources have a value, and again whenever either changes. */
    public static <A, B, O> LiveData<O> combine(
            LiveData<A> first, LiveData<B> second, Combiner<A, B, O> combiner) {
        MediatorLiveData<O> result = new MediatorLiveData<>();
        Runnable update = () -> {
            A a = first.getValue();
            B b = second.getValue();
            if (a != null && b != null) {
                result.setValue(combiner.apply(a, b));
            }
        };
        result.addSource(first, value -> update.run());
        result.addSource(second, value -> update.run());
        return result;
    }

    /** A LiveData that skips values equal to the one it emitted last. */
    public static <T> LiveData<T> distinctUntilChanged(LiveData<T> source) {
        MediatorLiveData<T> result = new MediatorLiveData<>();
        boolean[] emitted = {false};
        result.addSource(source, value -> {
            if (!emitted[0] || !Objects.equals(result.getValue(), value)) {
                emitted[0] = true;
                result.setValue(value);
            }
        });
        return result;
    }
}
