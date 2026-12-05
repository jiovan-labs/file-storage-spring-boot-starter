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

package com.jiovan.spring.starter.filestorage.composer;


import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.function.Consumer;
import jakarta.annotation.Nonnull;
import jakarta.annotation.Nullable;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.FilenameUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import com.jiovan.plexus.common.toolkit.util.ObjectUtilsWraps;
import com.jiovan.spring.starter.filestorage.enumeration.FileStorageType;
import com.jiovan.spring.starter.filestorage.exception.FileStorageException;
import com.jiovan.spring.starter.filestorage.structure.Bucket;


/**
 * General file storage composer interface
 *
 * <p>Declares the common contract shared by all supported storage backends, including
 * existence checking, uploading, downloading, removing objects and resolving access URLs.
 * Each storage type supplies its own implementation, and the underlying vendor client can be
 * retrieved through {@link #getRawClient()} or {@link #getRawClientAs(Class)} when
 * storage-specific operations are required.</p>
 *
 * <p>Every operation comes in two flavors. The one without a {@link Bucket} always targets the
 * bucket configured for the current storage type, see {@link #getDefaultBucket()}, while the one
 * whose last parameter is a {@link Bucket} targets the given bucket. Because {@link Bucket} is a
 * dedicated type, the bucket can never be confused with the other string parameters, and a
 * {@code null} or blank bucket makes the operation fall back to the configured bucket:</p>
 *
 * <pre>
 *     composer.uploadObject(content, ".txt");                                 // configured bucket
 *     composer.uploadObject(content, ".txt", Bucket.of("demo-backup"));       // a given bucket
 * </pre>
 *
 * <p>Storage types without the concept of a bucket, such as the local file storage, accept the
 * parameter and ignore it.</p>
 *
 * @author David Hsing
 */
@SuppressWarnings("unused")
public interface FileStorageComposer {
    /**
     * Returns the bucket configured for the current storage type, which is used by every
     * operation invoked without a {@link Bucket}
     *
     * @return the configured bucket, or {@code null} if the storage type has no bucket concept
     */
    @Nullable
    default Bucket getDefaultBucket() {
        return null;
    }

    /**
     * Returns whether the configured bucket exists
     *
     * @return whether the configured bucket exists
     */
    default boolean existsBucket() {
        return existsBucket(null);
    }

    /**
     * Returns whether the given bucket exists
     *
     * @param bucket The target bucket, when {@code null} or blank the configured bucket will be used
     *
     * @return whether the given bucket exists
     */
    default boolean existsBucket(@Nullable Bucket bucket) {
        return false;
    }

    /**
     * Returns whether the object exists in the configured bucket
     *
     * @param objectKey The object key identifier
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     *
     * @return whether the object exists
     */
    default boolean existsObject(@Nullable String objectKey, @Nullable String pathPrefix) {
        return existsObject(objectKey, pathPrefix, null);
    }

    /**
     * Returns whether the object exists in the given bucket
     *
     * @param objectKey The object key identifier
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     * @param bucket The target bucket, when {@code null} or blank the configured bucket will be used
     *
     * @return whether the object exists
     */
    default boolean existsObject(@Nullable String objectKey, @Nullable String pathPrefix, @Nullable Bucket bucket) {
        return false;
    }

    /**
     * Returns an object key by uploading content to the configured bucket
     *
     * @param content The object bytes content
     * @param extension The file extension, will be lowercased
     *
     * @return an object key by uploading content
     */
    default String uploadObject(@Nullable byte[] content, @Nullable String extension) throws FileStorageException {
        return uploadObject(content, extension, (Bucket) null);
    }

    /**
     * Returns an object key by uploading content to the given bucket
     *
     * @param content The object bytes content
     * @param extension The file extension, will be lowercased
     * @param bucket The target bucket, when {@code null} or blank the configured bucket will be used
     *
     * @return an object key by uploading content
     */
    default String uploadObject(@Nullable byte[] content, @Nullable String extension, @Nullable Bucket bucket) throws FileStorageException {
        return uploadObject(content, extension, null, null, bucket);
    }

