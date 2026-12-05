[English](README.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md)

# File Storage Spring Boot Starter

Spring Boot application integrates file-storage, support various storage engines.

## Quickstart

- Import dependencies

```xml
    <dependency>
        <groupId>com.jiovan.spring.starter</groupId>
        <artifactId>file-storage-spring-boot-starter</artifactId>
        <version>LATEST</version>
    </dependency>
```

> By default, this starter will auto take effect, you can turn it off by `jiovan.file-storage.enabled = false`

- Configure Spring Boot `application.yml` with prefix `jiovan.file-storage`

```yml
jiovan:
    file-storage:
        concat-date: true
        storage-type: 'minio'
        local:
            entry-path: '/path/to/your/storage'
            domain: 'http://localhost:8090'
        minio:
            endpoint: 'localhost'
            port: 9000
            access-key: 'minio'
            secret-key: 'minio123'
            bucket: 'demo-bucket'
            access-control: 'public-read'
        aliyun:
            endpoint: 'https://oss-cn-beijing.aliyuncs.com'
            access-key: 'your-access-key'
            secret-key: 'your-secret-key'
            region: 'cn-beijing'
            bucket: 'demo-bucket'
            access-control: 'public-read'
        tencent:
            endpoint: 'https://cos.ap-beijing.myqcloud.com'
            secret-id: 'your-secret-id'
            secret-key: 'your-secret-key'
            region: 'ap-beijing'
            bucket: 'demo-bucket'
            access-control: 'public-read'
```

> About Aliyun OSS / EOS:
>
> - `endpoint`: OSS uses a region-specific endpoint, for example `https://oss-cn-beijing.aliyuncs.com`
> - EOS (edge object storage) shares the same OSS API, but only exposes the unified endpoint `https://eos.aliyuncs.com`, which supports public access only and has no internal endpoint
> - `region`: optional for OSS, because the client uses V1 signature by default and the endpoint already contains the region, it is only used by V4 signature, and it is not needed at all for EOS

- Then, in your code, you can use `FileStorageComposer` to store and retrieve files

```java
@Service
public class DemoService {
    @Autowired
    private FileStorageComposer storageComposer;

    public void demoMethod() {
        // Uploads a file, or a pure text, or a byte array, or an input stream
        storageComposer.uploadObject();

        // Checks if exist an object
        storageComposer.existsObject(objectKey, pathPrefix);

        // Downloads an object as an input stream
        storageComposer.downloadObject(objectKey, pathPrefix);

        // Downloads an object as a file
        storageComposer.downloadObjectTo(objectKey, pathPrefix, targetFile);

        // Removes an object
        storageComposer.removeObject(objectKey, pathPrefix);

        // Gets the object URL
        storageComposer.getObjectUrl(objectKey, pathPrefix);
        storageComposer.getObjectUrl(objectKey, pathPrefix, expiration);

        // Gets the object URL for external visits
        storageComposer.getExternalObjectUrl(objectKey, pathPrefix, expiration);

        // Gets the raw client for advanced usage
        storageComposer.getRawClient();
        storageComposer.getRawClientAs(expectType);
    }
}
```

## Internal and External URL

`FileStorageComposer` provides two ways to resolve an object URL:

| Method | Audience | Address used |
| --- | --- | --- |
| `getObjectUrl(...)` | Server side, internal network | configured `endpoint` |
| `getExternalObjectUrl(...)` | End users, browsers, apps | configured `domain` when present |

For Aliyun OSS / EOS, Tencent COS and local storage the public and the internal address are the same,
so `getExternalObjectUrl` is a `default` method that simply returns `getObjectUrl`. Only MinIO
overrides it, because MinIO may be published behind a reverse proxy with another domain.

### MinIO

Two properties decide the result:

```yml
jiovan:
    file-storage:
        minio:
            endpoint: 'localhost'
            port: 9000
            # the address published to end users, usually the reverse proxy in front of MinIO,
            # a path suffix is allowed and becomes the prefix of every external url
            domain: 'https://files.example.com/files'
            # whether the url is presigned, default is true
            presign-url: true
```

| `domain` | `presign-url` | `expiration` | `getExternalObjectUrl` |
| --- | --- | --- | --- |
| blank | any | any | identical to `getObjectUrl` |
| set | `true` | set | presigned on `endpoint`, then the domain is applied, path prefix included |
| set | `true` | blank | unsigned permanent URL on `domain` |
| set | `false` | ignored | unsigned permanent URL on `domain` |

`getObjectUrl` is never rewritten to `domain`, it always points to `endpoint`, so internal callers
keep working even when the public domain is only reachable from the outside.

### Publishing under a sub path

The path of `domain` is kept and prepended to the object path, so the storage can be published
under a sub path of a site that an existing nginx already serves, without a second server:

```
domain  https://files.example.com/files
object  /demo-bucket/a/b.jpg
result  https://files.example.com/files/demo-bucket/a/b.jpg
```

The proxy only has to strip that prefix back off, and a presigned query keeps working because MinIO
still receives the original object path:

```nginx
location /files/ {
    proxy_pass http://127.0.0.1:9000/;        # the trailing slash strips /files
    proxy_set_header Host 127.0.0.1:9000;     # must equal minio.endpoint:port exactly
    proxy_buffering off;
}
```

This is the only reason to give `domain` a path: it turns the whole storage into one `location`
block that can sit next to the existing ones in an already configured `server { }`.

> A presigned URL is signed against the `host` that MinIO receives, which here is the internal
> `endpoint`, so the reverse proxy must pin that host back as well.
>
> - The `Host` value must match `minio.endpoint` plus `minio.port` byte for byte, including the
>   port, so changing the endpoint requires changing the proxy as well
> - Path style requests are required, keep `virtual-style-enabled` disabled; the only path segment
>   the proxy may touch is the stripped prefix of `domain`, never rewrite the object path itself
> - Do not put a CDN in front of it that rewrites `Host` or appends query parameters, both break
>   the signature
> - With `presign-url: false` the url never expires and `expiration` is ignored, so the bucket must
>   allow anonymous `s3:GetObject` access and authentication has to be performed by the proxy

## Document

- Github: https://github.com/jiovan-labs/file-storage-spring-boot-starter

## Requirement

- jdk 17+

## License

This project is under the [Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0)

See the `NOTICE.txt` file for required notices and attributions.

## Donation

You like this package? Then [donate to us](https://jiovan.com/donation) to support the development.

## Copyright

Beijing Jiovan Technology Ltd.

## Website

- Jiovan: https://jiovan.com
