package com.dev7ex.multiworld.api.confirmation;

import net.kyori.adventure.text.Component;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * @author Dev7ex
 * @since 17.12.2026
 */
public interface WorldConfirmationRequest {

    Duration DEFAULT_TIMEOUT = Duration.ofSeconds(30);

    @NotNull
    NamespacedKey getKey();

    @NotNull
    CommandSender getSender();

    @NotNull
    Component getDescription();

    @NotNull
    default Duration getTimeout() {
        return DEFAULT_TIMEOUT;
    }

    void handleConfirm(@NotNull final CommandSender sender);

    default void handleDeny(@NotNull final CommandSender sender) {
    }

    default void handleTimeout(@NotNull final CommandSender sender) {
    }

    @NotNull
    static Builder builder(@NotNull final CommandSender sender) {
        return new Builder(sender);
    }

    final class Builder {

        private final CommandSender sender;

        private NamespacedKey key;
        private Component description;
        private Duration timeout = DEFAULT_TIMEOUT;

        private Consumer<CommandSender> onConfirm;
        private Consumer<CommandSender> onDeny = sender -> {};
        private Consumer<CommandSender> onTimeout = sender -> {};

        private Builder(@NotNull final CommandSender sender) {
            this.sender = Objects.requireNonNull(sender, "sender");
        }

        @NotNull
        public Builder key(@NotNull final NamespacedKey key) {
            this.key = Objects.requireNonNull(key, "key");
            return this;
        }

        @NotNull
        public Builder description(@NotNull final Component description) {
            this.description = Objects.requireNonNull(description, "description");
            return this;
        }

        @NotNull
        public Builder description(@NotNull final String description) {
            return this.description(Component.text(description));
        }

        @NotNull
        public Builder timeout(@NotNull final Duration timeout) {
            Objects.requireNonNull(timeout, "timeout");

            if (timeout.isNegative() || timeout.isZero()) {
                throw new IllegalArgumentException("Timeout must be positive");
            }
            this.timeout = timeout;
            return this;
        }

        @NotNull
        public Builder onConfirm(@NotNull final Consumer<CommandSender> action) {
            this.onConfirm = Objects.requireNonNull(action, "action");
            return this;
        }

        @NotNull
        public Builder onDeny(@NotNull final Consumer<CommandSender> action) {
            this.onDeny = Objects.requireNonNull(action, "action");
            return this;
        }

        @NotNull
        public Builder onTimeout(@NotNull final Consumer<CommandSender> action) {
            this.onTimeout = Objects.requireNonNull(action, "action");
            return this;
        }

        @NotNull
        public WorldConfirmationRequest build() {
            final NamespacedKey key = Objects.requireNonNull(this.key, "key");
            final CommandSender sender = this.sender;
            final Component description = Objects.requireNonNull(this.description, "description");
            final Duration timeout = this.timeout;

            final Consumer<CommandSender> onConfirm = Objects.requireNonNull(this.onConfirm, "onConfirm");
            final Consumer<CommandSender> onDeny = this.onDeny;
            final Consumer<CommandSender> onTimeout = this.onTimeout;

            return new WorldConfirmationRequest() {

                @Override
                @NotNull
                public NamespacedKey getKey() {
                    return key;
                }

                @Override
                @NotNull
                public CommandSender getSender() {
                    return sender;
                }

                @Override
                @NotNull
                public Component getDescription() {
                    return description;
                }

                @Override
                @NotNull
                public Duration getTimeout() {
                    return timeout;
                }

                @Override
                public void handleConfirm(@NotNull final CommandSender sender) {
                    onConfirm.accept(sender);
                }

                @Override
                public void handleDeny(@NotNull final CommandSender sender) {
                    onDeny.accept(sender);
                }

                @Override
                public void handleTimeout(@NotNull final CommandSender sender) {
                    onTimeout.accept(sender);
                }

            };
        }

    }

}