    /**
     * Returns an object key by uploading content to the configured bucket
     *
     * @param content The object bytes content
     * @param extension The file extension, will be lowercased
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     *
     * @return an object key by uploading content
     */
    default String uploadObject(@Nullable byte[] content, @Nullable String extension, @Nullable String pathPrefix) throws FileStorageException {
        return uploadObject(content, extension, pathPrefix, (Bucket) null);
    }

    /**
     * Returns an object key by uploading content to the given bucket
     *
     * @param content The object bytes content
     * @param extension The file extension, will be lowercased
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     * @param bucket The target bucket, when {@code null} or blank the configured bucket will be used
     *
     * @return an object key by uploading content
     */
    default String uploadObject(@Nullable byte[] content, @Nullable String extension, @Nullable String pathPrefix, @Nullable Bucket bucket) throws FileStorageException {
        return uploadObject(content, extension, pathPrefix, null, bucket);
    }

    /**
     * Returns an object key by uploading content to the configured bucket
     *
     * @param content The object bytes content
     * @param extension The file extension, will be lowercased
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     * @param metadataProvider The metadata provider for prepared put request, the source depends on the storage type, can be null
     *
     * @return an object key by uploading content
     */
    default String uploadObject(@Nullable byte[] content, @Nullable String extension, @Nullable String pathPrefix, @Nullable Consumer<Object> metadataProvider) throws FileStorageException {
        return uploadObject(content, extension, pathPrefix, metadataProvider, null);
    }

    /**
     * Returns an object key by uploading content to the given bucket
     *
     * @param content The object bytes content
     * @param extension The file extension, will be lowercased
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     * @param metadataProvider The metadata provider for prepared put request, the source depends on the storage type, can be null
     * @param bucket The target bucket, when {@code null} or blank the configured bucket will be used
     *
     * @return an object key by uploading content
     */
    default String uploadObject(@Nullable byte[] content, @Nullable String extension, @Nullable String pathPrefix, @Nullable Consumer<Object> metadataProvider, @Nullable Bucket bucket) throws FileStorageException {
        if (content == null) {
            return null;
        }
        try (ByteArrayInputStream stream = new ByteArrayInputStream(content)) {
            return uploadObject(stream, content.length, extension, pathPrefix, metadataProvider, bucket);
        } catch (Exception ex) {
            throw new FileStorageException(ex);
        }
    }

    /**
     * Returns an object key by uploading content to the configured bucket
     *
     * @param content The object file content
     *
     * @return an object key by uploading content
     */
    default String uploadObject(@Nullable File content) throws FileStorageException {
        return uploadObject(content, (Bucket) null);
    }

    /**
     * Returns an object key by uploading content to the given bucket
     *
     * @param content The object file content
     * @param bucket The target bucket, when {@code null} or blank the configured bucket will be used
     *
     * @return an object key by uploading content
     */
    default String uploadObject(@Nullable File content, @Nullable Bucket bucket) throws FileStorageException {
        return uploadObject(content, null, null, null, bucket);
    }

    /**
     * Returns an object key by uploading content to the configured bucket
     *
     * @param content The object file content
     * @param extension The file extension, will be lowercased, {@code null} means the same extension as the source file
     *
     * @return an object key by uploading content
     */
    default String uploadObject(@Nullable File content, @Nullable String extension) throws FileStorageException {
        return uploadObject(content, extension, (Bucket) null);
    }

    /**
     * Returns an object key by uploading content to the given bucket
     *
     * @param content The object file content
     * @param extension The file extension, will be lowercased, {@code null} means the same extension as the source file
     * @param bucket The target bucket, when {@code null} or blank the configured bucket will be used
     *
     * @return an object key by uploading content
     */
    default String uploadObject(@Nullable File content, @Nullable String extension, @Nullable Bucket bucket) throws FileStorageException {
        return uploadObject(content, extension, null, null, bucket);
    }

    /**
     * Returns an object key by uploading content to the configured bucket
     *
     * @param content The object file content
     * @param extension The file extension, will be lowercased, {@code null} means the same extension as the source file
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     *
     * @return an object key by uploading content
     */
    default String uploadObject(@Nullable File content, @Nullable String extension, @Nullable String pathPrefix) throws FileStorageException {
        return uploadObject(content, extension, pathPrefix, (Bucket) null);
    }

