package com.dev7ex.multiworld.api;

import com.dev7ex.multiworld.api.storage.WorldStorageManager;
import com.dev7ex.multiworld.api.storage.WorldStorageProviderRegistry;
import org.bukkit.NamespacedKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * @author Dev7ex
 * @since 28.12.2026
 */
class MultiWorldApiTest {

    private MultiWorldApi multiWorldApi;

    @BeforeEach
    void setUp() {
        this.multiWorldApi = mock(MultiWorldApi.class, CALLS_REAL_METHODS);

        when(this.multiWorldApi.getName()).thenReturn("MultiWorld");
    }

    @Test
    void shouldCreateNamespacedKey() {
        final NamespacedKey key = this.multiWorldApi.createKey("world_group");

        assertEquals("multiworld", key.getNamespace());
        assertEquals("world_group", key.getKey());
    }

    @Test
    void shouldRejectInvalidNamespacedKey() {
        assertThrows(IllegalArgumentException.class,
                () -> this.multiWorldApi.createKey("invalid key"));
    }

    @Test
    void shouldReturnStorageProviderRegistry() {
        final WorldStorageManager storageManager = mock(WorldStorageManager.class);
        final WorldStorageProviderRegistry providerRegistry = mock(WorldStorageProviderRegistry.class);

        when(this.multiWorldApi.getStorageManager()).thenReturn(storageManager);
        when(storageManager.getProviderRegistry()).thenReturn(providerRegistry);

        assertSame(providerRegistry, this.multiWorldApi.getStorageProviderRegistry());

        verify(storageManager).getProviderRegistry();
    }

}