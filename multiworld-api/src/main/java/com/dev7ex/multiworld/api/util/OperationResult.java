package com.dev7ex.multiworld.api.util;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * @author Dev7ex
 * @since 16.12.2026
 */
public final class OperationResult<T, F> {

    private final T value;
    private final F failure;

    private OperationResult(@Nullable final T value, @Nullable final F failure) {
        this.value = value;
        this.failure = failure;
    }

    @NotNull
    public static <T, F> OperationResult<T, F> success(@NotNull final T value) {
        return new OperationResult<>(Objects.requireNonNull(value), null);
    }

    @NotNull
    public static <T, F> OperationResult<T, F> failure(@NotNull final F failure) {
        return new OperationResult<>(null, Objects.requireNonNull(failure));
    }

    @NotNull
    public T get() {
        if (this.isFailure()) {
            throw new NoSuchElementException("Operation failed: " + this.failure);
        }
        return this.value;
    }

    @NotNull
    public F getFailure() {
        if (this.isSuccess()) {
            throw new NoSuchElementException("Operation completed successfully");
        }
        return this.failure;
    }

    public boolean isSuccess() {
        return this.value != null;
    }

    public boolean isFailure() {
        return this.failure != null;
    }

    public void ifSuccess(@NotNull final Consumer<? super T> action) {
        Objects.requireNonNull(action);

        if (this.isSuccess()) {
            action.accept(this.value);
        }
    }

    public void ifFailure(@NotNull final Consumer<? super F> action) {
        Objects.requireNonNull(action);

        if (this.isFailure()) {
            action.accept(this.failure);
        }
    }

    public void ifSuccessOrElse(@NotNull final Consumer<? super T> successAction, @NotNull final Consumer<? super F> failureAction) {
        Objects.requireNonNull(successAction);
        Objects.requireNonNull(failureAction);

        if (this.isSuccess()) {
            successAction.accept(this.value);
        } else {
            failureAction.accept(this.failure);
        }
    }

    @NotNull
    public <R> OperationResult<R, F> map(@NotNull final Function<? super T, ? extends R> mapper) {
        Objects.requireNonNull(mapper);

        if (this.isFailure()) {
            return OperationResult.failure(this.failure);
        }
        return OperationResult.success(mapper.apply(this.value));
    }

    @NotNull
    public <R> OperationResult<R, F> flatMap(@NotNull final Function<? super T, ? extends OperationResult<R, F>> mapper) {
        Objects.requireNonNull(mapper);

        if (this.isFailure()) {
            return OperationResult.failure(this.failure);
        }
        return Objects.requireNonNull(mapper.apply(this.value));
    }

    @NotNull
    public <R> OperationResult<T, R> mapFailure(@NotNull final Function<? super F, ? extends R> mapper) {
        Objects.requireNonNull(mapper);

        if (this.isSuccess()) {
            return OperationResult.success(this.value);
        }
        return OperationResult.failure(mapper.apply(this.failure));
    }

    @Nullable
    public T orElse(@Nullable final T other) {
        return this.isSuccess() ? this.value : other;
    }

    @Nullable
    public T orElseGet(@NotNull final Supplier<? extends T> supplier) {
        Objects.requireNonNull(supplier);
        return this.isSuccess() ? this.value : supplier.get();
    }

    @NotNull
    public T orElseThrow() {
        return this.get();
    }

    @NotNull
    public <X extends Throwable> T orElseThrow(@NotNull final Function<? super F, ? extends X> exceptionFactory) throws X {
        Objects.requireNonNull(exceptionFactory);

        if (this.isFailure()) {
            throw exceptionFactory.apply(this.failure);
        }
        return this.value;
    }

    @NotNull
    public Optional<T> toOptional() {
        return Optional.ofNullable(this.value);
    }

    @Override
    public boolean equals(@Nullable final Object object) {
        if (this == object) {
            return true;
        }

        if (!(object instanceof final OperationResult<?, ?> result)) {
            return false;
        }
        return Objects.equals(this.value, result.value)
                && Objects.equals(this.failure, result.failure);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.value, this.failure);
    }

    @Override
    @NotNull
    public String toString() {
        return this.isSuccess()
                ? String.format("OperationResult.Success[%s]", this.value)
                : String.format("OperationResult.Failure[%s]", this.failure);
    }

}