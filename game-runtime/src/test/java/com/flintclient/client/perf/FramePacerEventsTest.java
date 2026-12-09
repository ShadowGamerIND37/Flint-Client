package com.flintclient.client.perf;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

/** Even frame pacing hands over the input that came in during its wait right after the wait (as Minecraft's own wait does). */
class FramePacerEventsTest {
	@Test
	void eventsArePolledOnceRightAfterAWait() {
		FramePacer.limit(0); // isolate this test from the previous frame-pacer test's cadence
		AtomicInteger polls = new AtomicInteger();
		AtomicLong polledAt = new AtomicLong();
		long start = System.nanoTime();
		// A CI worker can deschedule the test thread for longer than a 10 ms frame between calls. Retry late frames
		// until one genuinely waits; the assertion is about the event poll after that wait, not scheduler timing.
		for (int i = 0; i < 10 && polls.get() == 0; i++) {
			FramePacer.limit(10, () -> {
				polls.incrementAndGet();
				polledAt.set(System.nanoTime());
			});
		}
		long end = System.nanoTime();
		assertEquals(1, polls.get(), "one event poll after the wait");
		// At the end of the 100 ms wait, not before it; tolerate CI preemption after the poll callback.
		assertTrue(polledAt.get() - start > 50_000_000L, "polled " + (polledAt.get() - start) / 1e6 + " ms into the wait");
		assertTrue(end - polledAt.get() < 50_000_000L, "polled at the end of the wait");
	}

	@Test
	void noWaitNoExtraPoll() {
		AtomicInteger polls = new AtomicInteger();
		// Unlimited: Minecraft's flipFrame already polled; nothing waited, nothing to hand over.
		FramePacer.limit(0, polls::incrementAndGet);
		assertEquals(0, polls.get());
		// A late frame (longer than the cap's frame time): no wait, no poll.
		FramePacer.limit(1000);
		long t = System.nanoTime();
		while (System.nanoTime() - t < 5_000_000L) {
			Thread.onSpinWait();
		}
		FramePacer.limit(1000, polls::incrementAndGet);
		assertEquals(0, polls.get());
	}
}
