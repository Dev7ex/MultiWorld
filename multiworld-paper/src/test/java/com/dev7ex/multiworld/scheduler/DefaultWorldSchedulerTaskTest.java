package com.dev7ex.multiworld.scheduler;

import com.dev7ex.multiworld.api.scheduler.WorldSchedulerTask.State;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class DefaultWorldSchedulerTaskTest {

    @Test
    void oneShotCompletesExactlyOnce() {
        final AtomicInteger runs = new AtomicInteger();
        final var task = new DefaultWorldSchedulerTask(runs::incrementAndGet, () -> {}, false);
        task.run();
        task.run();
        assertEquals(1, runs.get());
        assertEquals(State.COMPLETED, task.getState());
        assertNull(task.completion().join());
        assertFalse(task.cancel());
    }

    @Test
    void repeatingTaskCanBeCancelledBeforeBinding() {
        final AtomicInteger cancellations = new AtomicInteger();
        final AtomicInteger runs = new AtomicInteger();
        final var task = new DefaultWorldSchedulerTask(runs::incrementAndGet, () -> {}, true);
        task.run();
        task.run();
        assertEquals(State.SCHEDULED, task.getState());
        assertFalse(task.completion().isDone());
        assertTrue(task.cancel());
        task.bind(cancellations::incrementAndGet);
        task.run();
        assertEquals(2, runs.get());
        assertEquals(1, cancellations.get());
        assertTrue(task.isCancelled());
        assertTrue(task.completion().isCompletedExceptionally());
    }

    @Test
    void retirementCompletesOnceWithoutCancellingNativeRetiredTask() {
        final AtomicInteger retirements = new AtomicInteger();
        final AtomicInteger cancellations = new AtomicInteger();
        final var task = new DefaultWorldSchedulerTask(() -> fail("retired task ran"), retirements::incrementAndGet, true);
        task.bind(cancellations::incrementAndGet);
        task.retire();
        task.retire();
        task.run();
        assertEquals(1, retirements.get());
        assertEquals(0, cancellations.get());
        assertEquals(State.RETIRED, task.getState());
        assertTrue(task.completion().isCompletedExceptionally());
    }

    @Test
    void failedRepeatingTaskCancelsAndPropagatesError() {
        final AtomicInteger cancellations = new AtomicInteger();
        final var task = new DefaultWorldSchedulerTask(() -> { throw new IllegalStateException("test"); }, () -> {}, true);
        task.bind(cancellations::incrementAndGet);
        assertThrows(IllegalStateException.class, task::run);
        assertEquals(1, cancellations.get());
        assertEquals(State.FAILED, task.getState());
        assertFalse(task.isRunning());
        assertTrue(task.completion().isCompletedExceptionally());
    }

    @Test
    void cancellingCompletionViewDoesNotCancelTask() {
        final var task = new DefaultWorldSchedulerTask(() -> {}, () -> {}, false);
        assertTrue(task.completion().cancel(false));
        assertEquals(State.SCHEDULED, task.getState());
        task.run();
        assertEquals(State.COMPLETED, task.getState());
    }

}
