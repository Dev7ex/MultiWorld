package com.dev7ex.multiworld.api.confirmation;

import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * @author Dev7ex
 * @since 17.12.2026
 */
class WorldConfirmationRequestTest {

    private CommandSender commandSender;

    @BeforeEach
    void setUp() {
        this.commandSender = mock(CommandSender.class);
    }

    @Test
    void testDefaultTimeout() {
        final WorldConfirmationRequest request = WorldConfirmationRequest.builder(this.commandSender)
                .key(new NamespacedKey("multiworld", "test"))
                .description("Test confirmation")
                .onConfirm(sender -> {})
                .build();

        assertEquals(Duration.ofSeconds(30), request.getTimeout());
    }

    @Test
    void testCustomTimeout() {
        final WorldConfirmationRequest request = WorldConfirmationRequest.builder(this.commandSender)
                .key(new NamespacedKey("multiworld", "test"))
                .description("Test confirmation")
                .timeout(Duration.ofSeconds(60))
                .onConfirm(sender -> {})
                .build();

        assertEquals(Duration.ofSeconds(60), request.getTimeout());
    }

    @Test
    void testZeroTimeout() {
        assertThrows(IllegalArgumentException.class, () -> WorldConfirmationRequest.builder(this.commandSender)
                .timeout(Duration.ZERO));
    }

    @Test
    void testNegativeTimeout() {
        assertThrows(IllegalArgumentException.class, () -> WorldConfirmationRequest.builder(this.commandSender)
                .timeout(Duration.ofSeconds(-1)));
    }

    @Test
    void testSender() {
        final WorldConfirmationRequest request = WorldConfirmationRequest.builder(this.commandSender)
                .key(new NamespacedKey("multiworld", "test"))
                .description("Test confirmation")
                .onConfirm(sender -> {})
                .build();

        assertSame(this.commandSender, request.getSender());
    }

    @Test
    void testConfirmCallback() {
        final Runnable callback = mock(Runnable.class);

        final WorldConfirmationRequest request = WorldConfirmationRequest.builder(this.commandSender)
                .key(new NamespacedKey("multiworld", "test"))
                .description("Test confirmation")
                .onConfirm(sender -> callback.run())
                .build();

        request.handleConfirm(this.commandSender);

        verify(callback, times(1)).run();
    }

}