    /**
     * Returns an object key by uploading content to the given bucket
     *
     * @param content The object file content
     * @param extension The file extension, will be lowercased, {@code null} means the same extension as the source file
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     * @param bucket The target bucket, when {@code null} or blank the configured bucket will be used
     *
     * @return an object key by uploading content
     */
    default String uploadObject(@Nullable File content, @Nullable String extension, @Nullable String pathPrefix, @Nullable Bucket bucket) throws FileStorageException {
        return uploadObject(content, extension, pathPrefix, null, bucket);
    }

    /**
     * Returns an object key by uploading content to the configured bucket
     *
     * @param content The object file content
     * @param extension The file extension, will be lowercased, {@code null} means the same extension as the source file
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     * @param metadataProvider The metadata provider for prepared put request, the source depends on the storage type, can be null
     *
     * @return an object key by uploading content
     */
    default String uploadObject(@Nullable File content, @Nullable String extension, @Nullable String pathPrefix, @Nullable Consumer<Object> metadataProvider) throws FileStorageException {
        return uploadObject(content, extension, pathPrefix, metadataProvider, null);
    }

    /**
     * Returns an object key by uploading content to the given bucket
     *
     * @param content The object file content
     * @param extension The file extension, will be lowercased, {@code null} means the same extension as the source file
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     * @param metadataProvider The metadata provider for prepared put request, the source depends on the storage type, can be null
     * @param bucket The target bucket, when {@code null} or blank the configured bucket will be used
     *
     * @return an object key by uploading content
     */
    default String uploadObject(@Nullable File content, @Nullable String extension, @Nullable String pathPrefix, @Nullable Consumer<Object> metadataProvider, @Nullable Bucket bucket) throws FileStorageException {
        if (content == null) {
            return null;
        }
        try (FileInputStream stream = new FileInputStream(content)) {
            return uploadObject(stream, content.length(), ObjectUtils.getIfNull(extension, FilenameUtils.getExtension(content.getName())), pathPrefix, metadataProvider, bucket);
        } catch (Exception ex) {
            throw new FileStorageException(ex);
        }
    }

    /**
     * Returns an object key by uploading content to the configured bucket
     *
     * @param content The object string content, not the path of file
     * @param extension The file extension, will be lowercased
     *
     * @return an object key by uploading content
     */
    default String uploadObject(@Nullable String content, @Nullable String extension) throws FileStorageException {
        return uploadObject(content, extension, (Bucket) null);
    }

    /**
     * Returns an object key by uploading content to the given bucket
     *
     * @param content The object string content, not the path of file
     * @param extension The file extension, will be lowercased
     * @param bucket The target bucket, when {@code null} or blank the configured bucket will be used
     *
     * @return an object key by uploading content
     */
    default String uploadObject(@Nullable String content, @Nullable String extension, @Nullable Bucket bucket) throws FileStorageException {
        return uploadObject(content, extension, null, null, null, bucket);
    }

    /**
     * Returns an object key by uploading content to the configured bucket
     *
     * @param content The object string content, not the path of file
     * @param extension The file extension, will be lowercased
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     *
     * @return an object key by uploading content
     */
    default String uploadObject(@Nullable String content, @Nullable String extension, @Nullable String pathPrefix) throws FileStorageException {
        return uploadObject(content, extension, pathPrefix, (Bucket) null);
    }

    /**
     * Returns an object key by uploading content to the given bucket
     *
     * @param content The object string content, not the path of file
     * @param extension The file extension, will be lowercased
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     * @param bucket The target bucket, when {@code null} or blank the configured bucket will be used
     *
     * @return an object key by uploading content
     */
    default String uploadObject(@Nullable String content, @Nullable String extension, @Nullable String pathPrefix, @Nullable Bucket bucket) throws FileStorageException {
        return uploadObject(content, extension, pathPrefix, null, null, bucket);
    }

