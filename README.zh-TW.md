[English](README.md) | [簡體中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md)

# 檔案儲存 Spring Boot Starter

讓 Spring Boot 應用快速整合檔案儲存，支援多種儲存引擎。

## 快速開始

- 匯入相依性

```xml
    <dependency>
        <groupId>com.jiovan.spring.starter</groupId>
        <artifactId>file-storage-spring-boot-starter</artifactId>
        <version>LATEST</version>
    </dependency>
```

> 預設情況下，此 starter 會自動生效，你可以透過 `jiovan.file-storage.enabled = false` 關閉它。

- 使用字首 `jiovan.file-storage` 設定 Spring Boot 的 `application.yml`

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

> 關於阿里雲 OSS / EOS：
>
> - `endpoint`：OSS 使用帶地域的存取點，例如 `https://oss-cn-beijing.aliyuncs.com`
> - EOS（協同儲存）使用同一套 OSS API，但只提供統一存取點 `https://eos.aliyuncs.com`，僅支援公網存取，沒有內網存取點
> - `region`：對 OSS 是選填的，客戶端預設使用 V1 簽章，地域資訊已包含在 `endpoint` 中；僅在使用 V4 簽章時才會用到；使用 EOS 時無需設定

- 隨後在程式碼中即可使用 `FileStorageComposer` 存取檔案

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

## 內部位址與外部位址

`FileStorageComposer` 提供兩種取得物件 URL 的方式：

| 方法 | 使用方 | 使用的位址 |
| --- | --- | --- |
| `getObjectUrl(...)` | 伺服器端、內網呼叫 | 設定的 `endpoint` |
| `getExternalObjectUrl(...)` | 終端使用者、瀏覽器、App | 設定了 `domain` 時使用 `domain` |

阿里雲 OSS / EOS、騰訊雲 COS 以及本機儲存，公網位址與內網位址是同一個，所以
`getExternalObjectUrl` 是一個 `default` 方法，直接回傳 `getObjectUrl`；只有 MinIO 覆寫了它，
因為 MinIO 常常透過另一個網域的反向代理對外發佈。

### MinIO

由兩個屬性決定結果：

```yml
jiovan:
    file-storage:
        minio:
            endpoint: 'localhost'
            port: 9000
            # 對外發佈的位址，通常是 MinIO 前面的反向代理，
            # 允許帶路徑後綴，它會成為所有外鏈的前綴
            domain: 'https://files.example.com/files'
            # 是否對 url 簽章，預設 true
            presign-url: true
```

| `domain` | `presign-url` | `expiration` | `getExternalObjectUrl` |
| --- | --- | --- | --- |
| 未設定 | 任意 | 任意 | 與 `getObjectUrl` 完全一致 |
| 已設定 | `true` | 有 | 依 `endpoint` 簽章，再套上 `domain`（含路徑前綴） |
| 已設定 | `true` | 空 | `domain` 上的永久直鏈，不簽章 |
| 已設定 | `false` | 被忽略 | `domain` 上的永久直鏈，不簽章 |

`getObjectUrl` 永遠不會改寫成 `domain`，它始終指向 `endpoint`，因此即使公網網域只能從外部
存取，伺服器端內部呼叫也不受影響。

### 掛在子路徑下

`domain` 裡的路徑會被保留，並接在物件路徑前面，所以儲存可以掛在現有網站的一個子路徑下，
不需要再另外架一套 nginx：

```
domain  https://files.example.com/files
object  /demo-bucket/a/b.jpg
result  https://files.example.com/files/demo-bucket/a/b.jpg
```

代理只要把這個前綴去掉，預簽章參數依然有效，因為 MinIO 收到的仍是原始物件路徑：

```nginx
location /files/ {
    proxy_pass http://127.0.0.1:9000/;        # 結尾的斜線負責去掉 /files
    proxy_set_header Host 127.0.0.1:9000;     # 必須與 minio.endpoint:port 完全一致
    proxy_buffering off;
}
```

這也是給 `domain` 加路徑的唯一意義：把整個儲存收斂成一個 `location` 區塊，可以直接放進已經
設定好的 `server { }` 裡，與其他 location 並存。

> 預簽章 URL 是依 MinIO 收到的 `Host` 標頭驗章的，這裡是內網 `endpoint`，所以反向代理還必須
> 把這個 host 原樣寫回。
>
> - 該值必須與 `minio.endpoint` + `minio.port` 逐位元組一致，包含連接埠，因此修改 endpoint
>   時必須同步修改代理設定
> - 必須使用路徑風格請求，請保持 `virtual-style-enabled` 關閉；代理唯一可以動的是 `domain`
>   的那個前綴，物件路徑本身絕不能重寫
> - 不要在前面套用會改寫 `Host` 或附加 query 參數的 CDN，兩者都會導致簽章不符
> - 當 `presign-url: false` 時 url 永久有效且 `expiration` 被忽略，此時儲存桶必須允許匿名
>   `s3:GetObject` 存取，驗證需由代理完成

## 文件

- GitHub：https://github.com/jiovan-labs/file-storage-spring-boot-starter

## 環境要求

- jdk 17+

## 許可證

本專案採用 [Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0) 許可證。

請參閱 `NOTICE.txt` 檔案瞭解所需的宣告與歸屬資訊。

## 捐贈

喜歡這個工具包嗎？歡迎[向我們捐贈](https://jiovan.com/donation)以支援開發。

## 版權

北京玖漫科技有限公司

## 網站

- 玖漫：https://jiovan.com
