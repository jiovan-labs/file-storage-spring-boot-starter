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

package com.jiovan.spring.starter.filestorage.composer.impl;


import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.LocalDate;
import java.util.function.Consumer;
import jakarta.annotation.Nonnull;
import jakarta.annotation.Nullable;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.ApplicationEventPublisherAware;
import com.jiovan.plexus.common.toolkit.constant.CharVariantConst;
import com.jiovan.plexus.common.toolkit.identity.JdkUuidGenerator;
import com.jiovan.plexus.common.toolkit.util.FileUtilsWraps;
import com.jiovan.plexus.common.toolkit.util.LocalDateWraps;
import com.jiovan.plexus.common.toolkit.util.StringUtilsWraps;
import com.jiovan.spring.starter.filestorage.composer.FileStorageComposer;
import com.jiovan.spring.starter.filestorage.enumeration.FileStorageType;
import com.jiovan.spring.starter.filestorage.event.FileStorageRemovedEvent;
import com.jiovan.spring.starter.filestorage.event.FileStorageUploadedEvent;
import com.jiovan.spring.starter.filestorage.exception.FileStorageException;
import com.jiovan.spring.starter.filestorage.property.LocalFileStorageProperties;
import com.jiovan.spring.starter.filestorage.structure.Bucket;
import com.jiovan.spring.starter.filestorage.util.FileObjectStorageUtils;
import lombok.RequiredArgsConstructor;
import lombok.Setter;


/**
 * File storage composer for local file
 *
 * <p>Local file storage has no concept of a bucket, so the {@link Bucket} parameter of every
 * operation only exists to satisfy the common {@link FileStorageComposer} contract and is
 * ignored on purpose: an object is always resolved against the entry path of the properties,
 * whichever bucket is given.</p>
 *
 * <p>Therefore {@code getDefaultBucket()} is {@code null} and {@code existsBucket(...)} is
 * always {@code false}, which keeps the "no bucket" semantics visible to the caller instead of
 * pretending that a bucket exists. Events published by this composer carry no bucket either.</p>
 *
 * <p>If separated namespaces are really needed, configure a different entry path and register
 * another instance rather than passing a bucket.</p>
 *
 * @author David Hsing
 */
@RequiredArgsConstructor
@SuppressWarnings("unused")
public class LocalFileStorageComposer implements FileStorageComposer, ApplicationEventPublisherAware, InitializingBean {
    private final LocalFileStorageProperties properties;
    private final boolean concatDate;
    private final boolean publishEvent;

    @Setter
    private ApplicationEventPublisher applicationEventPublisher;

    @Override
    public void afterPropertiesSet() throws Exception {
        if (StringUtils.isBlank(properties.getEntryPath())) {
            throw new FileStorageException("Locale file storage endpoint is missing");
        }
        if (!FileUtilsWraps.exists(properties.getEntryPath())) {
            try {
                Files.createDirectories(Paths.get(properties.getEntryPath()).normalize());
            } catch (Exception ex) {
                throw new FileStorageException("Locale file storage endpoint is invalid", ex);
            }
        }
    }

    @Override
    public boolean existsObject(@Nullable String objectKey, @Nullable String pathPrefix, @Nullable Bucket bucket) {
        String objectPath = FileObjectStorageUtils.resolveObjectPath(objectKey, pathPrefix);
        if (StringUtils.isBlank(objectPath)) {
            return false;
        }
        try {
            File file = Paths.get(properties.getEntryPath(), objectPath).normalize().toFile();
            return file.exists() && file.isFile();
        } catch (Exception ignored) {
        }
        return false;
    }

    @Override
    public String uploadObject(@Nullable InputStream content, long contentLength, @Nullable String extension, @Nullable String pathPrefix, @Nullable Consumer<Object> metadataProvider, @Nullable Bucket bucket) throws FileStorageException {
        if (content == null) {
            return null;
        }
        String serialId = JdkUuidGenerator.getPopularId();
        LocalDate currentDate = LocalDateWraps.getCurrentDate();
        String objectKey = FileObjectStorageUtils.buildObjectKey(serialId, extension, concatDate, currentDate);
        String objectPath = FileObjectStorageUtils.buildObjectPath(serialId, extension, concatDate, currentDate, pathPrefix);
        try {
            Path target = Paths.get(properties.getEntryPath(), objectPath).normalize();
            FileUtils.forceMkdirParent(target.toFile());
            Files.copy(content, target, StandardCopyOption.REPLACE_EXISTING);
            if (publishEvent) {
                applicationEventPublisher.publishEvent(new FileStorageUploadedEvent(objectKey, pathPrefix, FileStorageType.LOCAL));
            }
            return objectKey;
        } catch (Exception ex) {
            throw new FileStorageException(ex);
        }
    }

    @Override
    public InputStream downloadObject(@Nullable String objectKey, @Nullable String pathPrefix, @Nullable Bucket bucket) throws FileStorageException {
        String objectPath = FileObjectStorageUtils.resolveObjectPath(objectKey, pathPrefix);
        if (StringUtils.isBlank(objectPath)) {
            return null;
        }
        try {
            Path fullPath = Paths.get(properties.getEntryPath(), objectPath).normalize();
            return Files.newInputStream(fullPath);
        } catch (Exception ex) {
            throw new FileStorageException(ex);
        }
    }

    @Override
    @SuppressWarnings("DataFlowIssue")
    public void removeObject(@Nullable String objectKey, @Nullable String pathPrefix, @Nullable Bucket bucket) throws FileStorageException {
        String objectPath = FileObjectStorageUtils.resolveObjectPath(objectKey, pathPrefix);
        if (StringUtils.isBlank(objectPath)) {
            return;
        }
        try {
            Path fullPath = Paths.get(properties.getEntryPath(), objectPath).normalize();
            Files.deleteIfExists(fullPath);
            if (publishEvent) {
                applicationEventPublisher.publishEvent(new FileStorageRemovedEvent(objectKey, pathPrefix, FileStorageType.LOCAL));
            }
        } catch (Exception ex) {
            throw new FileStorageException(ex);
        }
    }

    @Override
    public String getObjectUrl(@Nullable String objectKey, @Nullable String pathPrefix, @Nullable Duration expiration, @Nullable Bucket bucket) {
        String objectPath = FileObjectStorageUtils.resolveObjectPath(objectKey, pathPrefix);
        if (StringUtils.isBlank(objectPath)) {
            return null;
        }
        return StringUtilsWraps.joinOnce(CharVariantConst.SLASH, properties.getDomain(), objectPath);
    }

    @Nonnull
    @Override
    public FileStorageType getStorageType() {
        return FileStorageType.LOCAL;
    }
}
