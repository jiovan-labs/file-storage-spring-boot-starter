/*
 * Copyright (c) 2025 Jiovan Ltd. All rights reserved.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.jiovan.spring.starter.filestorage.structure;


import java.io.Serial;
import java.io.Serializable;
import jakarta.annotation.Nonnull;
import jakarta.annotation.Nullable;
import org.apache.commons.lang3.StringUtils;
import lombok.EqualsAndHashCode;
import lombok.Getter;


/**
 * The target bucket of a storage operation
 *
 * <p>Wraps the bucket name as a dedicated type so that it can never be confused with the
 * other string parameters of the composer, such as the file extension or the path prefix.
 * Every storage operation is overloaded with a {@link Bucket} as its last parameter, which
 * makes "operate on another bucket" explicit at the call site:</p>
 *
 * <pre>
 *     composer.uploadObject(content, ".txt", Bucket.of("demo-backup"));
 *     composer.getObjectUrl(objectKey, pathPrefix, Bucket.of("demo-backup"));
 * </pre>
 *
 * <p>A composer operation invoked without a {@code Bucket} always targets the bucket
 * configured for the current storage type, see {@code FileStorageComposer#getDefaultBucket()}.</p>
 *
 * @author David Hsing
 */
@Getter
@EqualsAndHashCode
@SuppressWarnings("unused")
public final class Bucket implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @Nonnull
    private final String name;

    private Bucket(@Nonnull String name) {
        this.name = name;
    }

    /**
     * Returns a bucket for the given name
     *
     * @param name The bucket name, must not be blank
     *
     * @return a bucket for the given name
     */
    @Nonnull
    public static Bucket of(@Nullable String name) {
        if (StringUtils.isBlank(name)) {
            throw new IllegalArgumentException("Bucket name is missing");
        }
        return new Bucket(name.trim());
    }

    /**
     * Returns a bucket for the given name, or {@code null} if the name is blank
     *
     * <p>Useful when the bucket is optional, because a {@code null} bucket makes the storage
     * operation fall back to the configured bucket:</p>
     *
     * <pre>
     *     composer.uploadObject(content, ".txt", Bucket.ofNullable(requestedBucket));
     * </pre>
     *
     * @param name The bucket name, can be null
     *
     * @return a bucket for the given name, or {@code null} if the name is blank
     */
    @Nullable
    public static Bucket ofNullable(@Nullable String name) {
        return StringUtils.isBlank(name) ? null : new Bucket(name.trim());
    }

    /**
     * Returns the bucket name
     *
     * @return the bucket name
     */
    @Override
    public String toString() {
        return name;
    }
}
