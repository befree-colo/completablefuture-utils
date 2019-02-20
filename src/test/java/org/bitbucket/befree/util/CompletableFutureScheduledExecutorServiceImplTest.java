package org.bitbucket.befree.util;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CompletableFutureScheduledExecutorServiceImplTest {

    private static final long SCHEDULE_DELAY = 1L;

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
        doReturn(mockSchedFuture).when(mockSchedExecSvc).schedule(any(Runnable.class), eq(SCHEDULE_DELAY), eq(TimeUnit.MILLISECONDS));

        CompletableFuture<Void> completableFuture = classUnderTest.schedule(() -> hasRun.set(true), SCHEDULE_DELAY, TimeUnit.MILLISECONDS);

        // capture the Runnable
        ArgumentCaptor<Runnable> runnableArgumentCaptor = ArgumentCaptor.forClass(Runnable.class);
        verify(mockSchedExecSvc).schedule(runnableArgumentCaptor.capture(), eq(SCHEDULE_DELAY), eq(TimeUnit.MILLISECONDS));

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
    void testScheduleWithRunnableThatHasError() {
        ScheduledFuture mockSchedFuture = mock(ScheduledFuture.class);
        doReturn(mockSchedFuture).when(mockSchedExecSvc).schedule(any(Runnable.class), eq(SCHEDULE_DELAY), eq(TimeUnit.MILLISECONDS));

        CompletableFuture<Void> completableFuture = classUnderTest.schedule((Runnable) () -> {
            throw new IllegalStateException("test");
        }, SCHEDULE_DELAY, TimeUnit.MILLISECONDS);

        // capture the Runnable
        ArgumentCaptor<Runnable> runnableArgumentCaptor = ArgumentCaptor.forClass(Runnable.class);
        verify(mockSchedExecSvc).schedule(runnableArgumentCaptor.capture(), eq(SCHEDULE_DELAY), eq(TimeUnit.MILLISECONDS));

        assertFalse(completableFuture.isDone(), "future shouldn't be done yet");

        // run the runnable we captured earlier, which shouldn't throw any exceptions
        runnableArgumentCaptor.getValue().run();

        // verify is done now, the get will timeout if it wasn't completed
        assertTrue(completableFuture.isDone(), "future should be done now");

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
        doReturn(mockSchedFuture).when(mockSchedExecSvc).schedule(any(Callable.class), eq(SCHEDULE_DELAY), eq(TimeUnit.MILLISECONDS));

        CompletableFuture<String> completableFuture = classUnderTest.schedule(() -> {
            hasRun.set(true);
            return expectedResult;
        }, SCHEDULE_DELAY, TimeUnit.MILLISECONDS);

        // capture the Runnable
        ArgumentCaptor<Callable<String>> callableArgumentCaptor = ArgumentCaptor.forClass(Callable.class);
        verify(mockSchedExecSvc).schedule(callableArgumentCaptor.capture(), eq(SCHEDULE_DELAY), eq(TimeUnit.MILLISECONDS));

        assertFalse(completableFuture.isDone(), "future shouldn't be done yet");
        assertFalse(hasRun.get(), "callable shouldn't be done yet");

        // run the Runnable we captured earlier
        callableArgumentCaptor.getValue().call();

        // verify everything is done now, the get will timeout if it wasn't completed
        assertTrue(completableFuture.isDone(), "future should be done now");
        assertEquals(expectedResult, completableFuture.get(1, TimeUnit.MILLISECONDS), "not the expected result");
        assertTrue(hasRun.get(), "runnable should be done now");
    }

    @Test
    void testScheduleWithCallableThatHasError() {
        ScheduledFuture mockSchedFuture = mock(ScheduledFuture.class);
        doReturn(mockSchedFuture).when(mockSchedExecSvc).schedule(any(Callable.class), eq(SCHEDULE_DELAY), eq(TimeUnit.MILLISECONDS));

        CompletableFuture<String> completableFuture = classUnderTest.schedule(() -> {
            throw new IllegalStateException("test");
        }, SCHEDULE_DELAY, TimeUnit.MILLISECONDS);

        // capture the Runnable
        ArgumentCaptor<Callable<String>> callableArgumentCaptor = ArgumentCaptor.forClass(Callable.class);
        verify(mockSchedExecSvc).schedule(callableArgumentCaptor.capture(), eq(SCHEDULE_DELAY), eq(TimeUnit.MILLISECONDS));

        assertFalse(completableFuture.isDone(), "future shouldn't be done yet");

        // run the runnable we captured earlier, which shouldn't throw any exceptions
        assertThrows(IllegalStateException.class, () -> {
            callableArgumentCaptor.getValue().call();
        });

        // verify is done now, the get will timeout if it wasn't completed
        assertTrue(completableFuture.isDone(), "future should be done now");

        try {
            completableFuture.get(1, TimeUnit.MILLISECONDS);
            fail("Should have thrown an exception");
        } catch (InterruptedException | ExecutionException | TimeoutException e) {
            assertEquals(ExecutionException.class, e.getClass(), "Not expected exception type");
            assertEquals(IllegalStateException.class, e.getCause().getClass(), "Cause not the expected type");
        }
    }
}