    /**
     * Returns an object key by uploading content to the configured bucket
     *
     * @param content The object string content, not the path of file
     * @param extension The file extension, will be lowercased
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     * @param metadataProvider The metadata provider for prepared put request, the source depends on the storage type, currently ignored
     *
     * @return an object key by uploading content
     */
    default String uploadObject(@Nullable String content, @Nullable String extension, @Nullable String pathPrefix, @Nullable Consumer<Object> metadataProvider) throws FileStorageException {
        return uploadObject(content, extension, pathPrefix, metadataProvider, (Bucket) null);
    }

    /**
     * Returns an object key by uploading content to the given bucket
     *
     * @param content The object string content, not the path of file
     * @param extension The file extension, will be lowercased
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     * @param metadataProvider The metadata provider for prepared put request, the source depends on the storage type, currently ignored
     * @param bucket The target bucket, when {@code null} or blank the configured bucket will be used
     *
     * @return an object key by uploading content
     */
    default String uploadObject(@Nullable String content, @Nullable String extension, @Nullable String pathPrefix, @Nullable Consumer<Object> metadataProvider, @Nullable Bucket bucket) throws FileStorageException {
        return uploadObject(content, extension, pathPrefix, metadataProvider, null, bucket);
    }

    /**
     * Returns an object key by uploading content to the configured bucket
     *
     * @param content The object string content, not the path of file
     * @param extension The file extension, will be lowercased
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     * @param metadataProvider The metadata provider for prepared put request, the source depends on the storage type, can be null
     * @param contentCharset The content charset, can be null
     *
     * @return an object key by uploading content
     */
    default String uploadObject(@Nullable String content, @Nullable String extension, @Nullable String pathPrefix, @Nullable Consumer<Object> metadataProvider, @Nullable Charset contentCharset) throws FileStorageException {
        return uploadObject(content, extension, pathPrefix, metadataProvider, contentCharset, null);
    }

    /**
     * Returns an object key by uploading content to the given bucket
     *
     * @param content The object string content, not the path of file
     * @param extension The file extension, will be lowercased
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     * @param metadataProvider The metadata provider for prepared put request, the source depends on the storage type, can be null
     * @param contentCharset The content charset, can be null
     * @param bucket The target bucket, when {@code null} or blank the configured bucket will be used
     *
     * @return an object key by uploading content
     */
    default String uploadObject(@Nullable String content, @Nullable String extension, @Nullable String pathPrefix, @Nullable Consumer<Object> metadataProvider, @Nullable Charset contentCharset, @Nullable Bucket bucket) throws FileStorageException {
        if (content == null) {
            return null;
        }
        Charset charsetAlias = ObjectUtils.getIfNull(contentCharset, StandardCharsets.UTF_8);
        byte[] contentBytes = content.getBytes(charsetAlias);
        try (ByteArrayInputStream stream = new ByteArrayInputStream(contentBytes)) {
            return uploadObject(stream, contentBytes.length, extension, pathPrefix, metadataProvider, bucket);
        } catch (Exception ex) {
            throw new FileStorageException(ex);
        }
    }

    /**
     * Returns an object key by uploading an input stream to the configured bucket
     *
     * @param content The object input stream content
     * @param contentLength The exact total length of the input stream
     * @param extension The file extension, will be lowercased
     *
     * @return an object key by uploading an input stream
     */
    default String uploadObject(@Nullable InputStream content, long contentLength, @Nullable String extension) throws FileStorageException {
        return uploadObject(content, contentLength, extension, (Bucket) null);
    }

    /**
     * Returns an object key by uploading an input stream to the given bucket
     *
     * @param content The object input stream content
     * @param contentLength The exact total length of the input stream
     * @param extension The file extension, will be lowercased
     * @param bucket The target bucket, when {@code null} or blank the configured bucket will be used
     *
     * @return an object key by uploading an input stream
     */
    default String uploadObject(@Nullable InputStream content, long contentLength, @Nullable String extension, @Nullable Bucket bucket) throws FileStorageException {
        return uploadObject(content, contentLength, extension, null, null, bucket);
    }

