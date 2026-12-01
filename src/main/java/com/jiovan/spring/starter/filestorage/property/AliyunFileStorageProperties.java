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

package com.jiovan.spring.starter.filestorage.property;


import java.io.Serializable;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import org.springframework.boot.convert.DurationUnit;
import com.aliyun.oss.model.Callback;
import com.aliyun.oss.model.CannedAccessControlList;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;


/**
 * Properties for aliyun-oss storage
 *
 * @author David Hsing
 */
@Getter
@Setter
@ToString
public class AliyunFileStorageProperties implements Serializable {
    /**
     * Indicates whether to automatically create bucket if not exists
     * <p>
     * Default is {@code true}
     */
    private Boolean autoCreateBucket = true;

    /**
     * The endpoint of OSS service
     * <p>
     * For example: {@code "https://oss-cn-beijing.aliyuncs.com"} or {@code "oss-cn-beijing.aliyuncs.com"}
     * <p>
     * Aliyun EOS (edge object storage) shares the same OSS API, use its unified endpoint
     * {@code "https://eos.aliyuncs.com"} instead, note that EOS only supports public access
     */
    private String endpoint;

    /**
     * The access key ID for authentication
     */
    private String accessKeyId;

    /**
     * The access key secret for authentication
     */
    private String accessKeySecret;

    /**
     * The region of the OSS service, only used by V4 signature
     * <p>
     * For example: "cn-beijing"
     * <p>
     * The client uses V1 signature by default, where the region is not needed because the
     * endpoint itself already contains it. It is not required for Aliyun EOS either, since EOS
     * is reached through the unified endpoint {@code "https://eos.aliyuncs.com"} and has no
     * region-specific endpoint
     */
    private String region;

    /**
     * The name of the bucket to store files
     * <p>
     * Optional. If not set, the bucket will not be created or configured automatically
     */
    private String bucket;

    /**
     * The domain of endpoint for accessing files
     * <p>
     * For example: {@code "https://cdn.example.com"}
     */
    private String domain;

    /**
     * The canned access control for accessing files
     * <p>
     * For example: "private", "public-read", "public-read-write"
     */
    private CannedAccessControlList accessControl;

    /**
     * The connection timeout
     * <p>
     * Default is 50 seconds
     */
    @DurationUnit(value = ChronoUnit.SECONDS)
    private Duration connectionTimeout = Duration.ofSeconds(50);

    /**
     * The socket timeout
     * <p>
     * Default is 50 seconds
     */
    @DurationUnit(value = ChronoUnit.SECONDS)
    private Duration socketTimeout = Duration.ofSeconds(50);

    /**
     * The maximum connections allowed
     * <p>
     * Default is 1000
     */
    private Integer maxConnections = 1000;

    /**
     * Indicates the protocol to access endpoint, using HTTPS or HTTP
     * <p>
     * Default is {@code true}
     */
    private Boolean sslEnabled = true;

    /**
     * The proxy host for OSS client
     */
    private String proxyHost;

    /**
     * The proxy port for OSS client
     */
    private Integer proxyPort;

    /**
     * The proxy username for OSS client
     */
    private String proxyUsername;

    /**
     * The proxy password for OSS client
     */
    private String proxyPassword;

    /**
     * The callback URL for upload completion notification
     */
    private String callbackUrl;

    /**
     * The callback host for upload completion notification
     */
    private String callbackHost;

    /**
     * The callback body for upload completion notification
     * <p>
     * For example: {@code "key=$(key)&etag=$(etag)"}
     */
    private String callbackBody;

    /**
     * The callback body type for upload completion notification
     */
    private Callback.CalbackBodyType callbackBodyType;
}
