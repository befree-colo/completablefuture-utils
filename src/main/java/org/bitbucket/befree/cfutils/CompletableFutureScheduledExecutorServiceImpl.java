package org.bitbucket.befree.cfutils;

import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Implementation of the {@link CompletableFutureScheduledExecutorService}. Each method will wrap the given
 * {@link Runnable} or {@link Callable} with logic to delegate the response to a newly created {@link CompletableFuture}
 * This implementation doesn't use any additional threads to poll for the future to be done. Instead it wraps the
 * given Runnable and Callable objects to complete when they are finished.
 * <p>
 * Calling cancel on the returned {@link CompletableFuture} is passed through to the original {@link Future}
 * <p>
 * Periodic tasks follow the same semantics as {@link ScheduledExecutorService}: the returned future never completes
 * normally. It only completes when it is cancelled, or exceptionally if an execution of the task throws, in which
 * case subsequent executions are suppressed.
 */
public class CompletableFutureScheduledExecutorServiceImpl implements CompletableFutureScheduledExecutorService {

    private final ScheduledExecutorService scheduledExecutorService;

    /**
     * Creates an instance using a {@link ScheduledExecutorService} that can be created by normal means.
     * For example:
     * {@link Executors#newSingleThreadScheduledExecutor()}
     *
     * @param scheduledExecutorService The underlying service that will be used to do the work
     */
    public CompletableFutureScheduledExecutorServiceImpl(ScheduledExecutorService scheduledExecutorService) {
        this.scheduledExecutorService = scheduledExecutorService;
    }

    @Override
    public ScheduledCompletableFuture<Void> schedule(Runnable command, long delay, TimeUnit unit) {
        return new ScheduledCompletableFuture<>(f ->
                scheduledExecutorService.schedule(() -> {
                    try {
                        command.run();
                        f.complete(null);
                    } catch (final Throwable t) {
                        f.completeExceptionally(t);
                        throw t;
                    }
                }, delay, unit));
    }

    @Override
    public <V> ScheduledCompletableFuture<V> schedule(Callable<V> callable, long delay, TimeUnit unit) {
        return new ScheduledCompletableFuture<>(f ->
                scheduledExecutorService.schedule(() -> {
                    try {
                        V result = callable.call();
                        f.complete(result);
                        return result;
                    } catch (final Throwable t) {
                        f.completeExceptionally(t);
                        throw t;
                    }
                }, delay, unit));
    }

    @Override
    public ScheduledCompletableFuture<?> scheduleAtFixedRate(Runnable command, long initialDelay, long period, TimeUnit unit) {
        return new ScheduledCompletableFuture<>(f ->
                scheduledExecutorService.scheduleAtFixedRate(periodic(command, f), initialDelay, period, unit));
    }

    @Override
    public ScheduledCompletableFuture<?> scheduleWithFixedDelay(Runnable command, long initialDelay, long delay, TimeUnit unit) {
        return new ScheduledCompletableFuture<>(f ->
                scheduledExecutorService.scheduleWithFixedDelay(periodic(command, f), initialDelay, delay, unit));
    }

    /**
     * Wraps a periodic command. A successful run leaves the future incomplete; a failure completes it exceptionally
     * and rethrows so the underlying executor stops scheduling further runs.
     */
    private static Runnable periodic(Runnable command, CompletableFuture<?> f) {
        return () -> {
            try {
                command.run();
            } catch (final Throwable t) {
                f.completeExceptionally(t);
                throw t;
            }
        };
    }
}
