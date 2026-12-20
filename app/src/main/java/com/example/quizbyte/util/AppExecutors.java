package com.example.quizbyte.util;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class AppExecutors {

    private static final int IO_THREADS = 4;

    public static final ExecutorService diskIO = Executors.newFixedThreadPool(IO_THREADS);

    private AppExecutors() {
    }
}