    /**
     * Returns an object key by uploading an input stream to the configured bucket
     *
     * @param content The object input stream content
     * @param contentLength The exact total length of the input stream
     * @param extension The file extension, will be lowercased
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     *
     * @return an object key by uploading an input stream
     */
    default String uploadObject(@Nullable InputStream content, long contentLength, @Nullable String extension, @Nullable String pathPrefix) throws FileStorageException {
        return uploadObject(content, contentLength, extension, pathPrefix, (Bucket) null);
    }

    /**
     * Returns an object key by uploading an input stream to the given bucket
     *
     * @param content The object input stream content
     * @param contentLength The exact total length of the input stream
     * @param extension The file extension, will be lowercased
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     * @param bucket The target bucket, when {@code null} or blank the configured bucket will be used
     *
     * @return an object key by uploading an input stream
     */
    default String uploadObject(@Nullable InputStream content, long contentLength, @Nullable String extension, @Nullable String pathPrefix, @Nullable Bucket bucket) throws FileStorageException {
        return uploadObject(content, contentLength, extension, pathPrefix, null, bucket);
    }

    /**
     * Returns an object key by uploading an input stream to the configured bucket
     *
     * @param content The object input stream content
     * @param contentLength The exact total length of the input stream
     * @param extension The file extension, will be lowercased
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     * @param metadataProvider The metadata provider for prepared put request, the source depends on the storage type, can be null
     *
     * @return an object key by uploading an input stream
     */
    default String uploadObject(@Nullable InputStream content, long contentLength, @Nullable String extension, @Nullable String pathPrefix, @Nullable Consumer<Object> metadataProvider) throws FileStorageException {
        return uploadObject(content, contentLength, extension, pathPrefix, metadataProvider, null);
    }

    /**
     * Returns an object key by uploading an input stream to the given bucket
     *
     * @param content The object input stream content
     * @param contentLength The exact total length of the input stream
     * @param extension The file extension, will be lowercased
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     * @param metadataProvider The metadata provider for prepared put request, the source depends on the storage type, can be null
     * @param bucket The target bucket, when {@code null} or blank the configured bucket will be used
     *
     * @return an object key by uploading an input stream
     */
    String uploadObject(@Nullable InputStream content, long contentLength, @Nullable String extension, @Nullable String pathPrefix, @Nullable Consumer<Object> metadataProvider, @Nullable Bucket bucket) throws FileStorageException;

    /**
     * Returns an input stream by downloading an object in the configured bucket
     *
     * @param objectKey The object key identifier
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     *
     * @return an input stream by downloading an object
     */
    default InputStream downloadObject(@Nullable String objectKey, @Nullable String pathPrefix) throws FileStorageException {
        return downloadObject(objectKey, pathPrefix, null);
    }

    /**
     * Returns an input stream by downloading an object in the given bucket
     *
     * @param objectKey The object key identifier
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     * @param bucket The target bucket, when {@code null} or blank the configured bucket will be used
     *
     * @return an input stream by downloading an object
     */
    InputStream downloadObject(@Nullable String objectKey, @Nullable String pathPrefix, @Nullable Bucket bucket) throws FileStorageException;

    /**
     * Downloads a storage object in the configured bucket to the given target file
     *
     * @param objectKey The object key identifier
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     * @param targetFile The target file to write to
     */
    default void downloadObjectTo(@Nullable String objectKey, @Nullable String pathPrefix, @Nullable String targetFile) throws FileStorageException {
        downloadObjectTo(objectKey, pathPrefix, targetFile, null);
    }

    /**
     * Downloads a storage object in the given bucket to the given target file
     *
     * @param objectKey The object key identifier
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     * @param targetFile The target file to write to
     * @param bucket The target bucket, when {@code null} or blank the configured bucket will be used
     */
    @SuppressWarnings("DataFlowIssue")
    default void downloadObjectTo(@Nullable String objectKey, @Nullable String pathPrefix, @Nullable String targetFile, @Nullable Bucket bucket) throws FileStorageException {
        if (StringUtils.isAnyBlank(objectKey, targetFile)) {
            return;
        }
        downloadObjectTo(objectKey, pathPrefix, new File(targetFile), bucket);
    }

