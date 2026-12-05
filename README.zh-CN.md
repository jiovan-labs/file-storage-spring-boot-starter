[English](README.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md)

# 文件存储 Spring Boot Starter

让 Spring Boot 应用快速集成文件存储，支持多种存储引擎。

## 快速开始

- 导入依赖

```xml
    <dependency>
        <groupId>com.jiovan.spring.starter</groupId>
        <artifactId>file-storage-spring-boot-starter</artifactId>
        <version>LATEST</version>
    </dependency>
```

> 默认情况下，此 starter 会自动生效，你可以通过 `jiovan.file-storage.enabled = false` 关闭它。

- 使用前缀 `jiovan.file-storage` 配置 Spring Boot 的 `application.yml`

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

> 关于阿里云 OSS / EOS：
>
> - `endpoint`：OSS 使用带地域的接入点，例如 `https://oss-cn-beijing.aliyuncs.com`
> - EOS（协同存储）使用同一套 OSS API，但只提供统一接入点 `https://eos.aliyuncs.com`，仅支持公网访问，没有内网接入点
> - `region`：对 OSS 是可选的，客户端默认使用 V1 签名，地域信息已包含在 `endpoint` 中；仅在使用 V4 签名时才会用到；使用 EOS 时无需配置

- 随后在代码中即可使用 `FileStorageComposer` 存取文件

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

## 内部地址与外部地址

`FileStorageComposer` 提供两种获取对象 URL 的方式：

| 方法 | 使用方 | 使用的地址 |
| --- | --- | --- |
| `getObjectUrl(...)` | 服务端、内网调用 | 配置的 `endpoint` |
| `getExternalObjectUrl(...)` | 终端用户、浏览器、App | 配置了 `domain` 时使用 `domain` |

阿里云 OSS / EOS、腾讯云 COS 以及本地存储，公网地址与内网地址是同一个，所以
`getExternalObjectUrl` 是一个 `default` 方法，直接返回 `getObjectUrl`；只有 MinIO 重写了它，
因为 MinIO 常常通过另一个域名的反向代理对外发布。

### MinIO

由两个属性决定结果：

```yml
jiovan:
    file-storage:
        minio:
            endpoint: 'localhost'
            port: 9000
            # 对外发布的地址，通常是 MinIO 前面的反向代理，
            # 允许带路径后缀，它会成为所有外链的前缀
            domain: 'https://files.example.com/files'
            # 是否对 url 签名，默认 true
            presign-url: true
```

| `domain` | `presign-url` | `expiration` | `getExternalObjectUrl` |
| --- | --- | --- | --- |
| 未配置 | 任意 | 任意 | 与 `getObjectUrl` 完全一致 |
| 已配置 | `true` | 有 | 按 `endpoint` 签名，再套上 `domain`（含路径前缀） |
| 已配置 | `true` | 空 | `domain` 上的永久直链，不签名 |
| 已配置 | `false` | 被忽略 | `domain` 上的永久直链，不签名 |

`getObjectUrl` 永远不会改写成 `domain`，它始终指向 `endpoint`，因此即使公网域名只能从外部
访问，服务端内部调用也不受影响。

### 挂在子路径下

`domain` 里的路径会被保留，并拼在对象路径前面，所以存储可以挂在现有站点的一个子路径下，
不需要再单独搭一套 nginx：

```
domain  https://files.example.com/files
object  /demo-bucket/a/b.jpg
result  https://files.example.com/files/demo-bucket/a/b.jpg
```

代理只需把这个前缀去掉，预签名参数依然有效，因为 MinIO 收到的仍是原始对象路径：

```nginx
location /files/ {
    proxy_pass http://127.0.0.1:9000/;        # 结尾的斜杠负责去掉 /files
    proxy_set_header Host 127.0.0.1:9000;     # 必须与 minio.endpoint:port 完全一致
    proxy_buffering off;
}
```

这也是给 `domain` 加路径的唯一意义：把整个存储收敛成一个 `location` 块，可以直接塞进已经
配置好的 `server { }` 里，与其他 location 并存。

> 预签名 URL 是按 MinIO 收到的 `Host` 头验签的，这里是内网 `endpoint`，所以反向代理还必须
> 把这个 host 原样写回。
>
> - 该值必须与 `minio.endpoint` + `minio.port` 逐字节一致，包含端口，因此修改 endpoint
>   时必须同步修改代理配置
> - 必须使用路径风格请求，请保持 `virtual-style-enabled` 关闭；代理唯一可以动的是 `domain`
>   的那个前缀，对象路径本身绝不能重写
> - 不要在前面套会改写 `Host` 或追加 query 参数的 CDN，两者都会导致签名失配
> - 当 `presign-url: false` 时 url 永久有效且 `expiration` 被忽略，此时桶必须允许匿名
>   `s3:GetObject` 访问，鉴权需由代理完成

## 文档

- GitHub：https://github.com/jiovan-labs/file-storage-spring-boot-starter

## 环境要求

- jdk 17+

## 许可证

本项目采用 [Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0) 许可证。

请参阅 `NOTICE.txt` 文件了解所需的声明与归属信息。

## 捐赠

喜欢这个工具包吗？欢迎[向我们捐赠](https://jiovan.com/donation)以支持开发。

## 版权

北京玖漫科技有限公司

## 网站

- 玖漫：https://jiovan.com
