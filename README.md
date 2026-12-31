# CargoFlow — Akıllı Kargo Takip ve Lojistik Yönetim Sistemi

CargoFlow; **Java 21 LTS**, **Spring Boot 3.4**, **Spring Security 6**, **Spring JDBC**, **Thymeleaf** ve **PostgreSQL 16 (PL/pgSQL)** kullanılarak geliştirilmiş, kurumsal ölçekte çalışabilen tam kapsamlı bir kargo ve lojistik otomasyon platformudur.

Temel iş kuralları (desi ve rota bazlı dinamik fiyatlandırma, otomatik kurye atama, kapasite kilitleme, akıllı kargo dolabı ve hash'li tek kullanımlık PIN yönetimi, durum geçiş denetimi ve SLA gecikme takibi ile otomatik %15 kupon üretimi) doğrudan PostgreSQL **Function**, **Stored Procedure**, **Trigger**, **View** ve **Transaction** mekanizmalarıyla veri tabanı seviyesinde korunur.

---

## V9 güncellemesi

**Mevcut veritabanını ilk açılıştan önce yedekleyin.** V9 aşağıdaki sütunları içerdikleri geçmiş verilerle birlikte kaldırır. Özellikle işlem öncesi ve sonrası değerler işlem özetinden tam olarak geri getirilemez.

- Flyway ile V8 kuruluysa yeni sürüm ilk açılışta V9’u uygular. V1–V8 dosyaları, önceki kurulumların doğrulama değerlerini korumak için değiştirilmedi.
- Eski manuel kurulum tam olarak V8 şemasındaysa Flyway kapalıyken yalnızca `src/main/resources/db/migration/V9__arayuz_sadelestirme.sql` dosyasını tek işlemde çalıştırın. Örneğin proje kökünden `psql -U cargoflow_user -d cargoflow_db -v ON_ERROR_STOP=1 -1 -f src/main/resources/db/migration/V9__arayuz_sadelestirme.sql` komutunu kullanabilirsiniz.
- Yeni manuel kurulumda 01–08 dosyaları doğrudan güncel şemayı oluşturur. Üzerine V9 çalıştırmayın.

| Tablo | Kaldırılan sütunlar | Korunan işlev |
|---|---|---|
| gonderi_hareket | eski_durum | Sıralı durum geçmişi |
| dolap_teslim | teslim_alma_zamani | Gönderinin teslim tarihi |
| gecikme_log | kurye_id, sube_id, gecikme_saat, kayit_zamani | Gönderi başına bir gecikme kaydı ve tek seferlik telafi |
| islem_log | kayit_id, eski_deger, yeni_deger | Kategori, işlem türü, özet, kullanıcı ve zaman |

Kullanılmayan `v_geciken_gonderiler` ve `v_gonderi_takip` görünümleri, `sp_kurye_performans` yordamı ve `idx_gecikme_sube_kurye` indeksi kaldırıldı. Takip ekranı hareketleri doğrudan okur. Kurye puanı ve yükü aynı görünümden gelir. Bölgesel gecikme, gecikme eğilimi ve yönetici kupon raporlarına ait sorgular temizlendi. Yedi yönetim sekmesindeki sekiz sorgu `database/queries/10_report_queries.sql` dosyasındadır. En Yoğunlar sekmesi iki sorgu kullanır.

PostgreSQL 16.4 üzerinde 15 SQL senaryosu ve 25 Java testi geçti. Manuel ve Flyway kurulumlarının sütunları, kısıtları, indeksleri, tetikleyicileri ve uygulama yordamları karşılaştırıldı. Raporun büyük boyutlu şemaları `database/diagrams` klasöründedir.

## 1. Teknoloji Yığını

| Katman | Teknolojiler |
|---|---|
| **Backend** | Java 21 LTS, Spring Boot 3.4.2, Spring MVC, Spring Security 6, Spring JDBC (`JdbcTemplate`), Jakarta Bean Validation, Maven |
| **Veri Tabanı** | PostgreSQL 16+, PL/pgSQL, `pgcrypto`, Flyway Migration, ACID Transaction, `FOR UPDATE SKIP LOCKED` |
| **Frontend** | HTML5, CSS3 (Açık/Koyu Tema), JavaScript (ES6+), Thymeleaf, Bootstrap 5.3.3 (yerel), Bootstrap Icons (yerel), Chart.js 4.4.7 (yerel), SVG & CSS Animasyonları |
| **Test** | JUnit 5, Spring Boot Test, MockMvc, Gerçek PostgreSQL Entegrasyon Testleri, PL/pgSQL Test Scriptleri |

> **Çevrimdışı Çalışma Desteği:** Bootstrap, Bootstrap Icons ve Chart.js dosyaları `src/main/resources/static/vendor/` altında yerel olarak bulunur. Uygulama internet bağlantısı olmadan da tüm arayüz, grafik ve animasyonlarıyla sorunsuz çalışır.

---

## 2. Demo Hesapları ve Hazır Test Kayıtları

Uygulama ilk kez başlatıldığında Flyway tarafından 5 şube, 8 bölge, 10 kurye, 10 araç, 6 akıllı kargo dolabı, 20 müşteri, 57 gönderi ve tüm yardımcı kayıtlar otomatik olarak yüklenir. Tüm parolalar ve dolap PIN'leri veri tabanında **BCrypt** ile hash'lenmiş olarak saklanır.

| Rol | E-posta | Şifre | Panel Adresi |
|---|---|---|---|
| **Şube Yöneticisi (Admin)** | `admin@cargoflow.com` | `Admin123!` | `/admin/dashboard` |
| **Kurye** | `kurye@cargoflow.com` | `Kurye123!` | `/kurye/panel` |
| **Müşteri** | `musteri@cargoflow.com` | `Musteri123!` | `/musteri/panel` |

### Hazır Canlı Demo Takip Numaraları
- **`CF-DEMO-HZR001`**: `HAZIRLANDI` durumunda (iptal veya şubeye alma demosu için)
- **`CF-DEMO-YLD001`**: `YOLDA` durumunda, `kurye@cargoflow.com` üzerine atanmış (**Dağıtıma Çıkar** demosu için)
- **`CF-DEMO-DLP001`**: Ankara Kızılay Metro Dolabı'na yerleştirilmiş akıllı dolap gönderisi — **Teslim Alma PIN: `482915`** (doğru/yanlış PIN ile teslim alma demosu için)
- **`CF-DEMO-SLA001`**: Tahmini teslim süresi geçmiş `DAGITIMDA` gönderi — sistem saatini değiştirmeden teslim edildiğinde otomatik `gecikme_log` ve **%15 indirim kuponu** üretir
- **`CF-DEMO-TSLM01`**: `musteri@cargoflow.com` hesabında teslim edilmiş ve henüz değerlendirilmemiş gönderi (**1–5 yıldız kurye değerlendirme** demosu için)

---

## 3. Windows + IntelliJ IDEA Adım Adım Kurulum Rehberi

### Adım 1: Java 21 JDK Kurulumu
1. Eclipse Temurin (Adoptium) veya Oracle üzerinden **Java 21 LTS (JDK 21)** Windows `.msi` kurulum dosyasını indirin ve kurun.
2. Kurulumda **"Set JAVA_HOME variable"** ve **"Add to PATH"** seçeneklerini işaretleyin.
3. Komut İstemi'ni (CMD) açıp doğrulayın:
   ```cmd
   java -version
   ```
   Çıktıda `openjdk version "21..."` görünmelidir.

### Adım 2: PostgreSQL 16 ve pgAdmin 4 Kurulumu
1. [postgresql.org](https://www.postgresql.org/download/windows/) üzerinden PostgreSQL 16 Windows yükleyicisini indirin.
2. Kurulum sihirbazında **PostgreSQL Server**, **pgAdmin 4** ve **Command Line Tools** bileşenlerini seçili bırakın.
3. Süper kullanıcı (`postgres`) için hatırlayacağınız bir şifre belirleyin (ör. `postgres`). Portu varsayılan **`5432`** olarak bırakın.

### Adım 3: Veri Tabanı ve Kullanıcı Oluşturma (pgAdmin 4)
1. **pgAdmin 4** uygulamasını açın ve `Servers → PostgreSQL 16` düğümüne bağlanın.
2. Sol menüde **Login/Group Roles** üzerine sağ tıklayın → **Create → Login/Group Role...**:
   - **General → Name:** `cargoflow_user`
   - **Definition → Password:** `cargoflow_pass`
   - **Privileges:** `Can login? = Yes`
   - **Save** butonuna basın.
3. Sol menüde **Databases** üzerine sağ tıklayın → **Create → Database...**:
   - **Database:** `cargoflow_db`
   - **Owner:** `cargoflow_user`
   - **Save** butonuna basın.
4. (Entegrasyon testleri için isteğe bağlı) Aynı yöntemle **`cargoflow_test_db`** veri tabanını da `cargoflow_user` sahibiyle oluşturun.
5. `cargoflow_db` üzerinde **Query Tool** açın ve kriptografik eklentiyi etkinleştirin:
   ```sql
   CREATE EXTENSION IF NOT EXISTS pgcrypto;
   ```
   *(Not: `postgres` kullanıcısıyla bu komutu bir kez çalıştırmanız yeterlidir.)*

### Adım 4: Flyway Otomatik Migration vs Manuel SQL Kurulumu
> **ÖNEMLİ:** Çakışmayı önlemek için yalnızca **tek bir yöntem** kullanın.

- **Yöntem A — Önerilen (Otomatik Flyway Migration):**
  `cargoflow_db` veri tabanını boş oluşturduktan sonra doğrudan Spring Boot uygulamasını başlatın. Uygulama açılışında `src/main/resources/db/migration/V1..V9` dosyalarını doğru sırayla otomatik uygular. V9 ilk uygulandığında aşağıda belirtilen dokuz sütun kaldırılır. Sonraki açılışlarda şema sıfırlanmaz.
- **Yöntem B — Manuel pgAdmin Kurulumu:**
  Tabloları pgAdmin üzerinden elle kurmak isterseniz `database/setup/01_tables.sql` dosyasından `08_seed_data.sql` dosyasına kadar sırayla çalıştırın ve ardından `application.properties` dosyasında `spring.flyway.enabled=false` yapın.

### Adım 5: Projeyi IntelliJ IDEA İçerisinde Açma
1. ZIP dosyasını kısa ve Türkçe karakter içermeyen bir klasöre çıkarın (ör. `C:\Projeler\akilli-kargo-takip`).
2. **IntelliJ IDEA**'yı açın → **File → Open...** → `C:\Projeler\akilli-kargo-takip\pom.xml` dosyasını seçin → **Open as Project** butonuna tıklayın.
3. Sağ alt köşede veya sağdaki **Maven** panelinde **Reload All Maven Projects** (dairesel ok ikonu) butonuna basarak bağımlılıkların inmesini bekleyin.
4. **File → Project Structure → Project → SDK** bölümünden **Java 21** seçili olduğunu doğrulayın.

### Adım 6: Veri Tabanı Bağlantı Ayarları
`src/main/resources/application.properties` dosyası ortam değişkenlerini destekler:
```properties
spring.datasource.url=${DB_URL:jdbc:postgresql://localhost:5432/cargoflow_db}
spring.datasource.username=${DB_USERNAME:cargoflow_user}
spring.datasource.password=${DB_PASSWORD:cargoflow_pass}
```
Farklı şifre veya port kullanıyorsanız IntelliJ IDEA'da **Run → Edit Configurations → Environment variables** kısmına:
`DB_URL=jdbc:postgresql://localhost:5432/cargoflow_db;DB_USERNAME=cargoflow_user;DB_PASSWORD=SIFRENIZ`
şeklinde tanımlayabilirsiniz.

### Adım 7: Uygulamayı Başlatma ve Erişim
1. IntelliJ IDEA proje ağacında `src/main/java/com/cargoflow/CargoFlowApplication.java` dosyasını açın.
2. `main` metodunun yanındaki yeşil **Run (▶)** ikonuna tıklayın.
   *(Alternatif terminal komutu: `.\mvnw.cmd spring-boot:run`)*
3. Konsolda `Started CargoFlowApplication in ... seconds` mesajını gördüğünüzde tarayıcıdan şu adrese gidin:
   **`http://localhost:8080`**

### Adım 8: Testleri Çalıştırma
- **JUnit 5 + Gerçek PostgreSQL Entegrasyon Testleri (21 entegrasyon ve 4 MockMvc testi):**
  ```cmd
  .\mvnw.cmd test
  ```
- **Doğrudan PostgreSQL PL/pgSQL Test Scripti (psql / pgAdmin):**
  ```cmd
  psql -h localhost -U cargoflow_user -d cargoflow_test_db -v ON_ERROR_STOP=1 -f database/tests/09_test_queries.sql
  ```

---

## 4. Sık Karşılaşılan Hatalar ve Çözümleri

| Hata | Neden | Çözüm |
|---|---|---|
| `Connection to localhost:5432 refused` | PostgreSQL servisi çalışmıyor | Windows Hizmetler (`services.msc`) ekranından `postgresql-x64-16` servisini başlatın. |
| `FATAL: password authentication failed` | Kullanıcı adı veya şifre uyuşmuyor | `application.properties` veya ortam değişkenlerindeki `DB_USERNAME` / `DB_PASSWORD` değerlerini kontrol edin. |
| `function gen_random_bytes does not exist` | `pgcrypto` eklentisi yüklü değil | pgAdmin'de `postgres` kullanıcısıyla `cargoflow_db` içinde `CREATE EXTENSION IF NOT EXISTS pgcrypto;` çalıştırın. |
| `Found non-empty schema(s) "public" but no schema history table` | Manuel SQL çalıştırıldıktan sonra Flyway açık bırakıldı | Ya boş DB oluşturup Flyway kullanın ya da `spring.flyway.enabled=false` yapın. |
| `Port 8080 was already in use` | 8080 portu başka uygulama tarafından kullanılıyor | `SERVER_PORT=8081` ortam değişkeni ile başlatın veya mevcut süreci kapatın. |
| Maven bağımlılıkları inmiyor | Ağ veya proxy kısıtı | IntelliJ IDEA'da **Settings → Build Tools → Maven** ayarlarını kontrol edip `Reload All Maven Projects` yapın. |

