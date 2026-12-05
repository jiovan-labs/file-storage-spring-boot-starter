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
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import jakarta.annotation.Nonnull;
import jakarta.annotation.Nullable;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.ApplicationEventPublisherAware;
import com.jiovan.plexus.common.toolkit.constant.CharVariantConst;
import com.jiovan.plexus.common.toolkit.enumeration.InetProtocolType;
import com.jiovan.plexus.common.toolkit.identity.JdkUuidGenerator;
import com.jiovan.plexus.common.toolkit.util.DurationUtilsWraps;
import com.jiovan.plexus.common.toolkit.util.LocalDateWraps;
import com.jiovan.plexus.common.toolkit.util.StringUtilsWraps;
import com.jiovan.plexus.spring.toolkit.util.MinioConfigWraps;
import com.jiovan.plexus.spring.toolkit.util.UriUtilsWraps;
import com.jiovan.spring.starter.filestorage.composer.FileStorageComposer;
import com.jiovan.spring.starter.filestorage.enumeration.FileStorageType;
import com.jiovan.spring.starter.filestorage.event.FileStorageRemovedEvent;
import com.jiovan.spring.starter.filestorage.event.FileStorageUploadedEvent;
import com.jiovan.spring.starter.filestorage.exception.FileStorageException;
import com.jiovan.spring.starter.filestorage.property.MinioFileStorageProperties;
import com.jiovan.spring.starter.filestorage.structure.Bucket;
import com.jiovan.spring.starter.filestorage.util.FileObjectStorageUtils;
import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.Http;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.StatObjectArgs;
import lombok.RequiredArgsConstructor;
import lombok.Setter;


/**
 * File storage composer for minio
 *
 * @author David Hsing
 */
@RequiredArgsConstructor
@SuppressWarnings("unused")
public class MinioFileStorageComposer implements FileStorageComposer, ApplicationEventPublisherAware, InitializingBean, DisposableBean {
    private final MinioFileStorageProperties properties;
    private final boolean concatDate;
    private final boolean publishEvent;

    @Nullable
    private Bucket defaultBucket;
    private MinioClient minioClient;

    @Setter
    private ApplicationEventPublisher applicationEventPublisher;

    @Override
    public void afterPropertiesSet() throws Exception {
        defaultBucket = Bucket.ofNullable(properties.getBucket());
        minioClient = MinioConfigWraps.minioClient(properties);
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
            return minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build());
        } catch (Exception ignored) {
        }
        return false;
    }

    @Override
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
            StatObjectArgs objectArgs = StatObjectArgs.builder().bucket(bucketName).object(objectPath).build();
            minioClient.statObject(objectArgs);
            return true;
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
            Map<String, String> headers = new LinkedHashMap<>();
            if (metadataProvider != null) {
                metadataProvider.accept(headers);
            }
            PutObjectArgs objectArgs = PutObjectArgs.builder().bucket(bucketName).object(objectPath).stream(content, contentLength, -1L).headers(headers).build();
            minioClient.putObject(objectArgs);
            if (publishEvent) {
                applicationEventPublisher.publishEvent(new FileStorageUploadedEvent(objectKey, pathPrefix, FileStorageType.MINIO, Bucket.ofNullable(bucketName)));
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
            GetObjectArgs objectArgs = GetObjectArgs.builder().bucket(bucketName).object(objectPath).build();
            return minioClient.getObject(objectArgs);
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
            RemoveObjectArgs objectArgs = RemoveObjectArgs.builder().bucket(bucketName).object(objectPath).build();
            minioClient.removeObject(objectArgs);
            if (publishEvent) {
                applicationEventPublisher.publishEvent(new FileStorageRemovedEvent(objectKey, pathPrefix, FileStorageType.MINIO, Bucket.ofNullable(bucketName)));
            }
        } catch (Exception ex) {
            throw new FileStorageException(ex);
        }
    }

    @Override
    @SuppressWarnings("DataFlowIssue")
    public String getObjectUrl(@Nullable String objectKey, @Nullable String pathPrefix, @Nullable Duration expiration, @Nullable Bucket bucket) {
        String bucketName = FileObjectStorageUtils.resolveBucketName(bucket, getDefaultBucket());
        if (StringUtils.isAnyBlank(objectKey, bucketName)) {
            return null;
        }
        String objectPath = FileObjectStorageUtils.resolveObjectPath(objectKey, pathPrefix);
        if (StringUtils.isBlank(objectPath)) {
            return null;
        }
        if (BooleanUtils.isNotTrue(properties.getPresignUrl()) || DurationUtilsWraps.isNotPositive(expiration)) {
            return buildEndpointUrl(objectPath, bucketName);
        }
        try {
            GetPresignedObjectUrlArgs objectArgs = GetPresignedObjectUrlArgs.builder().bucket(bucketName).object(objectPath).method(Http.Method.GET).expiry(DurationUtilsWraps.toSecondsInteger(expiration)).build();
            return minioClient.getPresignedObjectUrl(objectArgs);
        } catch (Exception ignored) {
        }
        return null;
    }

    @Override
    public String getExternalObjectUrl(@Nullable String objectKey, @Nullable String pathPrefix, @Nullable Duration expiration, @Nullable Bucket bucket) {
        String url = getObjectUrl(objectKey, pathPrefix, expiration, bucket);
        boolean secureHttp = BooleanUtils.isTrue(properties.getSslEnabled());
        // the path of the domain is kept as a prefix, so the storage can be published under a sub
        // path of an existing site, e.g. https://files.example.com/files
        String domain = UriUtilsWraps.getDomain(properties.getDomain(), secureHttp);
        return UriUtilsWraps.replaceSchemaHostPortPath(url, domain);
    }

    @Override
    public Object getRawClient() {
        return minioClient;
    }

    @Nonnull
    @Override
    public FileStorageType getStorageType() {
        return FileStorageType.MINIO;
    }

    @Override
    public void destroy() {
        if (minioClient != null) {
            try {
                minioClient.close();
            } catch (Exception ignored) {
            }
        }
    }

    /**
     * Build the url of the given object on the endpoint, which is used for internal visits
     * <p>
     * No signature is appended, so the url is only accessible when the bucket allows anonymous
     * {@code s3:GetObject} access
     *
     * @param objectPath The object path
     * @param bucketName The bucket name
     *
     * @return The url of the given object on the endpoint
     */
    @Nullable
    private String buildEndpointUrl(@Nonnull String objectPath, @Nonnull String bucketName) {
        String endpoint = StringUtilsWraps.removeStartIgnoreCase(properties.getEndpoint(), InetProtocolType.HTTP.getValueWithDelimiter(), InetProtocolType.HTTPS.getValueWithDelimiter());
        if (!StringUtils.contains(endpoint, CharVariantConst.COLON)) {
            endpoint = StringUtils.join(endpoint, CharVariantConst.COLON, ObjectUtils.getIfNull(properties.getPort(), 9000));
        }
        return FileObjectStorageUtils.buildObjectUrl(FileStorageType.MINIO, objectPath, null, endpoint, bucketName, BooleanUtils.isTrue(properties.getSslEnabled()));
    }
}
