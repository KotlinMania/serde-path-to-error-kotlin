package io.github.kotlinmania.serdepathtoerror

import io.github.kotlinmania.serde.SerdeError
import io.github.kotlinmania.serde.SerdeResult
import io.github.kotlinmania.serdecore.StdError

/**
 * Original deserializer error together with the path at which it occurred.
 */
public class Error<out E>(
    public val path: Path,
    public val original: E,
) : StdError {
    override val source: StdError?
        get() = (original as? StdError)?.source

    /**
     * Consumes this wrapper and returns the original error.
     */
    public fun intoInner(): E = original

    /**
     * Returns a reference to the original error.
     */
    public fun inner(): E = original

    public fun toSerdeError(): SerdeError =
        SerdeError(toString(), original as? SerdeError)

    override fun toString(): String =
        if (!path.isOnlyUnknown()) {
            "$path: $original"
        } else {
            original.toString()
        }

    public companion object {
        public fun <E> new(path: Path, inner: E): Error<E> = Error(path, inner)
    }
}

/**
 * Flat-class result type for path-tracked serialization and deserialization.
 *
 * Conforms to the KotlinMania Swift Export architecture:
 * flat-class shape (rather than sealed subclasses) with explicit invariant
 * enforcement in [init], no unsafe casts, and full Swift bridge compatibility.
 */
public class PathResult<T, E> internal constructor(
    public val value: T?,
    public val error: Error<E>?,
    private val hasError: Boolean = error != null,
) {
    init {
        require(!hasError || error != null) {
            "PathResult failure must carry a non-null error"
        }
        require(hasError || error == null) {
            "PathResult success must carry a null error (got error=$error)"
        }
    }

    public companion object {
        public fun <T, E> ok(value: T): PathResult<T, E> = PathResult(value, null, hasError = false)

        public fun <T, E> err(error: Error<E>): PathResult<T, E> = PathResult(null, error, hasError = true)
    }

    @Suppress("UNCHECKED_CAST")
    public fun getOrThrow(): T =
        if (!hasError) {
            value as T
        } else {
            val err = error!!
            val orig = err.original
            if (orig is Throwable) {
                throw orig
            } else {
                err.toSerdeError().raise()
            }
        }

    public fun getOrNull(): T? = if (!hasError) value else null

    public fun unwrapErr(): Error<E> =
        if (hasError) {
            error!!
        } else {
            error("called unwrapErr on successful PathResult with value: $value")
        }

    public fun isSuccess(): Boolean = !hasError

    public fun isFailure(): Boolean = hasError

    @Suppress("UNCHECKED_CAST")
    public fun toSerdeResult(): SerdeResult<T> =
        if (!hasError) {
            SerdeResult.success(value as T)
        } else {
            SerdeResult.failure(error!!.toSerdeError())
        }

    override fun toString(): String =
        if (!hasError) {
            "PathResult.Success($value)"
        } else {
            "PathResult.Failure($error)"
        }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PathResult<*, *>) return false
        return hasError == other.hasError && value == other.value && error == other.error
    }

    override fun hashCode(): Int {
        var result = hasError.hashCode()
        result = 31 * result + (value?.hashCode() ?: 0)
        result = 31 * result + (error?.hashCode() ?: 0)
        return result
    }
}
