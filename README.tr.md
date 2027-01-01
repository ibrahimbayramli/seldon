# Seldon

[![CI](https://github.com/ibrahimbayramli/seldon/actions/workflows/ci.yml/badge.svg)](https://github.com/ibrahimbayramli/seldon/actions/workflows/ci.yml)
[![Maven Central](https://img.shields.io/maven-central/v/io.github.ibrahimbayramli/seldon)](https://central.sonatype.com/artifact/io.github.ibrahimbayramli/seldon)
[![License](https://img.shields.io/badge/license-Apache%202.0-blue)](LICENSE)

[English](README.md) | **Türkçe**

> Bu, **Spring Boot 3** dalıdır. Spring Boot 4 için [`main`](https://github.com/ibrahimbayramli/seldon/tree/main) dalına bakın ve `0.2.0` sürümünü kullanın.

Spring Boot uygulamaları için Job paneli. Host uygulamadaki `@Scheduled`, Quartz ve Spring Batch Job’larını otomatik tarar; son çalışma, sonraki çalışma ve geçmişi tek ekranda gösterir. Panelden zamanlamayı duraklatabilir, bir kez **şimdi çalıştır**abilir veya JSON API ile aynı işlemleri yapabilirsiniz.

Seldon kendi başına çalışan bir uygulama değildir. Host projeye bağımlılık olarak eklenir, Spring Boot auto-configuration ile ayağa kalkar ve varsayılan olarak `/seldon` adresinde izole bir Thymeleaf arayüzü sunar.

![Job listesi](docs/screenshots/jobs.png)

## Ne sunar

- Spring `@Scheduled`, Quartz ve Spring Batch Job’larını otomatik keşif
- Son çalışma, geçen süre, sonraki çalışma ve sonuç (başarılı / hata / çalışıyor)
- Job bazında bellek içi geçmiş; Batch için `JobExplorer` kayıtları
- Zamanlamayı **Duraklat / Sürdür** ve zamanlamayı değiştirmeden **Şimdi çalıştır**
- Özet sayfası, duruma veya türe göre grup listesi, Job detayı
- İngilizce ve Türkçe arayüz (`EN | TR`)
- İşletim sistemi ayarına uyan açık ve koyu tema
- Aynı işlemler için JSON API

![Özet](docs/screenshots/overview.png)

## Gereksinimler

| | |
|---|---|
| Java | 17+ |
| Spring Boot | 3.5.x veya 4.x (aşağıdaki tabloya bakın) |
| Host | Servlet web uygulaması (`spring-boot-starter-web`) |

Spring Boot sürümünüze uyan Seldon sürümünü seçin:

| Seldon | Spring Boot | Java | Dal |
|---|---|---|---|
| 0.2.x | 4.x | 17+ | `main` |
| 0.1.x | 3.5.x | 17+ | `boot3` |
| 0.0.1 | 4.x | 21+ | — |

Quartz ve Batch zorunlu değildir. Classpath’te ve Spring bağlamında varsa Seldon onları da tarar; yoksa sadece Spring scheduled Job’lar görünür.

## Entegrasyon

Host `pom.xml` dosyasına ekleyin.

```xml
<dependency>
	<groupId>io.github.ibrahimbayramli</groupId>
	<artifactId>seldon</artifactId>
	<version>0.1.0</version>
</dependency>
```

Host uygulamada `@ComponentScan` veya ek bir `@Configuration` yazmanız gerekmez. `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` kaydı sayesinde panel, servlet web uygulamasında kendiliğinden kaydolur.

Quartz Job’larının görünmesi için hostta `spring-boot-starter-quartz` (veya eşdeğeri) ve bir `Scheduler` bean’i olmalıdır. Batch Job’ları için `spring-boot-starter-batch` ve en az bir `org.springframework.batch.core.Job` bean’i gerekir.

Uygulamayı çalıştırdıktan sonra:

- Arayüz: `http://localhost:8080/seldon`
- JSON: `http://localhost:8080/seldon/api/jobs`

## `application.yml` özellikleri

Tüm anahtarlar `seldon` öneki altındadır. Hiçbiri zorunlu değildir.

```yaml
seldon:
  # Paneli kapatmak için false. Varsayılan true.
  enabled: true
  # Arayüz ve API’nin servlet yolu. Sonda / olmamalı.
  path: /seldon
  # Job başına bellekte tutulacak tamamlanmış çalışma sayısı (1–500). Varsayılan 50.
  history-size: 50
  # Üst başlıkta görünen uygulama adı.
  # Boşsa spring.application.name kullanılır (demo-app → Demo App).
  application-name: Demo App
```

| Özellik | Varsayılan | Anlamı |
|---|---|---|
| `seldon.enabled` | `true` | `false` iken auto-configuration hiç yüklenmez. |
| `seldon.path` | `/seldon` | UI, statik dosyalar ve `/api` bu yolun altındadır. |
| `seldon.history-size` | `50` | Process belleğindeki geçmiş uzunluğu. Batch’te `JobExplorer` okuması da bu sayı ile sınırlanır. |
| `seldon.application-name` | — | Masthead’deki etiket. Verilmezse `spring.application.name`. |

Seldon, host uygulamanın `LocaleResolver` bean’ini değiştirmez. Dil seçimi yalnızca `/seldon` altında, `seldon-lang` çerezi ile geçerlidir. Çerez yoksa `Accept-Language` kullanılır.

## Mimari

Seldon üç katmana ayrılır: keşif, katalog, sunum.

```
Host uygulama
 ├── @Scheduled / TaskScheduler
 ├── Quartz Scheduler          (opsiyonel)
 └── Spring Batch Job bean’leri (opsiyonel)
        │
        ▼
 JobSource implementasyonları
        │
        ▼
 JobCatalog  →  JobTriggerService / JobControlService / JobHistoryService
        │
        ├── Thymeleaf UI   /seldon
        └── JSON API       /seldon/api
```

- **`JobSource`** — tek bir mekanizmadan Job listesi üretir (`ScheduledJobSource`, `QuartzJobSource`, `BatchJobSource`).
- **`JobCatalog`** — tüm kaynakları birleştirir, ada göre sıralar, arama ve durum/tür filtresi uygular.
- **`JobRunner` / `JobController`** — “şimdi çalıştır” ve duraklat/sürdür. Her kaynak kendi runner ve controller’ını kaydeder.
- **`ExecutionTracker`** — süreç içi çalışma geçmişi (zaman, sonuç, süre, UI’dan mı tetiklendi).
- **`PauseRegistry`** — Spring scheduled ve Batch için süreç içi duraklatma bayrağı. Quartz’ta duraklatma scheduler’ın kendi trigger durumudur.

Kimlikler kararlıdır ve URL’lerde kullanılır:

| Tür | Örnek id |
|---|---|
| Spring scheduled | `scheduled:com.example.Jobs.cleanup` |
| Quartz | `quartz:DEFAULT.inventory` |
| Batch | `batch:purge` |

## Job taraması nasıl çalışır

Seldon classpath’i veya kaynak kodu parse etmez. Çalışan Spring bağlamındaki bean’lere bakar. Host Job tanımlarını nasıl yazdıysa, panel de onları oradan okur.

### 1. Spring `@Scheduled`

`ScheduledTaskHolder` bean’lerindeki `ScheduledTask` listesi okunur. Her görevden şu bilgiler çıkarılır:

- **Id / ad** — `ScheduledMethodRunnable` sarılarak hedef sınıf ve metot adı alınır (`SampleJobs.ping`).
- **Zamanlama** — `CronTask` için cron ifadesi; `FixedRateTask` / `FixedDelayTask` için aralık; tek seferlik görevler için `once`.
- **Sonraki çalışma** — Spring’in `nextExecution()` değeri.
- **Sonuç** — Seldon’un sardığı `TaskScheduler` üzerinden `ExecutionTracker`; yoksa Spring’in kendi last-execution outcome’u.

Host `TaskScheduler` bean’i bir `BeanPostProcessor` ile `SeldonTaskScheduler` içine alınır. Böylece her otomatik çalışmada:

1. Job duraklatılmışsa metot hiç çağrılmaz.
2. Çalışma `started` / `succeeded` / `failed` olarak kaydedilir.

**Şimdi çalıştır**, aynı metodu reflection ile bir kez çağırır; cron’u değiştirmez. **Duraklat**, `PauseRegistry`’ye id ekler; sonraki zamanlanmış tetik atlanır. Sürdürülünce sonraki çalışma saati yeniden görünür.

### 2. Quartz

Yalnızca classpath’te `org.quartz.Scheduler` ve bağlamda bir `Scheduler` bean’i varken `SeldonQuartzAutoConfiguration` yüklenir.

- `scheduler.getJobKeys(GroupMatcher.anyJobGroup())` ile tüm Job’lar alınır.
- Trigger’lardan cron (`CronTrigger`) veya `every Nms` (`SimpleTrigger`) okunur.
- Önceki / sonraki ateşleme Quartz trigger zamanlarından gelir.
- Duraklatılmış mı, `TriggerState.PAUSED` ile anlaşılır.

Çalışma kaydı için `SeldonQuartzJobListener` scheduler’a eklenir. **Şimdi çalıştır** `scheduler.triggerJob(...)` çağırır. **Duraklat / Sürdür** ilgili trigger’ları Quartz API ile duraklatır veya devam ettirir.

### 3. Spring Batch

Yalnızca `Job` sınıfı classpath’teyse ve en az bir Batch `Job` bean’i varsa yüklenir.

- Tüm `Job` bean’leri listelenir; zamanlama Batch’te yoktur (satırda boş kalır). Batch Job’ı bir `@Scheduled` veya Quartz ile tetikliyorsanız o tetik ayrı bir satır olarak da görünür.
- Son çalışma ve geçmiş, varsa `JobExplorer` üzerinden instance/execution kayıtlarından okunur.
- UI’dan tetiklenen koşular `seldon.run` Job parametresi ile işaretlenir; özet tablosunda kaynak **UI** veya **Otomatik** olarak ayrılır.

**Şimdi çalıştır** `JobLauncher` ile yeni bir execution başlatır. **Duraklat**, Batch scheduler’ını durdurmaz; Seldon’un kendi `PauseRegistry` bayrağıdır. Batch Job’ı ayrıca `@Scheduled` ile de çalışıyorsa o satırı ayrıca duraklatmanız gerekir.

### Katalog birleştirmesi

`JobCatalog`, bağlamdaki bütün `JobSource` bean’lerini `ObjectProvider` ile alır, listeleri birleştirir ve ada göre sıralar. Yeni bir kaynak eklemek için host veya kütüphane tarafında başka bir `JobSource` bean’i tanımlamak yeterlidir; panel kodunu değiştirmeniz gerekmez.

![Başarısız grubu](docs/screenshots/groups.png)

## Arayüz

| Yol | Sayfa |
|---|---|
| `/seldon` | Job listesi, canlı arama |
| `/seldon/overview` | Özet: KPI, son çalışma ve tür dağılımı, kayıtlı çalışmalar |
| `/seldon/groups?status=` / `?kind=` | Filtrelenmiş liste (özetten tıklanınca) |
| `/seldon/jobs/{id}` | Detay ve çalışma geçmişi |
| `/seldon/locale?lang=en\|tr` | Dil çerezini yazar, geldiği Seldon sayfasına döner |

**Duraklat**, otomatik zamanlamayı durdurur. **Şimdi çalıştır**, zamanlamaya dokunmadan bir kez hemen tetikler. İkisi yan yana durduğu için etiketler ve renkler bilinçli olarak ayrılmıştır (mavi / terracotta).

Hata metni listede gösterilmez; ayrıntı Job detayındadır. Duraklatılmış Job’larda sonraki çalışma saati boştur.

![Job detayı](docs/screenshots/detail.png)

## JSON API

`Accept: application/json` ile aynı `seldon.path` altında:

| Metod | Yol | |
|---|---|---|
| `GET` | `/api/jobs` | Liste. `q`, `status`, `kind` sorgu parametreleri |
| `GET` | `/api/stats` | Özet sayaçları |
| `GET` | `/api/jobs/{id}` | Job + geçmiş |
| `GET` | `/api/jobs/{id}/history` | Yalnız geçmiş |
| `POST` | `/api/jobs/{id}/run` | Şimdi çalıştır |
| `POST` | `/api/jobs/{id}/pause` | Zamanlamayı duraklat |
| `POST` | `/api/jobs/{id}/resume` | Zamanlamayı sürdür |

Bilinmeyen id `404` döner.

## Güvenlik

Seldon kendi başına kimlik doğrulama yapmaz. Panel ve JSON API, Job’ları **tetikleyebilir ve duraklatabilir**. Bu yüzden production ortamında `/seldon/**` yolunu mutlaka koruyun ya da paneli kapatın.

Spring Security ile örnek:

```java
@Bean
@Order(1)
SecurityFilterChain seldonSecurity(HttpSecurity http) throws Exception {
	http.securityMatcher("/seldon/**")
		.authorizeHttpRequests(auth -> auth.anyRequest().hasRole("ADMIN"))
		.httpBasic(Customizer.withDefaults());
	return http.build();
}
```

- Thymeleaf formları ve `seldon.js`, Spring Security CSRF token’ını varsa otomatik gönderir. JSON API’yi script ile çağırıyorsanız CSRF token’ını da göndermeniz gerekir.
- Paneli sadece bazı ortamlarda istiyorsanız production profilinde `seldon.enabled: false` kullanın.

## Katkı

Katkılar memnuniyetle karşılanır. Başlamak için [CONTRIBUTING.md](CONTRIBUTING.md) dosyasına bakın. Yeni bir Job kaynağı eklemek (ör. JobRunr, ShedLock) için tek yapmanız gereken bir `JobSource` bean’i yazmak.

## Geliştirme

```bash
mvn test
```

Test classpath’inde `SeldonTestApplication` örnek `@Scheduled`, Quartz ve Batch Job’ları ile paneli ayağa kaldırır. Kütüphane `spring-boot-maven-plugin` ile paketlenmez; üretilen artifact düz bir jar’dır.

## Lisans

[Apache License 2.0](LICENSE)
