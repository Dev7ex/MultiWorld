package com.dev7ex.multiworld.api;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Isolated;

import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

/**
 * Tests the registration lifecycle and atomic access of {@link MultiWorldApiProvider}.
 *
 * @author Dev7ex
 * @since 28.12.2026
 */
@Isolated
class MultiWorldApiProviderTest {

    private MultiWorldApi api;

    @BeforeEach
    void setUp() {
        MultiWorldApiProvider.unregister();
        this.api = mock(MultiWorldApi.class);
    }

    @AfterEach
    void tearDown() {
        MultiWorldApiProvider.unregister();
    }

    @Test
    void shouldRegisterApi() {
        MultiWorldApiProvider.register(this.api);

        assertTrue(MultiWorldApiProvider.isRegistered());
        assertSame(this.api, MultiWorldApiProvider.getMultiWorldApi());
    }

    @Test
    void shouldRejectDuplicateRegistration() {
        MultiWorldApiProvider.register(this.api);

        assertThrows(IllegalStateException.class, () ->
                MultiWorldApiProvider.register(mock(MultiWorldApi.class)));

        assertSame(this.api, MultiWorldApiProvider.getMultiWorldApi());
    }

    @Test
    void shouldRejectNullRegistration() {
        assertThrows(NullPointerException.class, () ->
                MultiWorldApiProvider.register(null));

        assertFalse(MultiWorldApiProvider.isRegistered());
    }

    @Test
    void shouldThrowWhenApiIsNotRegistered() {
        assertFalse(MultiWorldApiProvider.isRegistered());
        assertThrows(IllegalStateException.class, MultiWorldApiProvider::getMultiWorldApi);
    }

    @Test
    void shouldUnregisterApi() {
        MultiWorldApiProvider.register(this.api);
        MultiWorldApiProvider.unregister();

        assertFalse(MultiWorldApiProvider.isRegistered());
        assertThrows(IllegalStateException.class, MultiWorldApiProvider::getMultiWorldApi);
    }

    @Test
    void shouldAllowUnregistrationWithoutRegisteredApi() {
        assertDoesNotThrow(() -> MultiWorldApiProvider.unregister());
        assertFalse(MultiWorldApiProvider.isRegistered());
    }

    @Test
    void shouldUnregisterMatchingInstance() {
        MultiWorldApiProvider.register(this.api);

        assertTrue(MultiWorldApiProvider.unregister(this.api));
        assertFalse(MultiWorldApiProvider.isRegistered());
        assertFalse(MultiWorldApiProvider.unregister(this.api));
    }

    @Test
    void shouldNotUnregisterDifferentInstance() {
        MultiWorldApiProvider.register(this.api);

        assertFalse(MultiWorldApiProvider.unregister(mock(MultiWorldApi.class)));
        assertSame(this.api, MultiWorldApiProvider.getMultiWorldApi());
    }

    @Test
    void shouldRejectNullUnregistration() {
        MultiWorldApiProvider.register(this.api);

        assertThrows(NullPointerException.class, () ->
                MultiWorldApiProvider.unregister(null));

        assertSame(this.api, MultiWorldApiProvider.getMultiWorldApi());
    }

    @Test
    void shouldAllowRegistrationAfterUnregistration() {
        final MultiWorldApi replacement = mock(MultiWorldApi.class);

        MultiWorldApiProvider.register(this.api);
        MultiWorldApiProvider.unregister(this.api);
        MultiWorldApiProvider.register(replacement);

        assertFalse(MultiWorldApiProvider.unregister(this.api));
        assertSame(replacement, MultiWorldApiProvider.getMultiWorldApi());
    }

    @Test
    void shouldAllowOnlyOneConcurrentRegistration() throws Exception {
        final MultiWorldApi otherApi = mock(MultiWorldApi.class);
        final CountDownLatch ready = new CountDownLatch(2);
        final CountDownLatch start = new CountDownLatch(1);
        final ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            final Future<Boolean> first = executor.submit(() ->
                    this.tryRegister(this.api, ready, start));

            final Future<Boolean> second = executor.submit(() ->
                    this.tryRegister(otherApi, ready, start));

            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();

            final boolean firstRegistered = first.get(5, TimeUnit.SECONDS);
            final boolean secondRegistered = second.get(5, TimeUnit.SECONDS);

            assertNotEquals(firstRegistered, secondRegistered);
            assertTrue(MultiWorldApiProvider.isRegistered());
            assertSame(firstRegistered ? this.api : otherApi,
                    MultiWorldApiProvider.getMultiWorldApi());

        } finally {
            start.countDown();
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));
        }
    }

    private boolean tryRegister(final MultiWorldApi candidate,
                                final CountDownLatch ready,
                                final CountDownLatch start) throws InterruptedException {
        ready.countDown();
        start.await();

        try {
            MultiWorldApiProvider.register(candidate);
            return true;

        } catch (final IllegalStateException exception) {
            return false;
        }
    }

}
