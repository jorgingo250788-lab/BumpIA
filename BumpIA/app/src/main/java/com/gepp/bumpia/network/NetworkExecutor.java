package com.gepp.bumpia.network;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class NetworkExecutor {

    private static final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    public static void execute(Runnable runnable) {

        executor.execute(runnable);
    }
}