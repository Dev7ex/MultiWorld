package com.dev7ex.multiworld.api;

import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Provides static access to the currently registered {@link MultiWorldApi}.
 *
 * <p>Registration and unregistration are atomic. The provider holds at most
 * one API instance at a time.</p>
 *
 * <p>The lifecycle of the registered API is managed by the plugin implementation.
 * Registration does not by itself guarantee that the API or its services are
 * initialized.</p>
 *
 * @author Dev7ex
 * @since 20.12.2022
 */
public final class MultiWorldApiProvider {

    private static final AtomicReference<MultiWorldApi> API = new AtomicReference<>();

    private MultiWorldApiProvider() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * Registers the specified MultiWorld API instance.
     *
     * @param api the API instance to register
     * @throws NullPointerException  if the API instance is {@code null}
     * @throws IllegalStateException if an API instance is already registered
     */
    public static void register(@NotNull final MultiWorldApi api) {
        Objects.requireNonNull(api, "api");

        if (!MultiWorldApiProvider.API.compareAndSet(null, api)) {
            throw new IllegalStateException("MultiWorldApi is already registered");
        }
    }

    /**
     * Unregisters the currently registered API instance, if present.
     *
     * <p>This method is intended for use by the plugin lifecycle.</p>
     */
    public static void unregister() {
        MultiWorldApiProvider.API.set(null);
    }

    /**
     * Unregisters the API only if the specified instance is still registered.
     *
     * @param api the expected API instance
     * @return {@code true} if the specified instance was unregistered
     * @throws NullPointerException if the expected instance is {@code null}
     */
    public static boolean unregister(@NotNull final MultiWorldApi api) {
        return MultiWorldApiProvider.API.compareAndSet(Objects.requireNonNull(api, "api"), null);
    }

    /**
     * Returns the currently registered API instance.
     *
     * @return the registered API instance
     * @throws IllegalStateException if no API instance is registered
     */
    @NotNull
    public static MultiWorldApi getMultiWorldApi() {
        final MultiWorldApi api = MultiWorldApiProvider.API.get();

        if (api == null) {
            throw new IllegalStateException("MultiWorldApi is not registered");
        }

        return api;
    }

    /**
     * Tests whether an API instance is currently registered.
     *
     * <p>The registration state may change after this method returns.</p>
     *
     * @return {@code true} if an API instance is registered
     */
    public static boolean isRegistered() {
        return MultiWorldApiProvider.API.get() != null;
    }

}
