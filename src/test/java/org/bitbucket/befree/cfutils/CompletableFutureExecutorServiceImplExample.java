package org.bitbucket.befree.cfutils;

import org.junit.jupiter.api.Test;

import java.util.concurrent.*;

class CompletableFutureExecutorServiceImplExample {
    @Test
    void exampleSubmitRunnable() throws InterruptedException, ExecutionException, TimeoutException {
        ExecutorService executorService = Executors.newSingleThreadExecutor();
        CompletableFutureExecutorService completableFutureExecutorService = new CompletableFutureExecutorServiceImpl(executorService);
        CompletableFuture<?> completableFuture = completableFutureExecutorService.submit(() -> System.out.println("Hello World!"));
        System.out.println("Started runnable");
        completableFuture.whenComplete((v, ex) -> System.out.println("whenComplete works!"));

        // need to wait for the Callable to finish or the test will finish first
        completableFuture.get(100, TimeUnit.MILLISECONDS);
    }

    @Test
    void exampleSubmitCallable() throws InterruptedException, ExecutionException, TimeoutException {
        ExecutorService executorService = Executors.newSingleThreadExecutor();
        CompletableFutureExecutorService completableFutureExecutorService = new CompletableFutureExecutorServiceImpl(executorService);
        CompletableFuture<String> completableFuture = completableFutureExecutorService.submit(() -> "Hello World!");
        System.out.println("Started callable");
        completableFuture.whenComplete((v, ex) -> System.out.println("whenComplete works! Result is " + v));

        // need to wait for the Callable to finish or the test will finish first
        String result = completableFuture.get(100, TimeUnit.MILLISECONDS);
        System.out.print("Result is " + result);
    }
}