    /**
     * Downloads a storage object in the configured bucket to the given target file
     *
     * @param objectKey The object key identifier
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     * @param targetFile The target file to write to
     */
    default void downloadObjectTo(@Nullable String objectKey, @Nullable String pathPrefix, @Nullable File targetFile) throws FileStorageException {
        downloadObjectTo(objectKey, pathPrefix, targetFile, null);
    }

    /**
     * Downloads a storage object in the given bucket to the given target file
     *
     * @param objectKey The object key identifier
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     * @param targetFile The target file to write to
     * @param bucket The target bucket, when {@code null} or blank the configured bucket will be used
     */
    default void downloadObjectTo(@Nullable String objectKey, @Nullable String pathPrefix, @Nullable File targetFile, @Nullable Bucket bucket) throws FileStorageException {
        if (StringUtils.isBlank(objectKey) || targetFile == null || !targetFile.isFile() || !targetFile.canWrite()) {
            return;
        }
        try (InputStream inputStream = downloadObject(objectKey, pathPrefix, bucket)) {
            FileUtils.copyInputStreamToFile(inputStream, targetFile);
        } catch (Exception ex) {
            throw (ex instanceof FileStorageException alias) ? alias : new FileStorageException(ex);
        }
    }

    /**
     * Removes an object in the configured bucket
     *
     * @param objectKey The object key identifier
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     */
    default void removeObject(@Nullable String objectKey, @Nullable String pathPrefix) throws FileStorageException {
        removeObject(objectKey, pathPrefix, null);
    }

    /**
     * Removes an object in the given bucket
     *
     * @param objectKey The object key identifier
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     * @param bucket The target bucket, when {@code null} or blank the configured bucket will be used
     */
    void removeObject(@Nullable String objectKey, @Nullable String pathPrefix, @Nullable Bucket bucket) throws FileStorageException;

    /**
     * Removes an object in the configured bucket quietly
     *
     * @param objectKey The object key identifier
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     */
    default void removeObjectQuietly(@Nullable String objectKey, @Nullable String pathPrefix) {
        removeObjectQuietly(objectKey, pathPrefix, null);
    }

    /**
     * Removes an object in the given bucket quietly
     *
     * @param objectKey The object key identifier
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     * @param bucket The target bucket, when {@code null} or blank the configured bucket will be used
     */
    default void removeObjectQuietly(@Nullable String objectKey, @Nullable String pathPrefix, @Nullable Bucket bucket) {
        if (StringUtils.isBlank(objectKey)) {
            return;
        }
        try {
            removeObject(objectKey, pathPrefix, bucket);
        } catch (Exception ignored) {
        }
    }

    /**
     * Removes objects in the configured bucket quietly
     *
     * <p>Every object is removed through {@link #removeObjectQuietly(String, String, Bucket)}, so a
     * failure of one object does not prevent the others from being removed.</p>
     *
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     * @param objectKeys The object key identifiers, nothing happens when all of them are blank
     */
    default void removeObjectsQuietly(@Nullable String pathPrefix, @Nullable String... objectKeys) {
        removeObjectsQuietly(null, pathPrefix, objectKeys);
    }

    /**
     * Removes objects in the given bucket quietly
     *
     * <p>Every object is removed through {@link #removeObjectQuietly(String, String, Bucket)}, so a
     * failure of one object does not prevent the others from being removed.</p>
     *
     * @param bucket The target bucket, when {@code null} or blank the configured bucket will be used
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     * @param objectKeys The object key identifiers, nothing happens when all of them are blank
     */
    default void removeObjectsQuietly(@Nullable Bucket bucket, @Nullable String pathPrefix, @Nullable String... objectKeys) {
        if (StringUtils.isAllBlank(objectKeys)) {
            return;
        }
        for (String objectKey : objectKeys) {
            removeObjectQuietly(objectKey, pathPrefix, bucket);
        }
    }

    /**
     * Returns the object access URL in the configured bucket
     *
     * @param objectKey The object key identifier
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     *
     * @return the object access URL
     */
    default String getObjectUrl(@Nullable String objectKey, @Nullable String pathPrefix) {
        return getObjectUrl(objectKey, pathPrefix, null, null);
    }

