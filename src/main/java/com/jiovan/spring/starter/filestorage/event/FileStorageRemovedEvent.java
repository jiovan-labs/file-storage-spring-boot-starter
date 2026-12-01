/*
 * Copyright (c) 2016 Jiovan Ltd. All rights reserved.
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

package com.jiovan.spring.starter.filestorage.event;


import jakarta.annotation.Nonnull;
import jakarta.annotation.Nullable;
import org.springframework.context.ApplicationEvent;
import com.jiovan.plexus.common.toolkit.util.ObjectUtilsWraps;
import com.jiovan.spring.starter.filestorage.enumeration.FileStorageType;
import com.jiovan.spring.starter.filestorage.structure.Bucket;
import lombok.Getter;


/**
 * Event when storage object removed
 *
 * @author David Hsing
 */
@Getter
@SuppressWarnings("unused")
public class FileStorageRemovedEvent extends ApplicationEvent {
    private final String pathPrefix;
    private final FileStorageType storageType;

    @Nullable
    private final Bucket bucket;

    public FileStorageRemovedEvent(@Nonnull String objectKey, @Nullable String pathPrefix, @Nonnull FileStorageType storageType) {
        this(objectKey, pathPrefix, storageType, null);
    }

    /**
     * Creates a removal event with the bucket the object has been removed from
     *
     * @param objectKey The object key of the removed file
     * @param pathPrefix The prefix before the filename, usually the category or the owner, can be null
     * @param storageType The storage type of the removed file
     * @param bucket The bucket the object has been removed from, {@code null} means no bucket involved
     */
    public FileStorageRemovedEvent(@Nonnull String objectKey, @Nullable String pathPrefix, @Nonnull FileStorageType storageType, @Nullable Bucket bucket) {
        super(objectKey);
        this.pathPrefix = pathPrefix;
        this.storageType = storageType;
        this.bucket = bucket;
    }

    /**
     * Returns the object key carried as the source of this removal event
     *
     * @return the object key of the removed file
     */
    @Nonnull
    public String getObjectKey() {
        return ObjectUtilsWraps.castAsString(super.getSource());
    }
}
