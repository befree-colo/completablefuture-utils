package org.bitbucket.befree.util;

import java.util.concurrent.*;

/**
 * Implementation of the {@link CompletableFutureScheduledExecutorService}. Each method will wrap the given
 * {@link Runnable} or {@link Callable} with logic to delegate the response to a newly created {@link CompletableFuture}
 */
public class CompletableFutureScheduledExecutorServiceImpl implements CompletableFutureScheduledExecutorService {

    private final ScheduledExecutorService scheduledExecutorService;

    /**
     * Creates an instance using a {@link ScheduledExecutorService} that can be created by normal means. For example:
     * Executors.newSingleThreadExecutor()
     *
     * @param scheduledExecutorService The underlying service that will be used to do the work
     */
    public CompletableFutureScheduledExecutorServiceImpl(ScheduledExecutorService scheduledExecutorService) {
        this.scheduledExecutorService = scheduledExecutorService;
    }

    @Override
    public CompletableFuture<Void> schedule(Runnable command, long delay, TimeUnit unit) {
        CompletableFuture<Void> futureResult = new CompletableFuture<>();
        scheduledExecutorService.schedule(() -> {
            try {
                command.run();
                futureResult.complete(null);
            } catch (final Exception e) {
                futureResult.completeExceptionally(e);
            }
        }, delay, unit);

        return futureResult;
    }

    @Override
    public <V> CompletableFuture<V> schedule(Callable<V> callable, long delay, TimeUnit unit) {
        CompletableFuture<V> futureResult = new CompletableFuture<>();
        scheduledExecutorService.schedule(() -> {
            try {
                V result = callable.call();
                futureResult.complete(result);
                return result;
            } catch (final Exception e) {
                futureResult.completeExceptionally(e);
                throw e;
            }
        }, delay, unit);
        return futureResult;
    }

    @Override
    public CompletableFuture<?> scheduleAtFixedRate(Runnable command, long initialDelay, long period, TimeUnit unit) {
        CompletableFuture<Void> futureResult = new CompletableFuture<>();
        scheduledExecutorService.scheduleAtFixedRate(() -> {
            try {
                command.run();
                futureResult.complete(null);
            } catch (final Exception e) {
                futureResult.completeExceptionally(e);
            }
        }, initialDelay, period, unit);

        return futureResult;

    }

    @Override
    public CompletableFuture<?> scheduleWithFixedDelay(Runnable command, long initialDelay, long delay, TimeUnit unit) {
        CompletableFuture<Void> futureResult = new CompletableFuture<>();
        scheduledExecutorService.scheduleWithFixedDelay(() -> {
            try {
                command.run();
                futureResult.complete(null);
            } catch (final Exception e) {
                futureResult.completeExceptionally(e);
            }
        }, initialDelay, delay, unit);

        return futureResult;
    }
}
