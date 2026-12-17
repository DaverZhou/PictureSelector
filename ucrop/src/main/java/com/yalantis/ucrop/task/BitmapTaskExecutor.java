package com.yalantis.ucrop.task;

import android.os.Handler;
import android.os.Looper;

import androidx.core.util.Consumer;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.FutureTask;

final class BitmapTaskExecutor {
    private static final ExecutorService WORKERS = Executors.newFixedThreadPool(2);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private BitmapTaskExecutor() {}

    static <T> FutureTask<T> submit(Callable<T> work, Consumer<T> callback, Consumer<Exception> failure) {
        FutureTask<T> task = new FutureTask<T>(work) {
            @Override
            protected void done() {
                MAIN.post(() -> {
                    if (isCancelled()) return;
                    T result;
                    try {
                        result = get();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return;
                    } catch (java.util.concurrent.ExecutionException e) {
                        failure.accept(new IllegalStateException(e.getCause()));
                        return;
                    }
                    callback.accept(result);
                });
            }
        };
        WORKERS.execute(task);
        return task;
    }
}
