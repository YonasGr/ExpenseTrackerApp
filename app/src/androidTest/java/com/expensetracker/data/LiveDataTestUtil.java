package com.expensetracker.data;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import androidx.test.platform.app.InstrumentationRegistry;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/** Reads the current value of a LiveData in a test. Pair with InstantTaskExecutorRule. */
final class LiveDataTestUtil {

    private LiveDataTestUtil() {
    }

    static <T> T getValue(LiveData<T> liveData) throws InterruptedException {
        AtomicReference<T> value = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        Observer<T> observer = v -> {
            value.set(v);
            latch.countDown();
        };
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> liveData.observeForever(observer));
        if (!latch.await(3, TimeUnit.SECONDS)) {
            throw new AssertionError("LiveData did not emit");
        }
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> liveData.removeObserver(observer));
        return value.get();
    }
}
