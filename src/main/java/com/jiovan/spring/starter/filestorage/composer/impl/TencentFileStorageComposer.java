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


import java.io.InputStream;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Date;
import java.util.function.Consumer;
import jakarta.annotation.Nonnull;
import jakarta.annotation.Nullable;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.ApplicationEventPublisherAware;
import com.qcloud.cos.COSClient;
import com.qcloud.cos.model.COSObject;
import com.qcloud.cos.model.ObjectMetadata;
import com.qcloud.cos.model.PutObjectRequest;
import com.jiovan.plexus.common.toolkit.identity.JdkUuidGenerator;
import com.jiovan.plexus.common.toolkit.util.DurationUtilsWraps;
import com.jiovan.plexus.common.toolkit.util.JdkDateWraps;
import com.jiovan.plexus.common.toolkit.util.LocalDateWraps;
import com.jiovan.spring.starter.filestorage.composer.FileStorageComposer;
import com.jiovan.spring.starter.filestorage.enumeration.FileStorageType;
import com.jiovan.spring.starter.filestorage.event.FileStorageRemovedEvent;
import com.jiovan.spring.starter.filestorage.event.FileStorageUploadedEvent;
import com.jiovan.spring.starter.filestorage.exception.FileStorageException;
import com.jiovan.spring.starter.filestorage.property.TencentFileStorageProperties;
import com.jiovan.spring.starter.filestorage.structure.Bucket;
import com.jiovan.spring.starter.filestorage.util.FileObjectStorageUtils;
import com.jiovan.spring.starter.filestorage.util.TencentCosConfigUtils;
import lombok.RequiredArgsConstructor;
import lombok.Setter;


/**
 * File storage composer for tencent-cos
 *
 * @author David Hsing
 */
@RequiredArgsConstructor
@SuppressWarnings("unused")
public class TencentFileStorageComposer implements FileStorageComposer, ApplicationEventPublisherAware, InitializingBean, DisposableBean {
    private final TencentFileStorageProperties properties;
    private final boolean concatDate;
    private final boolean publishEvent;

    @Nullable
    private Bucket defaultBucket;
    private COSClient cosClient;

    @Setter
    private ApplicationEventPublisher applicationEventPublisher;

    @Override
    public void afterPropertiesSet() throws Exception {
        defaultBucket = Bucket.ofNullable(properties.getBucket());
        cosClient = TencentCosConfigUtils.cosClient(properties);
    }

    @Nullable
    @Override
    public Bucket getDefaultBucket() {
        return defaultBucket;
    }

    @Override
    public boolean existsBucket(@Nullable Bucket bucket) {
        String bucketName = FileObjectStorageUtils.resolveBucketName(bucket, getDefaultBucket());
        if (StringUtils.isBlank(bucketName)) {
            return false;
        }
        try {
            return cosClient.doesBucketExist(bucketName);
        } catch (Exception ignored) {
        }
        return false;
    }

    @Override
    @SuppressWarnings("DuplicatedCode")
    public boolean existsObject(@Nullable String objectKey, @Nullable String pathPrefix, @Nullable Bucket bucket) {
        String bucketName = FileObjectStorageUtils.resolveBucketName(bucket, getDefaultBucket());
        if (StringUtils.isAnyBlank(objectKey, bucketName)) {
            return false;
        }
        String objectPath = FileObjectStorageUtils.resolveObjectPath(objectKey, pathPrefix);
        if (StringUtils.isBlank(objectPath)) {
            return false;
        }
        try {
            return cosClient.doesObjectExist(bucketName, objectPath);
        } catch (Exception ignored) {
        }
        return false;
    }

