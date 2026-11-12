package org.bitbucket.befree.cfutils;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CompletableFutureScheduledExecutorServiceImplTest {

    private static final long SCHEDULE_DELAY_MS = 123L;
    private static final long SCHEDULE_PERIOD_MS = 456L;
    private static final long SCHED_FUTURE_DELAY = 5L;

    private CompletableFutureScheduledExecutorServiceImpl classUnderTest;

    @Mock
    private ScheduledExecutorService mockSchedExecSvc;

    @BeforeEach
    void runBeforeEach() {
        classUnderTest = new CompletableFutureScheduledExecutorServiceImpl(mockSchedExecSvc);
    }

    @Test
    void testScheduleWithRunnable() throws Exception {
        AtomicBoolean hasRun = new AtomicBoolean(false);

        ScheduledFuture mockSchedFuture = mock(ScheduledFuture.class);
        when(mockSchedFuture.getDelay(TimeUnit.SECONDS)).thenReturn(SCHED_FUTURE_DELAY);
        doReturn(mockSchedFuture).when(mockSchedExecSvc).schedule(any(Runnable.class), eq(SCHEDULE_DELAY_MS), eq(TimeUnit.MILLISECONDS));

        // run the method under test
        ScheduledCompletableFuture<Void> completableFuture = classUnderTest.schedule(
                () -> hasRun.set(true),
                SCHEDULE_DELAY_MS, TimeUnit.MILLISECONDS);

        // verify the delay is coming through
        assertEquals(SCHED_FUTURE_DELAY, completableFuture.getDelay(TimeUnit.SECONDS));

        // capture the Runnable
        ArgumentCaptor<Runnable> runnableArgumentCaptor = ArgumentCaptor.forClass(Runnable.class);
        verify(mockSchedExecSvc).schedule(runnableArgumentCaptor.capture(), eq(SCHEDULE_DELAY_MS), eq(TimeUnit.MILLISECONDS));

        assertFalse(completableFuture.isDone(), "future shouldn't be done yet");
        assertFalse(hasRun.get(), "runnable shouldn't be done yet");

        // run the Runnable we captured earlier
        runnableArgumentCaptor.getValue().run();

        // verify everything is done now, the get will timeout if it wasn't completed
        assertTrue(completableFuture.isDone(), "future should be done now");
        completableFuture.get(1, TimeUnit.MILLISECONDS);
        assertTrue(hasRun.get(), "runnable should be done now");
    }

    @Test
    void testCancelingScheduleWithRunnable() {
        AtomicBoolean hasRun = new AtomicBoolean(false);

        ScheduledFuture mockSchedFuture = mock(ScheduledFuture.class);
        when(mockSchedFuture.cancel(true)).thenReturn(true);
        doReturn(mockSchedFuture).when(mockSchedExecSvc).schedule(any(Runnable.class), eq(SCHEDULE_DELAY_MS), eq(TimeUnit.MILLISECONDS));

        // run the method under test
        ScheduledCompletableFuture<Void> completableFuture = classUnderTest.schedule(
                () -> hasRun.set(true),
                SCHEDULE_DELAY_MS, TimeUnit.MILLISECONDS);

        // capture the Runnable
        ArgumentCaptor<Runnable> runnableArgumentCaptor = ArgumentCaptor.forClass(Runnable.class);
        verify(mockSchedExecSvc).schedule(runnableArgumentCaptor.capture(), eq(SCHEDULE_DELAY_MS), eq(TimeUnit.MILLISECONDS));

        assertFalse(completableFuture.isDone(), "future shouldn't be done yet");
        assertFalse(hasRun.get(), "runnable shouldn't be done yet");

        // now cancel the CompletableFuture
        assertTrue(completableFuture.cancel(true), "cancel should have been successful");

        // verify that the cancel trickles down
        verify(mockSchedFuture).cancel(true);

        // verify everything is done now, the get will timeout if it wasn't completed
        assertTrue(completableFuture.isCancelled(), "future should have been cancelled");
        assertTrue(completableFuture.isDone(), "future should be done now");
        assertThrows(CancellationException.class, () -> completableFuture.get(1, TimeUnit.MILLISECONDS));
        assertFalse(hasRun.get(), "runnable still shouldn't have run");
    }

    @Test
    void testScheduleWithRunnableThatHasError() {
        ScheduledFuture mockSchedFuture = mock(ScheduledFuture.class);
        doReturn(mockSchedFuture).when(mockSchedExecSvc).schedule(any(Runnable.class), eq(SCHEDULE_DELAY_MS), eq(TimeUnit.MILLISECONDS));

        // run the method under test
        ScheduledCompletableFuture<Void> completableFuture = classUnderTest.schedule((Runnable) () -> {
            throw new IllegalStateException("test");
        }, SCHEDULE_DELAY_MS, TimeUnit.MILLISECONDS);

        // capture the Runnable
        ArgumentCaptor<Runnable> runnableArgumentCaptor = ArgumentCaptor.forClass(Runnable.class);
        verify(mockSchedExecSvc).schedule(runnableArgumentCaptor.capture(), eq(SCHEDULE_DELAY_MS), eq(TimeUnit.MILLISECONDS));

        assertFalse(completableFuture.isDone(), "future shouldn't be done yet");

        // run the runnable we captured earlier; the failure is rethrown so the underlying Future records it too
        assertThrows(IllegalStateException.class, () -> runnableArgumentCaptor.getValue().run());

        // verify is done now, the get will timeout if it wasn't completed
        assertTrue(completableFuture.isDone(), "future should be done now");
        assertTrue(completableFuture.isCompletedExceptionally(), "future have completed exceptionally");

        try {
            completableFuture.get(1, TimeUnit.MILLISECONDS);
            fail("Should have thrown an exception");
        } catch (InterruptedException | ExecutionException | TimeoutException e) {
            assertEquals(ExecutionException.class, e.getClass(), "Not expected exception type");
            assertEquals(IllegalStateException.class, e.getCause().getClass(), "Cause not the expected type");
        }
    }

    @Test
    void testScheduleWithCallable() throws Exception {
        AtomicBoolean hasRun = new AtomicBoolean(false);
        String expectedResult = "Test";

        ScheduledFuture mockSchedFuture = mock(ScheduledFuture.class);
        when(mockSchedFuture.getDelay(TimeUnit.SECONDS)).thenReturn(SCHED_FUTURE_DELAY);
        doReturn(mockSchedFuture).when(mockSchedExecSvc).schedule(any(Callable.class), eq(SCHEDULE_DELAY_MS), eq(TimeUnit.MILLISECONDS));

        // run the method under test
        ScheduledCompletableFuture<String> completableFuture = classUnderTest.schedule(() -> {
            hasRun.set(true);
            return expectedResult;
        }, SCHEDULE_DELAY_MS, TimeUnit.MILLISECONDS);

        // verify the delay is coming through
        assertEquals(SCHED_FUTURE_DELAY, completableFuture.getDelay(TimeUnit.SECONDS));

        // capture the Runnable
        ArgumentCaptor<Callable<String>> callableArgumentCaptor = ArgumentCaptor.forClass(Callable.class);
        verify(mockSchedExecSvc).schedule(callableArgumentCaptor.capture(), eq(SCHEDULE_DELAY_MS), eq(TimeUnit.MILLISECONDS));

        assertFalse(completableFuture.isDone(), "future shouldn't be done yet");
        assertFalse(hasRun.get(), "callable shouldn't be done yet");

        // run the Runnable we captured earlier
        callableArgumentCaptor.getValue().call();

        // verify everything is done now, the get will timeout if it wasn't completed
        assertTrue(completableFuture.isDone(), "future should be done now");
        assertFalse(completableFuture.isCancelled(), "shouldn't have canceled");
        assertFalse(completableFuture.isCompletedExceptionally(), "shouldn't complete exceptionally");
        assertEquals(expectedResult, completableFuture.get(1, TimeUnit.MILLISECONDS), "not the expected result");
        assertTrue(hasRun.get(), "runnable should be done now");
    }

    @Test
    void testScheduleWithCallableThatHasException() {
        ScheduledFuture mockSchedFuture = mock(ScheduledFuture.class);
        doReturn(mockSchedFuture).when(mockSchedExecSvc).schedule(any(Callable.class), eq(SCHEDULE_DELAY_MS), eq(TimeUnit.MILLISECONDS));

        // run the method under test
        ScheduledCompletableFuture<String> completableFuture = classUnderTest.schedule(() -> {
            throw new IllegalStateException("test");
        }, SCHEDULE_DELAY_MS, TimeUnit.MILLISECONDS);

        // capture the Runnable
        ArgumentCaptor<Callable<String>> callableArgumentCaptor = ArgumentCaptor.forClass(Callable.class);
        verify(mockSchedExecSvc).schedule(callableArgumentCaptor.capture(), eq(SCHEDULE_DELAY_MS), eq(TimeUnit.MILLISECONDS));

        assertFalse(completableFuture.isDone(), "future shouldn't be done yet");

        // run the runnable we captured earlier, which shouldn't throw any exceptions
        assertThrows(IllegalStateException.class, () -> {
            callableArgumentCaptor.getValue().call();
        });

        // verify is done now, the get will timeout if it wasn't completed
        assertTrue(completableFuture.isDone(), "future should be done now");
        assertTrue(completableFuture.isCompletedExceptionally(), "future have completed exceptionally");

        try {
            completableFuture.get(1, TimeUnit.MILLISECONDS);
            fail("Should have thrown an exception");
        } catch (InterruptedException | ExecutionException | TimeoutException e) {
            assertEquals(ExecutionException.class, e.getClass(), "Not expected exception type");
            assertEquals(IllegalStateException.class, e.getCause().getClass(), "Cause not the expected type");
        }
    }

    @Test
    void testScheduleWithRunnableThatThrowsError() {
        ScheduledFuture<?> mockSchedFuture = mock(ScheduledFuture.class);
        doReturn(mockSchedFuture).when(mockSchedExecSvc).schedule(any(Runnable.class), eq(SCHEDULE_DELAY_MS), eq(TimeUnit.MILLISECONDS));

        ScheduledCompletableFuture<Void> completableFuture = classUnderTest.schedule((Runnable) () -> {
            throw new AssertionError("test");
        }, SCHEDULE_DELAY_MS, TimeUnit.MILLISECONDS);

        ArgumentCaptor<Runnable> runnableArgumentCaptor = ArgumentCaptor.forClass(Runnable.class);
        verify(mockSchedExecSvc).schedule(runnableArgumentCaptor.capture(), eq(SCHEDULE_DELAY_MS), eq(TimeUnit.MILLISECONDS));

        assertThrows(AssertionError.class, () -> runnableArgumentCaptor.getValue().run());

        // an Error must still complete the future, otherwise callers would wait forever
        assertTrue(completableFuture.isCompletedExceptionally(), "future should have completed exceptionally");
        ExecutionException e = assertThrows(ExecutionException.class, () -> completableFuture.get(1, TimeUnit.MILLISECONDS));
        assertEquals(AssertionError.class, e.getCause().getClass(), "Cause not the expected type");
    }

    @Test
    void testScheduleAtFixedRateStaysIncompleteWhileRunsSucceed() {
        stubPeriodic(true);
        AtomicInteger runCount = new AtomicInteger();
        ScheduledCompletableFuture<?> completableFuture = classUnderTest.scheduleAtFixedRate(runCount::incrementAndGet,
                SCHEDULE_DELAY_MS, SCHEDULE_PERIOD_MS, TimeUnit.MILLISECONDS);
        Runnable periodicTask = capturePeriodic(true);

        periodicTask.run();
        periodicTask.run();

        assertEquals(2, runCount.get(), "runnable should have run twice");
        assertFalse(completableFuture.isDone(), "periodic future should never complete normally");
    }

    @Test
    void testScheduleAtFixedRateWithRunnableThatHasException() {
        stubPeriodic(true);
        ScheduledCompletableFuture<?> completableFuture = classUnderTest.scheduleAtFixedRate(() -> {
            throw new IllegalStateException("test");
        }, SCHEDULE_DELAY_MS, SCHEDULE_PERIOD_MS, TimeUnit.MILLISECONDS);
        Runnable periodicTask = capturePeriodic(true);

        // must rethrow so the executor suppresses further runs
        assertThrows(IllegalStateException.class, periodicTask::run);

        assertTrue(completableFuture.isCompletedExceptionally(), "future should have completed exceptionally");
        ExecutionException e = assertThrows(ExecutionException.class, () -> completableFuture.get(1, TimeUnit.MILLISECONDS));
        assertEquals(IllegalStateException.class, e.getCause().getClass(), "Cause not the expected type");
    }

    @Test
    void testScheduleWithFixedDelayStaysIncompleteWhileRunsSucceed() {
        stubPeriodic(false);
        AtomicInteger runCount = new AtomicInteger();
        ScheduledCompletableFuture<?> completableFuture = classUnderTest.scheduleWithFixedDelay(runCount::incrementAndGet,
                SCHEDULE_DELAY_MS, SCHEDULE_PERIOD_MS, TimeUnit.MILLISECONDS);
        Runnable periodicTask = capturePeriodic(false);

        periodicTask.run();
        periodicTask.run();

        assertEquals(2, runCount.get(), "runnable should have run twice");
        assertFalse(completableFuture.isDone(), "periodic future should never complete normally");
    }

    @Test
    void testScheduleWithFixedDelayWithRunnableThatHasException() {
        stubPeriodic(false);
        ScheduledCompletableFuture<?> completableFuture = classUnderTest.scheduleWithFixedDelay(() -> {
            throw new IllegalStateException("test");
        }, SCHEDULE_DELAY_MS, SCHEDULE_PERIOD_MS, TimeUnit.MILLISECONDS);
        Runnable periodicTask = capturePeriodic(false);

        assertThrows(IllegalStateException.class, periodicTask::run);

        assertTrue(completableFuture.isCompletedExceptionally(), "future should have completed exceptionally");
    }

    @Test
    void testCancelingPeriodicTaskCancelsUnderlyingFuture() {
        ScheduledFuture<?> mockSchedFuture = mock(ScheduledFuture.class);
        when(mockSchedFuture.cancel(true)).thenReturn(true);
        doReturn(mockSchedFuture).when(mockSchedExecSvc).scheduleAtFixedRate(any(Runnable.class),
                eq(SCHEDULE_DELAY_MS), eq(SCHEDULE_PERIOD_MS), eq(TimeUnit.MILLISECONDS));

        ScheduledCompletableFuture<?> completableFuture = classUnderTest.scheduleAtFixedRate(() -> { },
                SCHEDULE_DELAY_MS, SCHEDULE_PERIOD_MS, TimeUnit.MILLISECONDS);

        assertTrue(completableFuture.cancel(true), "cancel should succeed");
        verify(mockSchedFuture).cancel(true);
        assertTrue(completableFuture.isCancelled(), "future should be cancelled");
    }

    /**
     * Makes the mock executor return a ScheduledFuture from scheduleAtFixedRate (fixedRate=true) or
     * scheduleWithFixedDelay; by default it returns null, which ScheduledCompletableFuture rejects.
     */
    private void stubPeriodic(boolean fixedRate) {
        ScheduledFuture<?> mockSchedFuture = mock(ScheduledFuture.class);
        if (fixedRate) {
            doReturn(mockSchedFuture).when(mockSchedExecSvc).scheduleAtFixedRate(any(Runnable.class),
                    eq(SCHEDULE_DELAY_MS), eq(SCHEDULE_PERIOD_MS), eq(TimeUnit.MILLISECONDS));
        } else {
            doReturn(mockSchedFuture).when(mockSchedExecSvc).scheduleWithFixedDelay(any(Runnable.class),
                    eq(SCHEDULE_DELAY_MS), eq(SCHEDULE_PERIOD_MS), eq(TimeUnit.MILLISECONDS));
        }
    }

    /**
     * Captures the Runnable handed to scheduleAtFixedRate (fixedRate=true) or scheduleWithFixedDelay.
     */
    private Runnable capturePeriodic(boolean fixedRate) {
        ArgumentCaptor<Runnable> captor = ArgumentCaptor.forClass(Runnable.class);
        if (fixedRate) {
            verify(mockSchedExecSvc).scheduleAtFixedRate(captor.capture(), eq(SCHEDULE_DELAY_MS),
                    eq(SCHEDULE_PERIOD_MS), eq(TimeUnit.MILLISECONDS));
        } else {
            verify(mockSchedExecSvc).scheduleWithFixedDelay(captor.capture(), eq(SCHEDULE_DELAY_MS),
                    eq(SCHEDULE_PERIOD_MS), eq(TimeUnit.MILLISECONDS));
        }
        return captor.getValue();
    }
}