    /**
     * Returns the object access URL in the given bucket
     *
     * @param objectKey The object key identifier
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     * @param bucket The target bucket, when {@code null} or blank the configured bucket will be used
     *
     * @return the object access URL
     */
    default String getObjectUrl(@Nullable String objectKey, @Nullable String pathPrefix, @Nullable Bucket bucket) {
        return getObjectUrl(objectKey, pathPrefix, null, bucket);
    }

    /**
     * Returns the object access URL in the configured bucket
     *
     * @param objectKey The object key identifier
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     * @param expiration The expiration for the generated url, if {@code null}, the permanent url will be used
     *
     * @return the object access URL
     */
    default String getObjectUrl(@Nullable String objectKey, @Nullable String pathPrefix, @Nullable Duration expiration) {
        return getObjectUrl(objectKey, pathPrefix, expiration, null);
    }

    /**
     * Returns the object access URL in the given bucket
     *
     * @param objectKey The object key identifier
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     * @param expiration The expiration for the generated url, if {@code null}, the permanent url will be used
     * @param bucket The target bucket, when {@code null} or blank the configured bucket will be used
     *
     * @return the object access URL
     */
    String getObjectUrl(@Nullable String objectKey, @Nullable String pathPrefix, @Nullable Duration expiration, @Nullable Bucket bucket);

    /**
     * Returns the object access URL for external visits in the configured bucket
     *
     * @param objectKey The object key identifier
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     *
     * @return the object access URL for external visits
     */
    default String getExternalObjectUrl(@Nullable String objectKey, @Nullable String pathPrefix) {
        return getExternalObjectUrl(objectKey, pathPrefix, null, null);
    }

    /**
     * Returns the object access URL for external visits in the given bucket
     *
     * @param objectKey The object key identifier
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     * @param bucket The target bucket, when {@code null} or blank the configured bucket will be used
     *
     * @return the object access URL for external visits
     */
    default String getExternalObjectUrl(@Nullable String objectKey, @Nullable String pathPrefix, @Nullable Bucket bucket) {
        return getExternalObjectUrl(objectKey, pathPrefix, null, bucket);
    }

    /**
     * Returns the object access URL for external visits in the configured bucket
     *
     * @param objectKey The object key identifier
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     * @param expiration The expiration for the generated url, if {@code null}, the permanent url will be used
     *
     * @return the object access URL for external visits
     */
    default String getExternalObjectUrl(@Nullable String objectKey, @Nullable String pathPrefix, @Nullable Duration expiration) {
        return getExternalObjectUrl(objectKey, pathPrefix, expiration, null);
    }

    /**
     * Returns the object access URL for external visits in the given bucket
     * <p>
     * The url is meant to be visited by end users, so the public domain of the storage is used when
     * one is configured, otherwise it is identical to
     * {@link #getObjectUrl(String, String, Duration, Bucket)}
     *
     * @param objectKey The object key identifier
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     * @param expiration The expiration for the generated url, if {@code null}, the permanent url will be used
     * @param bucket The target bucket, when {@code null} or blank the configured bucket will be used
     *
     * @return the object access URL for external visits
     */
    default String getExternalObjectUrl(@Nullable String objectKey, @Nullable String pathPrefix, @Nullable Duration expiration, @Nullable Bucket bucket) {
        return getObjectUrl(objectKey, pathPrefix, expiration, bucket);
    }

    /**
     * Returns the raw storage client
     *
     * @return the raw storage client
     */
    default Object getRawClient() {
        return null;
    }

    /**
     * Returns the raw storage client as an expected type
     *
     * @param expectType The expected type of the raw storage client
     *
     * @return the raw storage client as an expected type
     */
    default <T> T getRawClientAs(@Nullable Class<T> expectType) {
        return ObjectUtilsWraps.castAs(getRawClient(), expectType);
    }

    /**
     * Returns the current storage type
     *
     * @return the current storage type
     */
    @Nonnull
    FileStorageType getStorageType();
}