    @Override
    @SuppressWarnings("DuplicatedCode")
    public String uploadObject(@Nullable InputStream content, long contentLength, @Nullable String extension, @Nullable String pathPrefix, @Nullable Consumer<Object> metadataProvider, @Nullable Bucket bucket) throws FileStorageException {
        String bucketName = FileObjectStorageUtils.resolveBucketName(bucket, getDefaultBucket());
        if (content == null || StringUtils.isBlank(bucketName)) {
            return null;
        }
        String serialId = JdkUuidGenerator.getPopularId();
        LocalDate currentDate = LocalDateWraps.getCurrentDate();
        String objectKey = FileObjectStorageUtils.buildObjectKey(serialId, extension, concatDate, currentDate);
        String objectPath = FileObjectStorageUtils.buildObjectPath(serialId, extension, concatDate, currentDate, pathPrefix);
        try {
            ObjectMetadata objectMetadata = new ObjectMetadata();
            objectMetadata.setContentLength(contentLength);
            if (metadataProvider != null) {
                metadataProvider.accept(objectMetadata);
            }
            // Use objectPath instead of objectKey to avoid the problem of all objects are under the root bucket
            PutObjectRequest request = new PutObjectRequest(bucketName, objectPath, content, objectMetadata);
            cosClient.putObject(request);
            if (publishEvent) {
                applicationEventPublisher.publishEvent(new FileStorageUploadedEvent(objectKey, pathPrefix, FileStorageType.TENCENT, Bucket.ofNullable(bucketName)));
            }
            return objectKey;
        } catch (Exception ex) {
            throw new FileStorageException(ex);
        }
    }

    @Override
    public InputStream downloadObject(@Nullable String objectKey, @Nullable String pathPrefix, @Nullable Bucket bucket) throws FileStorageException {
        String bucketName = FileObjectStorageUtils.resolveBucketName(bucket, getDefaultBucket());
        if (StringUtils.isAnyBlank(objectKey, bucketName)) {
            return null;
        }
        String objectPath = FileObjectStorageUtils.resolveObjectPath(objectKey, pathPrefix);
        if (StringUtils.isBlank(objectPath)) {
            return null;
        }
        try {
            COSObject cosObject = cosClient.getObject(bucketName, objectPath);
            return cosObject.getObjectContent();
        } catch (Exception ex) {
            throw new FileStorageException(ex);
        }
    }

    @Override
    @SuppressWarnings("DataFlowIssue")
    public void removeObject(@Nullable String objectKey, @Nullable String pathPrefix, @Nullable Bucket bucket) throws FileStorageException {
        String bucketName = FileObjectStorageUtils.resolveBucketName(bucket, getDefaultBucket());
        if (StringUtils.isAnyBlank(objectKey, bucketName)) {
            return;
        }
        String objectPath = FileObjectStorageUtils.resolveObjectPath(objectKey, pathPrefix);
        if (StringUtils.isBlank(objectPath)) {
            return;
        }
        try {
            cosClient.deleteObject(bucketName, objectPath);
            if (publishEvent) {
                applicationEventPublisher.publishEvent(new FileStorageRemovedEvent(objectKey, pathPrefix, FileStorageType.TENCENT, Bucket.ofNullable(bucketName)));
            }
        } catch (Exception ex) {
            throw new FileStorageException(ex);
        }
    }

    @Override
    public String getObjectUrl(@Nullable String objectKey, @Nullable String pathPrefix, @Nullable Duration expiration, @Nullable Bucket bucket) {
        String bucketName = FileObjectStorageUtils.resolveBucketName(bucket, getDefaultBucket());
        if (StringUtils.isAnyBlank(objectKey, bucketName)) {
            return null;
        }
        String objectPath = FileObjectStorageUtils.resolveObjectPath(objectKey, pathPrefix);
        if (StringUtils.isBlank(objectPath)) {
            return null;
        }
        if (DurationUtilsWraps.isNotPositive(expiration)) {
            return FileObjectStorageUtils.buildObjectUrl(FileStorageType.TENCENT, objectPath, properties.getDomain(), properties.getEndpoint(), bucketName, BooleanUtils.isTrue(properties.getSslEnabled()));
        }
        Date expiryDate = JdkDateWraps.plusTemporal(JdkDateWraps.getCurrentDateTime(), expiration);
        try {
            return cosClient.generatePresignedUrl(bucketName, objectPath, expiryDate).toString();
        } catch (Exception ignored) {
        }
        return null;
    }

    @Override
    public Object getRawClient() {
        return cosClient;
    }

    @Nonnull
    @Override
    public FileStorageType getStorageType() {
        return FileStorageType.TENCENT;
    }

    @Override
    public void destroy() {
        if (cosClient != null) {
            try {
                cosClient.shutdown();
            } catch (Exception ignored) {
            }
        }
    }
}
