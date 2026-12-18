# BIL 002 Dönem Projesi Test Raporu

**Öğrenci Adı:** Azmi Öztaş  
**Öğrenci No:** 24010903057  
**Tarih:** 18 Aralık 2026  
**Kısım 1 Repo:** [https://github.com/Azmi580/bil002-bankaccount-azmi](https://github.com/Azmi580/bil002-bankaccount-azmi)  
**Kısım 2 Repo:** [https://github.com/Azmi580/bil002-selenium-cucumber-azmi](https://github.com/Azmi580/bil002-selenium-cucumber-azmi)  

---

## Özet

Bu rapor, BIL 002 Yazılım Doğrulama ve Sınama dönem projesinin **Kısım 1 (BankAccount API)** ve **Kısım 2 (SauceDemo Selenium + Cucumber UI Test Otomasyonu)** çalışmalarını kapsar. Kısım 1'de `src/main` altındaki kasıtlı hatalara dokunulmadan (yalnızca TDD kapsamında yeni `GET /api/accounts/{no}/summary` özelliği eklenerek) **14 doğrulanmış hata (`H-01`–`H-14`)** tespit edilmiş ve kanıtlanmıştır.

| Teknik / Kapsam | Test / Çalıştırma Sayısı | Yeşil | Kırmızı (`@hata` / Fail) | Tespit Edilen Hatalar |
|-----------------|-------------------------:|------:|-------------------------:|-----------------------|
| Statik Analiz (SpotBugs, PMD, Checkstyle) | 3 araç (8 anlamlı bulgu) | — | — | H-03, H-10 |
| Kara Kutu (EP, BVA, Karar Tablosu, Durum Geçişi) | 41 JUnit testi | 29 | 12 | H-01, H-02, H-03, H-04, H-05, H-06, H-07, H-08, H-09 |
| Beyaz Kutu + JaCoCo (`service` dal kapsamı %96,43) | 12 JUnit testi | 8 | 4 | H-10, H-11, H-12 |
| TDD (`GET /api/accounts/{no}/summary`) | 2 JUnit testi | 2 | 0 | — (yeni özellik) |
| BDD / Cucumber (5 yeni + 1 örnek `.feature`) | 33 senaryo çalıştırması | 24 | 9 | H-02, H-03, H-04, H-05, H-06, H-07, H-08, H-10 |
| Entegrasyon / API (`MockMvc`) | 16 JUnit testi | 15 | 1 | H-13 |
| Postman + Canlı Servis (`https://lab.mykucukkara.com/s/<TOKEN>`) | 20 istek (34 assertion) | 33 | 1 | H-13 |
| Performans / Yük Testi (JMeter — Canlı Servis) | 26.542 istek (50 kullanıcı, 60 sn) | %100 HTTP 200 | 1 tutarlılık hatası | H-14 |
| **Kısım 1 Yerel JUnit + Cucumber Toplam** | **104** | **78** | **26** | **14 benzersiz hata (H-01–H-14)** |
| **Kısım 2 UI Otomasyonu (Selenium 4 + Cucumber)** | **18 senaryo (3 `.feature`)** | **18** | **0** | — (SauceDemo E2E doğrulama) |

---

# KISIM 1 — BankAccount API Test Çalışması

## 1. Statik Test Sonuçları

Statik analiz yalnızca `src/main` kaynak kodu üzerinde **Checkstyle 10.17.0**, **SpotBugs 4.8.6** (`spotbugs-maven-plugin 4.8.6.6`, `effort=Max`, `threshold=Low`) ve **PMD 7.7.0** (`maven-pmd-plugin 3.26.0` + PMD CLI 5 kategori: `bestpractices`, `errorprone`, `design`, `multithreading`, `performance`) ile yürütülmüştür.

**Kullanılan komutlar:**

- `mvn checkstyle:check` → **0 ihlal**
- `mvn com.github.spotbugs:spotbugs-maven-plugin:4.8.6.6:check -Dspotbugs.effort=Max -Dspotbugs.threshold=Low` → **1 bulgu**
- `mvn org.apache.maven.plugins:maven-pmd-plugin:3.26.0:check` (varsayılan kural seti) → **1 bulgu**; PMD 7.7.0 CLI (5 kategori) → **27 bulgu** (filtreleme sonrası tabloya SpotBugs 1 + PMD 7 = 8 anlamlı bulgu alınmıştır)

| # | Araç | Dosya:Satır | Kural / Bulgu | Önem | Yorum |
|---|------|-------------|---------------|------|-------|
| 1 | SpotBugs 4.8.6 | `service/AccountService.java:172` | `ICAST_IDIV_CAST_TO_DOUBLE` — tam sayı bölmesinin sonucu `double`'a çevriliyor (`longValue() * annualRate / 100 / 12`) | Yüksek | **H-10 ile aynı satır ve kök neden:** faiz `long` tam sayı bölmesiyle hesaplandığı için kuruşlar yutuluyor (`R-8.3`). Statik analizin doğrudan yakaladığı tek aritmetik iş mantığı hatasıdır. |
| 2 | PMD 7.7.0 (varsayılan + `bestpractices`) | `service/AccountService.java:200` | `UnusedFormalParameter` — `validateTransferParties(source, target)` içinde `target` parametresi hiç kullanılmıyor | Yüksek | **H-03 ile aynı kök neden:** hedef hesabın `FROZEN`/`CLOSED` durumu hiç kontrol edilmiyor (`R-4.3`). Aynı metotta eksik olan aynı-hesap kontrolünü (`H-04`) ise statik kural göstermez. |
| 3 | PMD 7.7.0 (`design`) | `service/AccountService.java:24` | `TooManyMethods` — sınıfta çok fazla metot var (God Class eğilimi) | Orta | Doğrulama, limit, durum geçişi ve faiz mantığı tek sınıfta toplanmıştır; 14 hatanın 12'sinin bu sınıfta olması sorumluluk ayrımı eksikliğinin hata yoğunluğunu artırdığını gösterir. |
| 4 | PMD 7.7.0 (`design`) | `service/AccountService.java:136, 147, 158, 194, 196, 201`; `service/TransactionService.java:48–51` | `LawOfDemeter` (9 bulgu) — yabancı nesne üzerinden `getStatus()`/`getType()` çağrısı | Düşük | Bağlaşım metriği uyarısıdır; 136 (`H-06`) ve 158 (`H-05`) satırları hatalı kodla aynı yerde olsa da kural mantık hatasını değil yalnızca çağrı zincirini işaretler. |
| 5 | PMD 7.7.0 (`design`) | `model/Account.java:18`, `model/Transaction.java:17` (+5 DTO) | `DataClass` (7 bulgu) — davranışsız, yalnızca getter/setter içeren sınıf | Düşük | JPA entity ve DTO sınıfları için olağandır; ancak `Account.setBalance()` herkese açık olduğu için bakiye değişmezleri model içinde korunamamaktadır. |
| 6 | PMD 7.7.0 (`bestpractices`) | `exception/GlobalExceptionHandler.java:65, 70`; `service/AccountService.java:57`; `service/TransactionService.java:33` | `GuardLogStatement` (4 bulgu) — log çağrısı seviye kontrolü olmadan yapılıyor | Düşük | SLF4J `{}` parametreli loglaması tembel değerlendirdiği için pratik etkisi düşüktür. |
| 7 | PMD 7.7.0 (`errorprone`) | `exception/AccountNotFoundException.java:3`, `InsufficientBalanceException.java:3`, `InvalidAccountStateException.java:3`, `LimitExceededException.java:3` | `MissingSerialVersionUID` — `Serializable` istisna sınıflarında `serialVersionUID` yok | Düşük | İstisnalar serileştirilmediği için işlevsel risk yoktur; sürüm uyumluluğu iyi pratik uyarısıdır. |
| 8 | PMD 7.7.0 (`design`) | `BankAccountApplication.java:7` | `UseUtilityClass` — yalnızca statik metot içeren sınıfın yapıcısı `private` değil | Düşük | **Yanlış pozitif:** `@SpringBootApplication` sınıfı Spring tarafından örneklendiği için yapıcı `private` yapılamaz. |
| 9 | Checkstyle 10.17.0 (repo `checkstyle.xml`) | — | 0 ihlal (`mvn checkstyle:check`) | — | Kod biçim ve isimlendirme kurallarına tam uyumludur; biçimsel temizliğin iş mantığı doğruluğunu garanti etmediğini kanıtlar. |

### Statik Analizin Göremedikleri

| Hata Grubu | Kod Yeri | Neden Statik Araçlar Göremedi? |
|------------|----------|--------------------------------|
| Sınır değer operatör hataları (`H-01`, `H-02`, `H-09`) | `AccountService.java:80` (`amount < 0`), `:207` (`amount >= balance`), `:223` (`total >= 20000`) | Operatörler sözdizimsel olarak geçerlidir; `<` ile `<=` veya `>` ile `>=` arasındaki fark yalnızca gereksinim belgesinden (`R-2.2`, `R-3.4`, `R-3.5`) anlaşılabilir. |
| Eksik durum/iş kuralı kontrolleri (`H-04`, `H-05`, `H-06`, `H-07`, `H-08`, `H-12`) | `AccountService.java:53, 78–107, 136, 158, 200` | Eksik bir kontrol ("yokluk") statik analiz kurallarıyla saptanamaz; araç hangi iş kuralının yazılması gerektiğini bilmez. |
| Tarih filtresi eksikliği (`H-11`) | `TransactionService.java:60–67` | Repository sorgusu geçerlidir; "günlük" kapsamı (`G-6`) alan bilgisidir. |
| Yanlış HTTP durum kodu (`H-13`) | `AccountController.java:51` (`.orElse(ResponseEntity.ok(null))`) | Geçerli bir Spring çağrısıdır; SpotBugs/PMD'nin REST durum kodu semantiği kuralı yoktur. |
| Eşzamanlılık / Lost Update (`H-14`) | `AccountService.java:86`, `model/Account.java` (`@Version` yok) | Kilitleme eksikliği JPA/veritabanı katmanındadır; SpotBugs yalnızca JVM içi `synchronized` alan erişimlerini izler. |
| Parasal alanlarda `Double` kullanımı | `model/Account.java:31` ve servis aritmetiği | SpotBugs/PMD'de "para için `BigDecimal` kullan" kuralı yoktur. |

---

## 2. Kara Kutu Test Vakaları

Tüm kara kutu testleri `src/test/java/tr/edu/sakarya/bil002/blackbox/AccountServiceBlackBoxTest.java` sınıfında, yalnızca `docs/GEREKSINIMLER.md` esas alınarak yazılmıştır (**41 test:** 29 geçen, 12 `@Tag("hata")` kırmızı). Kodda Test ID bulunmadığından ID'ler raporda atanmış ve her satırda ilgili gerçek metot adı gösterilmiştir.

### 2.1 Denklik Sınıfı Tablosu

| Test ID | Giriş | Beklenen | Gerçekleşen | Sonuç |
|---------|-------|----------|-------------|-------|
| EP-01 (`deposit_gecerliMiktar_basarili`) | ACTIVE STANDARD hesap (100 TL), `deposit(500.0)` | Bakiye `600,0` TL (`R-2.5`) | Bakiye `600,0` TL | ✔ |
| EP-02 (`deposit_sifirMiktar_reddedilmeli`) | ACTIVE STANDARD hesap (100 TL), `deposit(0.0)` | `IllegalArgumentException` (`R-2.2`) | İstisna atılmadı, 0 TL yatırma kabul edildi | ✘ (`H-01`) |
| EP-03 (`deposit_negatifMiktar_reddedilmeli`) | ACTIVE STANDARD hesap (100 TL), `deposit(-100.0)` | `IllegalArgumentException` (`R-2.2`) | `IllegalArgumentException` fırlatıldı | ✔ |
| EP-04 (`deposit_dondurulmusHesap_reddedilmeli`) | FROZEN STANDARD hesap (100 TL), `deposit(100.0)` | `InvalidAccountStateException` (`R-2.3`) | `InvalidAccountStateException` fırlatıldı | ✔ |
| EP-05 (`deposit_kapaliHesap_reddedilmeli`) | CLOSED STANDARD hesap (0 TL), `deposit(100.0)` | `InvalidAccountStateException` (`R-2.3`) | `InvalidAccountStateException` fırlatıldı | ✔ |
| EP-06 (`createAccount_bosIsim_reddedilmeli`) | `ownerName="   "`, `"STANDARD"`, `100.0` | `IllegalArgumentException` (`R-1.1`) | `IllegalArgumentException` fırlatıldı | ✔ |
| EP-07 (`createAccount_gecersizHesapTuru_reddedilmeli`) | `ownerName="Ali"`, `"standard"` (küçük harf), `100.0` | `IllegalArgumentException` (`R-1.2`) | `IllegalArgumentException` fırlatıldı | ✔ |
| EP-08 (`createAccount_negatifBaslangicBakiyesi_reddedilmeli`) | `ownerName="Ali"`, `"STANDARD"`, `-10.0` | `IllegalArgumentException` (`R-1.4`) | İstisna atılmadı, `-10,0` TL bakiyeli hesap açıldı | ✘ (`H-07`) |
| EP-09 (`createAccount_nullBaslangicBakiyesi_sifirOlmali`) | `ownerName="Ali"`, `"STANDARD"`, `null` | Bakiye `0,0`, durum `ACTIVE` (`R-1.3`, `R-1.6`) | Bakiye `0,0`, durum `ACTIVE` | ✔ |
| EP-10 (`withdraw_sifirMiktar_reddedilmeli`) | ACTIVE STANDARD hesap (100 TL), `withdraw(0.0)` | `IllegalArgumentException` (`R-3.2`) | `IllegalArgumentException` fırlatıldı | ✔ |
| EP-11 (`withdraw_dondurulmusHesap_reddedilmeli`) | FROZEN STANDARD hesap (100 TL), `withdraw(50.0)` | `InvalidAccountStateException` (`R-3.3`) | İstisna atılmadı, FROZEN hesaptan 50 TL çekildi | ✘ (`H-08`) |

### 2.2 Sınır Değer Analizi Tablosu

| Test ID | Değişken | Sınır | Test Değeri | Beklenen | Gerçekleşen | Sonuç |
|---------|----------|-------|-------------|----------|-------------|-------|
| BVA-01 (`deposit_sifirTL_sinirDegeri`) | `deposit.amount` | Alt sınır (geçersiz, `0`) | `0,00` TL (bakiye 100 TL) | `IllegalArgumentException`, bakiye `100,0` (`R-2.2`, `G-4`) | İstisna atılmadı, 0 TL kabul edildi | ✘ (`H-01`) |
| BVA-02 (`deposit_birKurus_minimumGecerli`) | `deposit.amount` | Alt sınır (geçerli, `0,01`) | `0,01` TL (bakiye 100 TL) | Bakiye `100,01` TL (`R-2.2`, `G-1`) | Bakiye `100,01` TL | ✔ |
| BVA-03 (`deposit_standartMaksimum_10000TL`) | `deposit.amount` (STANDARD) | Üst sınır (geçerli, `10.000`) | `10.000,00` TL | Bakiye `10.000,00` TL (`R-2.4`) | Bakiye `10.000,00` TL | ✔ |
| BVA-04 (`deposit_standartMaksimumuAsan_10001TL`) | `deposit.amount` (STANDARD) | Üst sınır+1 krş (`10.000,01`) | `10.000,01` TL | `LimitExceededException`, bakiye `0,0` (`R-2.4`, `G-4`) | `LimitExceededException`, bakiye `0,0` | ✔ |
| BVA-05 (`withdraw_tamBakiye_cekilebilmeli`) | `withdraw.amount` | Bakiye sınırı (`amount == bakiye`) | `300,00` TL (bakiye 300 TL) | Bakiye `0,00` TL (`R-3.4`) | `InsufficientBalanceException` fırlatıldı | ✘ (`H-02`) |
| BVA-06 (`withdraw_bakiyedenFazla_reddedilmeli`) | `withdraw.amount` | Bakiye+1 krş (`bakiye + 0,01`) | `100,01` TL (bakiye 100 TL) | `InsufficientBalanceException`, bakiye `100,0` (`R-3.4`, `G-4`) | `InsufficientBalanceException`, bakiye `100,0` | ✔ |
| BVA-07 (`deposit_premiumMaksimum_50000TL`) | `deposit.amount` (PREMIUM) | Üst sınır (geçerli, `50.000`) | `50.000,00` TL | Bakiye `50.000,00` TL (`R-2.4`) | Bakiye `50.000,00` TL | ✔ |
| BVA-08 (`deposit_premiumMaksimumuAsan_50000_01TL`) | `deposit.amount` (PREMIUM) | Üst sınır+1 krş (`50.000,01`) | `50.000,01` TL | `LimitExceededException`, bakiye `0,0` (`R-2.4`, `G-4`) | `LimitExceededException`, bakiye `0,0` | ✔ |
| BVA-09 (`withdraw_standartGunlukLimit_5000TL_gecerli`) | Günlük çekim (STANDARD) | Günlük limit (`5.000,00`) | `5.000,00` TL (bakiye 10.000 TL) | Bakiye `5.000,00` TL (`R-3.5`) | Bakiye `5.000,00` TL | ✔ |
| BVA-10 (`withdraw_standartGunlukLimitAsimi_reddedilmeli`) | Günlük çekim (STANDARD) | Günlük limit+1 krş (`3.000 + 2.000,01`) | `2.000,01` TL (önceki çekim 3.000 TL) | `LimitExceededException`, bakiye `7.000,0` (`R-3.5`, `G-4`) | `LimitExceededException`, bakiye `7.000,0` | ✔ |
| BVA-11 (`withdraw_premiumGunlukLimit_20000TL_gecerli`) | Günlük çekim (PREMIUM) | Günlük limit (`20.000,00`) | `20.000,00` TL (bakiye 25.000 TL) | Bakiye `5.000,00` TL (`R-3.5`) | `LimitExceededException` fırlatıldı | ✘ (`H-09`) |
| BVA-12 (`withdraw_premiumGunlukLimitAsimi_reddedilmeli`) | Günlük çekim (PREMIUM) | Günlük limit+1 krş (`20.000,01`) | `20.000,01` TL (bakiye 25.000 TL) | `LimitExceededException`, bakiye `25.000,0` (`R-3.5`, `G-4`) | `LimitExceededException`, bakiye `25.000,0` | ✔ |

### 2.3 Karar Tablosu

#### A) Transfer Kuralları (Kaynak Durumu × Hedef Durumu × Aynı Hesap × Bakiye Yeterliliği)

| Koşul / Eylem | K1 | K2 | K3 | K4 | K5 | K6 | K7 | K8 |
|---------------|----|----|----|----|----|----|----|----|
| **Koşul: Kaynak durumu** | ACTIVE | ACTIVE | FROZEN | CLOSED | ACTIVE | ACTIVE | ACTIVE | ACTIVE |
| **Koşul: Hedef durumu** | ACTIVE | ACTIVE | ACTIVE | ACTIVE | FROZEN | CLOSED | ACTIVE | ACTIVE |
| **Koşul: Aynı hesap mı?** | Hayır | Hayır | Hayır | Hayır | Hayır | Hayır | Evet | Hayır |
| **Koşul: Bakiye yeterli mi?** | Evet (`<`) | Evet (`==`) | Evet | Evet | Evet | Evet | Evet | Hayır (`>`) |
| **Eylem: Transfer sonucu** | Başarılı | Başarılı (kaynak 0) | Reddet (`409`) | Reddet (`409`) | Reddet (`409`) | Reddet (`409`) | Reddet (`400`) | Reddet (`422`) |
| Test ID | DT-01 (`transfer_ikisiDeAktif_basarili`) | DT-02 (`transfer_tamBakiye_basariliOlmali`) | DT-03 (`transfer_kaynakDondurulmus_reddedilmeli`) | Test edilmedi | DT-04 (`transfer_hedefDondurulmus_reddedilmeli`) | DT-05 (`transfer_hedefKapali_reddedilmeli`) | DT-06 (`transfer_ayniHesap_reddedilmeli`) | DT-07 (`transfer_yetersizBakiye_reddedilmeli`) |
| Sonuç | ✔ | ✔ | ✔ | Test edilmedi | ✘ (`H-03`) | ✘ (`H-03`) | ✘ (`H-04`) | ✔ |

#### B) Limit Kuralları (Hesap Türü × İşlem / Tutar)

| Koşul / Eylem | L1 | L2 | L3 | L4 | L5 | L6 | L7 | L8 | L9 | L10 |
|---------------|----|----|----|----|----|----|----|----|----|-----|
| **Koşul: Hesap türü** | STANDARD | STANDARD | PREMIUM | PREMIUM | PREMIUM | STANDARD | STANDARD | PREMIUM | PREMIUM | PREMIUM |
| **Koşul: İşlem** | Deposit | Deposit | Deposit | Deposit | Deposit | Withdraw | Withdraw | Withdraw | Withdraw | Withdraw |
| **Koşul: Tutar / Günlük Toplam** | `10.000,00` | `10.000,01` | `10.000,01` | `50.000,00` | `50.000,01` | `5.000,00` | `5.000,01` | `5.000,01` | `20.000,00` | `20.000,01` |
| **Eylem: Sonuç** | Başarılı | Reddet (`422`) | Başarılı | Başarılı | Reddet (`422`) | Başarılı | Reddet (`422`) | Başarılı | Başarılı | Reddet (`422`) |
| Test ID | BVA-03 (`deposit_standartMaksimum_10000TL`) | BVA-04 (`deposit_standartMaksimumuAsan_10001TL`) | Test edilmedi | BVA-07 (`deposit_premiumMaksimum_50000TL`) | BVA-08 (`deposit_premiumMaksimumuAsan_50000_01TL`) | BVA-09 (`withdraw_standartGunlukLimit_5000TL_gecerli`) | BVA-10 (`withdraw_standartGunlukLimitAsimi_reddedilmeli`) | Test edilmedi | BVA-11 (`withdraw_premiumGunlukLimit_20000TL_gecerli`) | BVA-12 (`withdraw_premiumGunlukLimitAsimi_reddedilmeli`) |
| Sonuç | ✔ | ✔ | Test edilmedi | ✔ | ✔ | ✔ | ✔ | Test edilmedi | ✘ (`H-09`) | ✔ |

### 2.4 Durum Geçiş Tablosu

`docs/GEREKSINIMLER.md §4.2` tablosundaki 11 geçişin tamamı test edilmiştir:

| Test ID | Başlangıç Durumu | Olay | Beklenen Durum | Gerçekleşen Durum | Sonuç |
|---------|------------------|------|----------------|-------------------|-------|
| ST-01 (`hesap_aktiftenDonduruldu`) | ACTIVE | `freezeAccount` | FROZEN (bakiye korunur) | FROZEN (bakiye korundu) | ✔ |
| ST-02 (`hesap_aktifHesapCozulemez`) | ACTIVE | `unfreezeAccount` | ACTIVE (reddedilir) | `InvalidAccountStateException`, ACTIVE | ✔ |
| ST-03 (`hesap_aktiftenKapali`) | ACTIVE (bakiye = 0) | `closeAccount` | CLOSED | CLOSED | ✔ |
| ST-04 (`hesap_aktifHesapBakiyeliKapatilamaz`) | ACTIVE (bakiye ≠ 0) | `closeAccount` | ACTIVE (reddedilir, `R-7.2`) | İstisna atılmadı, CLOSED oldu | ✘ (`H-05`) |
| ST-05 (`hesap_dondurulmusHesapTekrarDondurulemez`) | FROZEN | `freezeAccount` | FROZEN (reddedilir, `R-5.1`) | İstisna atılmadı, tekrar FROZEN yapıldı | ✘ (`H-06`) |
| ST-06 (`hesap_donduruldutanAktife`) | FROZEN | `unfreezeAccount` | ACTIVE (bakiye korunur) | ACTIVE (bakiye korundu) | ✔ |
| ST-07 (`hesap_dondurulmusHesapKapatma_bakiyeSifirsa`) | FROZEN (bakiye = 0) | `closeAccount` | CLOSED | CLOSED | ✔ |
| ST-08 (`hesap_dondurulmusHesapBakiyeliKapatilamaz`) | FROZEN (bakiye ≠ 0) | `closeAccount` | FROZEN (reddedilir, `R-7.2`) | İstisna atılmadı, CLOSED oldu | ✘ (`H-05`) |
| ST-09 (`hesap_kapaliHesapDondurulamaz`) | CLOSED | `freezeAccount` | CLOSED (reddedilir) | `InvalidAccountStateException`, CLOSED | ✔ |
| ST-10 (`hesap_kapaliHesapYenidenAcilamaz`) | CLOSED | `unfreezeAccount` | CLOSED (reddedilir) | `InvalidAccountStateException`, CLOSED | ✔ |
| ST-11 (`hesap_kapaliHesapTekrarKapatilamaz`) | CLOSED | `closeAccount` | CLOSED (reddedilir) | `InvalidAccountStateException`, CLOSED | ✔ |

---

## 3. Beyaz Kutu Test Sonuçları

Beyaz kutu testleri `src/test/java/tr/edu/sakarya/bil002/whitebox/AccountServiceWhiteBoxTest.java` sınıfında (**12 test:** 8 geçen, 4 `@Tag("hata")` kırmızı) yazılmıştır. Kapsama verileri `docs/kapsama/jacoco.csv` dosyasından alınmıştır.

![JaCoCo](img/jacoco.png)

- **Branch Coverage (`tr.edu.sakarya.bil002.service`):** **%96,43** (`54 / 56` dal — `AccountService`: `48 / 48` = `%100,0`; `TransactionService`: `6 / 8` = `%75,0`) — hedef ≥ `%80` aşılmıştır.
- **Statement (Line) Coverage (`tr.edu.sakarya.bil002.service`):** **%100,0** (`134 / 134` satır — `AccountService`: `109 / 109`; `TransactionService`: `25 / 25`).

| Metot | Dal (koşul) | Test Metodu | Kapsandı mı? |
|-------|-------------|-------------|--------------|
| `AccountService.createAccount` | `ownerName == null` / `isBlank()` / geçerli | `createAccount_nullAd_reddedilmeli`, `AccountServiceBlackBoxTest.createAccount_bosIsim_reddedilmeli` | Evet |
| `AccountService.createAccount` | `accountType` STANDARD / PREMIUM / geçersiz, `initialBalance == null` / non-null | `AccountServiceBlackBoxTest.createAccount_*` | Evet |
| `AccountService.findAccount` / `getAccount` / `getAllAccounts` | Hesap var / yok (`Optional` dolu/boş, `AccountNotFoundException`) | `findAccount_getAccount_getAllAccounts_dallar` | Evet |
| `AccountService.deposit` | `amount == null`, `amount < 0`, `requireActive`, `checkDepositLimit` (STANDARD & PREMIUM) | `depsitVeWithdraw_nullVeNegatifTutar_reddedilmeli`, `deposit_reddedilenIslem_failedKayitOlusturmali` (`@Tag("hata")`, `H-12`), `AccountServiceBlackBoxTest.deposit_*` | Evet |
| `AccountService.withdraw` | `amount == null`, `amount <= 0`, `ensureSufficientBalance`, `checkDailyWithdrawalLimit` (STANDARD & PREMIUM, geçerli & aşım) | `depsitVeWithdraw_nullVeNegatifTutar_reddedilmeli`, `withdraw_gunlukLimitKontrol_standart`, `withdraw_gunlukLimitKontrol_premium`, `withdraw_dunkuCekimBugununLimitineDahilOlmamali` (`@Tag("hata")`, `H-11`) | Evet |
| `AccountService.transfer` | `amount == null`, `amount <= 0`, `validateTransferParties`, `source.getBalance() < amount` | `transfer_nullVeSifirTutar_reddedilmeli`, `AccountServiceBlackBoxTest.transfer_*` | Evet |
| `AccountService.freezeAccount` / `unfreezeAccount` / `closeAccount` | Durum koşulları (`CLOSED`, `!= FROZEN`) | `AccountServiceBlackBoxTest.hesap_*` | Evet |
| `AccountService.calculateInterest` | `requireActive` (ACTIVE & FROZEN), `PREMIUM` vs `STANDARD` faiz oranı | `calculateInterest_dondurulmusHesap_reddedilmeli`, `calculateInterest_standartHesap_dogruFaiz` (`@Tag("hata")`, `H-10`), `calculateInterest_premiumHesap_dogruFaiz` (`@Tag("hata")`, `H-10`) | Evet |
| `AccountService.getTransactionHistory` | Mevcut hesap / olmayan hesap (`AccountNotFoundException`) | `getTransactionHistory_gecmisVeOlmayanHesap` | Evet |
| `TransactionService.getDailyWithdrawalTotal` | Tüm çekimlerin toplanması (tarih filtresi yokluğu kanıtlandı) | `withdraw_dunkuCekimBugununLimitineDahilOlmamali` (`@Tag("hata")`, `H-11`) | Evet |
| `TransactionService.getSummary` | `for (Transaction tx : transactions)` ve `tx.getType() == DEPOSIT` | `AccountSummaryTddTest.getAccountSummary_yatirmaVeCekmeSonrasi_dogruOzetDonmeli` | Evet |
| `TransactionService.getSummary` (`satır 48`) | `if (tx.getStatus() == TransactionStatus.SUCCESS)` → **`false` dalı** | — | **Hayır (1/2)** |
| `TransactionService.getSummary` (`satır 51`) | `else if (tx.getType() == TransactionType.WITHDRAWAL)` → **`false` dalı** | — | **Hayır (1/2)** |

**Kapsanamayan 2 dalın açıklaması (`TransactionService.java`):**

1. **`TransactionService.java:48` (`tx.getStatus() == TransactionStatus.SUCCESS` → `false`):** Uygulama reddedilen yatırma/çekme denemelerinde hiçbir zaman `FAILED` işlem kaydı üretmediği için (`H-12`), veritabanına doğrudan yapay kayıt eklenmedikçe normal uygulama akışından bu dala erişilemez.
2. **`TransactionService.java:51` (`tx.getType() == TransactionType.WITHDRAWAL` → `false`):** `AccountSummaryTddTest` yalnızca `DEPOSIT` ve `WITHDRAWAL` işlemleri sonrası özeti doğruladığı için `TRANSFER` veya `INTEREST` tipinde bir kayıt üzerinden bu `else if` koşulunun `false` dalı tetiklenmemiştir.

---

## 4. TDD Uygulaması

`src/main` altındaki mevcut kasıtlı hatalar değiştirilmeden, yalnızca yeni bir özellik için **Red → Green → Refactor** döngüsü ayrı commit'lerle uygulanmıştır.

- **Özellik:** `GET /api/accounts/{accountNumber}/summary` — bir hesabın toplam yatırılan tutarını (`totalDeposited`), toplam çekilen tutarını (`totalWithdrawn`) ve işlem sayısını (`transactionCount`) JSON olarak döndürür; hesap yoksa `404 Not Found` döner.
- **Kırmızı (Red):** `src/test/java/tr/edu/sakarya/bil002/integration/AccountSummaryTddTest.java` eklendi (`getAccountSummary_yatirmaVeCekmeSonrasi_dogruOzetDonmeli` ve `getAccountSummary_olmayanHesap_404Donmeli`). `/api/accounts/{no}/summary` uç noktası henüz tanımlı olmadığı için `GET /api/accounts/{no}/summary` isteği HTTP `404` döndü ve `status().isOk()` beklentisi başarısız oldu (`Status expected:<200> but was:<404>`).
- **Yeşil (Green):** `AccountSummaryResponse` DTO'su ve `AccountController.getSummary` uç noktası eklenerek her iki testin de geçmesi sağlandı (`200 OK` + beklenen JSON alanları; olmayan hesapta `404 Not Found`).
- **Yeniden düzenleme (Refactor):** Özet hesaplama mantığı `AccountController`'dan çıkarılarak `TransactionService.getSummary(String accountNumber)` metoduna taşındı ve `AccountService.getAccountSummary(String accountNumber)` üzerinden çağrıldı; katman ayrımı (Controller → Service → TransactionService) sağlandı ve testler yeşil kaldı.
- **İlgili commit'ler:**
  - `1e4e326` — `test(red): hesap ozeti icin basarisiz test` (`AccountSummaryTddTest.java`, kırmızı CI)
  - `28d573f` — `feat(green): hesap ozeti endpoint'i` (`AccountController.java`, `AccountSummaryResponse.java`, yeşil CI)
  - `c529f8b` — `refactor: ozet hesaplamasini TransactionService'e tasi` (`AccountController.java`, `AccountService.java`, `TransactionService.java`, yeşil CI)

---

## 5. BDD Senaryoları

`src/test/resources/features/` altında örnek dosya (`ornek_senaryo.feature`) hariç **5 yeni `.feature` dosyası** yazılmıştır. Adım tanımları `tr.edu.sakarya.bil002.bdd` paketindedir (`HesapAcmaAdimlari`, `ParaCekmeAdimlari`, `TransferAdimlari`, `HesapDurumuAdimlari`, `FaizHesaplamaAdimlari` + mevcut `ParaYatirmaAdimlari`). Toplam **33 senaryo çalıştırması** (24 geçen, 9 `@hata` kırmızı) vardır.

| Feature Dosyası | Senaryo Sayısı | Açıklama | Sonuç |
|-----------------|----------------|----------|-------|
| `ornek_senaryo.feature` *(örnek)* | 2 (`2 Scenario`) | Geçerli para yatırma ve dondurulmuş hesaba para yatırma reddi | 2 ✔ |
| `hesap_acma.feature` | 7 (`2 Scenario Outline` [3+3 `Examples`] + `1 @hata Scenario`) | Geçerli/geçersiz bilgilerle hesap açma, negatif başlangıç bakiyesi reddi | 6 ✔, 1 ✘ (`@hata`: `H-07`) |
| `para_cekme.feature` | 7 (`2 Scenario Outline` [2+3 `Examples`] + `2 @hata Scenario`) | Geçerli çekim, yetersiz bakiye/limit/0 TL reddi, tam bakiye çekimi, FROZEN hesaptan çekim | 5 ✔, 2 ✘ (`@hata`: `H-02`, `H-08`) |
| `transfer.feature` | 6 (`1 Scenario Outline` [2 `Examples`] + `2 Scenario` + `2 @hata Scenario`) | Aktif hesaplar arası transfer (kısmi + tam bakiye), yetersiz bakiye, FROZEN kaynak/hedef, aynı hesaba transfer | 4 ✔, 2 ✘ (`@hata`: `H-03`, `H-04`) |
| `hesap_durumu.feature` | 5 (`3 Scenario` + `2 @hata Scenario`) | Dondurma/çözme, 0 bakiyeli kapatma, kapalı hesabı açma reddi, bakiyeli kapatma, tekrar dondurma | 3 ✔, 2 ✘ (`@hata`: `H-05`, `H-06`) |
| `faiz_hesaplama.feature` | 6 (`4 Scenario` + `1 @hata Scenario Outline` [2 `Examples`]) | Tam bölünebilen/0 bakiyede faiz, FROZEN/CLOSED hesapta red, STANDARD/PREMIUM kuruşlu aylık faiz | 4 ✔, 2 ✘ (`@hata`: `H-10`) |
| **Toplam** | **33 çalıştırma** (5 yeni dosyada 31) | Tüm temel iş akışları ve kural ihlalleri iş diliyle kapsandı | **24 ✔, 9 ✘ (`@hata`)** |

---

## 6. Entegrasyon ve API Testleri

HTTP katmanından veritabanına kadar tüm uç noktalar `src/test/java/tr/edu/sakarya/bil002/integration/AccountControllerIntegrationTest.java` (**16 test:** 15 geçen, 1 `@Tag("hata")` kırmızı) ve `AccountSummaryTddTest.java` (**2 test**, geçen) sınıflarında `MockMvc` ile durum kodu + `jsonPath` doğrulamalarıyla test edilmiştir.

| Test ID | Metot | Endpoint | Beklenen Kod | Gerçekleşen Kod | Sonuç |
|---------|-------|----------|--------------|-----------------|-------|
| API-01 (`createAccount_gecerliIstek_201Donmeli`) | `POST` | `/api/accounts` (geçerli JSON) | `201` | `201` | ✔ |
| API-02 (`createAccount_bosIsim_400Donmeli`) | `POST` | `/api/accounts` (boş `ownerName`) | `400` | `400` | ✔ |
| API-03 (`getAllAccounts_200Donmeli`) | `GET` | `/api/accounts` | `200` | `200` | ✔ |
| API-04 (`getAccount_mevcutHesap_200Donmeli`) | `GET` | `/api/accounts/{accountNumber}` (mevcut) | `200` | `200` | ✔ |
| API-05 (`getAccount_bulunamayan_404Donmeli`) | `GET` | `/api/accounts/0000000000` (mevcut değil) | `404` | `200` (`null` gövde) | ✘ (`H-13`) |
| API-06 (`deposit_aktifHesap_200Donmeli`) | `POST` | `/api/accounts/{no}/deposit` (500 TL) | `200` | `200` | ✔ |
| API-07 (`deposit_limitAsimi_422Donmeli`) | `POST` | `/api/accounts/{no}/deposit` (15.000 TL) | `422` | `422` | ✔ |
| API-08 (`withdraw_aktifHesap_200Donmeli`) | `POST` | `/api/accounts/{no}/withdraw` (300 TL) | `200` | `200` | ✔ |
| API-09 (`withdraw_yetersizBakiye_422Donmeli`) | `POST` | `/api/accounts/{no}/withdraw` (250 TL > 100 TL) | `422` | `422` | ✔ |
| API-10 (`freeze_aktifVeKapaliHesap_200Ve409Donmeli`) | `POST` | `/api/accounts/{no}/freeze` (aktif / kapalı) | `200` / `409` | `200` / `409` | ✔ |
| API-11 (`unfreeze_dondurulmusVeAktifHesap_200Ve409Donmeli`) | `POST` | `/api/accounts/{no}/unfreeze` (FROZEN / ACTIVE) | `200` / `409` | `200` / `409` | ✔ |
| API-12 (`close_sifirBakiyeVeZatenKapali_200Ve409Donmeli`) | `POST` | `/api/accounts/{no}/close` (0 bakiye / kapalı) | `200` / `409` | `200` / `409` | ✔ |
| API-13 (`interest_aktifVeDondurulmusHesap_200Ve409Donmeli`) | `POST` | `/api/accounts/{no}/interest` (ACTIVE / FROZEN) | `200` / `409` | `200` / `409` | ✔ |
| API-14 (`getTransactions_mevcutVeOlmayanHesap_200Ve404Donmeli`) | `GET` | `/api/accounts/{no}/transactions` (mevcut / yok) | `200` / `404` | `200` / `404` | ✔ |
| API-15 (`transfer_basariliVeYetersizBakiye_200Ve422Donmeli`) | `POST` | `/api/transactions/transfer` (geçerli / yetersiz) | `200` / `422` | `200` / `422` | ✔ |
| API-16 (`getTransactionsAlternatifYol_200Ve404Donmeli`) | `GET` | `/api/transactions/{no}` (mevcut / yok) | `200` / `404` | `200` / `404` | ✔ |
| API-17 (`AccountSummaryTddTest`) | `GET` | `/api/accounts/{no}/summary` (mevcut / yok) | `200` / `404` | `200` / `404` | ✔ |

### Postman Koleksiyonu ve Canlı Servis Doğrulaması

- **Koleksiyon:** `docs/postman/bankaccount.postman_collection.json` (**20 istek**, `{{baseUrl}}`, `hesapNo`, `hedefHesapNo` ortam değişkenleri ve `pm.test(...)` doğrulamaları).
- **Canlı servis hedefi:** `https://lab.mykucukkara.com/s/<TOKEN>`
- **Sonuç:** **33 / 34 assertion geçti**, ortalama yanıt süresi **154 ms**. Tek başarısız assertion, olmayan hesap sorgusunda `404 Not Found` yerine `200 OK` + `null` dönen **`H-13`** hatasıdır.

![Postman canlı](img/postman_canli.png)

---

## 7. Performans Testi Sonuçları

Yük testi `performans/bankaccount-yuk-testi.jmx` planı ile Apache JMeter kullanılarak canlı servis (`https://lab.mykucukkara.com/s/<TOKEN>`) üzerinde **50 eşzamanlı kullanıcı**, **60 saniye** boyunca aynı hesaba `10 TL` para yatırma (`POST /deposit`) ve bakiye sorgulama (`GET /api/accounts/{no}`) senaryosuyla koşulmuştur. Metrikler `performans/sonuclar/html-rapor/statistics.json` dosyasından alınmıştır.

![JMeter](../performans/sonuclar/jmeter_rapor.png)

| Senaryo | Kullanıcı Sayısı | Ort. Yanıt Süresi (ms) | 90p (ms) | Throughput (istek/sn) | Hata % |
|---------|------------------|------------------------|----------|-----------------------|--------|
| Para Yatirma - 10 TL (`13.281` istek) | 50 | 109,94 | 121,00 | 221,35 | %0,00 |
| Bakiye Sorgulama (`13.261` istek) | 50 | 106,94 | 117,00 | 222,63 | %0,00 |
| **Toplam (`26.542` istek)** | **50** | **108,44** | **116,00** | **442,23** | **%0,00** |

*(Ek persentiller — Toplam: 95p `123,00 ms`, 99p `151,00 ms`, min `94 ms`, maks `1.335 ms`.)*

### Performans ve Eşzamanlılık Yorumu

- **Darboğaz değerlendirmesi:** 50 eşzamanlı kullanıcı altında ortalama yanıt süresi `108,44 ms`, 90. persentil `116,00 ms` ve toplam throughput `442,23 istek/sn` olarak ölçülmüştür. HTTP düzeyinde tek bir hata bile oluşmamış (`%0,00`) ve belirgin bir yanıt süresi darboğazı görülmemiştir.
- **Eşzamanlılık hatası (`H-14` — Race Condition / Lost Update):** HTTP yanıtları %100 başarılı (`200 OK`) görünmesine rağmen, test sonunda ciddi bir **veri tutarlılığı (para kaybı) hatası** ortaya çıkmıştır:
  - `13.281` başarılı `10 TL` yatırma işlemi sonucunda beklenen bakiye **`132.810,00 TL`** olmalıdır.
  - Test sonrası sorgulanan gerçek bakiye **`94.330,00 TL`** çıkmıştır.
  - **Kayıp tutar:** **`38.480,00 TL` (`%28,97` kayıp)**.
  - **Kök neden:** `AccountService.deposit` (`satır 86`: `account.setBalance(account.getBalance() + amount)`) oku-değiştir-yaz (read-modify-write) işlemini iyimser (`@Version`) veya kötümser (`PESSIMISTIC_WRITE`) kilitleme olmadan yapmaktadır; aynı anda okuyan iş parçacıkları birbirlerinin güncellemelerini ezmektedir.

---

## 8. CI/CD Pipeline

Pipeline `.github/workflows/ci.yml` dosyasında tanımlıdır (`main` ve `develop` dallarına her `push` ve `pull_request` ile tetiklenir).

- **Adımlar:** Java 17 (Temurin) kurulumu → Maven önbelleği → `mvn -B checkstyle:check` → `mvn -B compile` → `mvn -B test -DexcludedGroups=hata` (zorunlu yeşil adım) → `mvn -B test -Dgroups=hata` (`continue-on-error: true`, kırmızı olması beklenir, pipeline'ı bozmaz) → GitHub Actions `Summary` sayfasına `@hata` özeti yazdırma → `mvn -B jacoco:report` → JaCoCo, Surefire ve Checkstyle raporlarının artifact olarak yüklenmesi.
- **Doğrulanmış yerel ve CI sonuçları:**
  - `mvn checkstyle:check`: **0 ihlal**
  - `mvn test -DexcludedGroups=hata`: **78 test, 0 hata** (`BlackBox 29`, `WhiteBox 8`, `Integration 15`, `TDD 2`, `Cucumber 24`)
  - `mvn test -Dgroups=hata`: **26 test, 26 kırmızı** (`BlackBox 12`, `WhiteBox 4`, `Integration 1`, `Cucumber 9`)
  - GitHub Actions CI son koşumu **YEŞİL** (`@hata` özeti: Toplam 26, Hatayı yakalayan 26, Geçen 0).

![CI](img/ci-pipeline.png)

---

## 9. Bulunan Hatalar

### Özet Hata Tablosu

| Hata No | Açıklama | Hangi Teknikle Bulundu | Etki Seviyesi |
|---------|----------|------------------------|---------------|
| H-01 | 0 TL para yatırma kabul ediliyor (`AccountService.java:80`) | Kara Kutu (EP, BVA) | Orta |
| H-02 | Hesaptaki tam bakiye çekilemiyor (`AccountService.java:207`) | Kara Kutu (BVA), BDD | Yüksek |
| H-03 | Hedef hesap `FROZEN` veya `CLOSED` iken transfer yapılabiliyor (`AccountService.java:200`) | Statik Analiz (PMD), Kara Kutu (Karar Tablosu), BDD | Yüksek |
| H-04 | Aynı hesaptan aynı hesaba transfer yapılabiliyor (`AccountService.java:200`) | Kara Kutu (Karar Tablosu), BDD | Orta |
| H-05 | Bakiyesi sıfır olmayan (`ACTIVE`/`FROZEN`) hesap kapatılabiliyor (`AccountService.java:158`) | Kara Kutu (Durum Geçişi), BDD | Kritik |
| H-06 | Zaten `FROZEN` olan hesap tekrar dondurulabiliyor (`AccountService.java:136`) | Kara Kutu (Durum Geçişi), BDD | Yüksek |
| H-07 | Negatif başlangıç bakiyesiyle hesap açılabiliyor (`AccountService.java:53`) | Kara Kutu (EP), BDD | Yüksek |
| H-08 | `FROZEN` hesaptan para çekilebiliyor (`AccountService.java:94–107`) | Kara Kutu (EP), BDD | Yüksek |
| H-09 | `PREMIUM` günlük çekim limiti tam 20.000,00 TL reddediliyor (`AccountService.java:223`) | Kara Kutu (BVA) | Orta |
| H-10 | Aylık faiz hesabında tam sayı bölmesi kuruşları yutuyor (`AccountService.java:172`) | Statik Analiz (SpotBugs), Beyaz Kutu, BDD | Kritik |
| H-11 | Günlük çekim limiti tarih filtresi olmadan tüm zamanları topluyor (`TransactionService.java:60–67`) | Beyaz Kutu | Yüksek |
| H-12 | Reddedilen yatırma/çekme denemelerinde `FAILED` işlem kaydı oluşturulmuyor (`AccountService.java:78–107`) | Beyaz Kutu | Orta |
| H-13 | Olmayan hesap sorgusunda `404` yerine `200 OK` + `null` dönüyor (`AccountController.java:48–52`) | API/Entegrasyon (`MockMvc`), Postman/Canlı Servis | Orta |
| H-14 | Eşzamanlı para yatırmada yarış durumu / kayıp güncelleme (`AccountService.java:86`) | Performans / Yük Testi (JMeter — Canlı Servis) | Kritik |

---

### Ayrıntılı Hata Kayıtları

#### H-01
| Alan | Bilgi |
|------|-------|
| **Hata No** | H-01 |
| **Açıklama** | 0 TL tutarında para yatırma işlemi reddedilmek yerine kabul edilmektedir (`AccountService.java:80` — `amount < 0` kontrolü `0`'ı dışlamıyor). |
| **İhlal edilen gereksinim** | `R-2.2` |
| **Yeniden üretme adımları** | 1. 100 TL bakiyeli `ACTIVE` `STANDARD` hesap açılır. 2. `deposit(accountNumber, 0.0)` çağrılır. |
| **Beklenen / Gerçekleşen** | **Beklenen:** `IllegalArgumentException` (`400 Bad Request`) ile reddedilmeli. **Gerçekleşen:** İşlem başarılı sayılır, istisna fırlatılmaz. |
| **Yakalayan test** | `AccountServiceBlackBoxTest.deposit_sifirMiktar_reddedilmeli`, `AccountServiceBlackBoxTest.deposit_sifirTL_sinirDegeri` |
| **Hangi teknikle bulundu** | Kara Kutu (EP, BVA) |
| **Etki seviyesi** | Orta |

#### H-02
| Alan | Bilgi |
|------|-------|
| **Hata No** | H-02 |
| **Açıklama** | Hesaptaki bakiyenin tamamı çekilmeye çalışıldığında işlem reddedilmektedir (`AccountService.java:207` — `amount >= account.getBalance()`). |
| **İhlal edilen gereksinim** | `R-3.4` |
| **Yeniden üretme adımları** | 1. 300 TL bakiyeli `ACTIVE` `STANDARD` hesap açılır. 2. `withdraw(accountNumber, 300.0)` çağrılır. |
| **Beklenen / Gerçekleşen** | **Beklenen:** Çekim başarılı olmalı ve bakiye `0,0` TL olmalıdır. **Gerçekleşen:** `InsufficientBalanceException` (`422`) fırlatılır. |
| **Yakalayan test** | `AccountServiceBlackBoxTest.withdraw_tamBakiye_cekilebilmeli`; `para_cekme.feature` → *"Bakiyenin tamamı çekilebilmeli"* |
| **Hangi teknikle bulundu** | Kara Kutu (BVA), BDD |
| **Etki seviyesi** | Yüksek |

#### H-03
| Alan | Bilgi |
|------|-------|
| **Hata No** | H-03 |
| **Açıklama** | Hedef hesap `FROZEN` veya `CLOSED` durumdayken transfer işlemi yapılabilmektedir (`AccountService.java:200` — `validateTransferParties` içinde `target` parametresi hiç kontrol edilmiyor). |
| **İhlal edilen gereksinim** | `R-4.3` |
| **Yeniden üretme adımları** | 1. İki `ACTIVE` hesap açılır (kaynak 500 TL, hedef 100 TL veya 0 TL). 2. Hedef hesap dondurulur (`FROZEN`) veya kapatılır (`CLOSED`). 3. Kaynaktan hedefe transfer çağrılır. |
| **Beklenen / Gerçekleşen** | **Beklenen:** `InvalidAccountStateException` (`409 Conflict`) ile reddedilmeli, bakiyeler değişmemeli. **Gerçekleşen:** Transfer tamamlanır, kapalı/dondurulmuş hedef hesabın bakiyesi artar. |
| **Yakalayan test** | `AccountServiceBlackBoxTest.transfer_hedefDondurulmus_reddedilmeli`, `AccountServiceBlackBoxTest.transfer_hedefKapali_reddedilmeli`; `transfer.feature` → *"Dondurulmuş hedef hesaba transfer reddedilmeli"* |
| **Hangi teknikle bulundu** | Statik Analiz (PMD `UnusedFormalParameter`), Kara Kutu (Karar Tablosu), BDD |
| **Etki seviyesi** | Yüksek |

#### H-04
| Alan | Bilgi |
|------|-------|
| **Hata No** | H-04 |
| **Açıklama** | Bir hesaptan aynı hesaba (`fromAccount == toAccount`) transfer yapılmasına izin verilmektedir (`AccountService.java:200`). |
| **İhlal edilen gereksinim** | `R-4.4` |
| **Yeniden üretme adımları** | 1. 500 TL bakiyeli `ACTIVE` hesap açılır. 2. `transfer(hesapNo, hesapNo, 200.0)` çağrılır. |
| **Beklenen / Gerçekleşen** | **Beklenen:** `IllegalArgumentException` (`400 Bad Request`) ile reddedilmeli. **Gerçekleşen:** İstisna fırlatılmaz, işlem gerçekleşir. |
| **Yakalayan test** | `AccountServiceBlackBoxTest.transfer_ayniHesap_reddedilmeli`; `transfer.feature` → *"Aynı hesaba transfer reddedilmeli"* |
| **Hangi teknikle bulundu** | Kara Kutu (Karar Tablosu), BDD |
| **Etki seviyesi** | Orta |

#### H-05
| Alan | Bilgi |
|------|-------|
| **Hata No** | H-05 |
| **Açıklama** | Bakiyesi sıfır olmayan `ACTIVE` veya `FROZEN` hesaplar kapatılabilmektedir (`AccountService.java:158` — bakiye kontrolü eksik). |
| **İhlal edilen gereksinim** | `R-7.2` |
| **Yeniden üretme adımları** | 1. 100 TL bakiyeli `ACTIVE` (veya dondurulmuş `FROZEN`) hesap oluşturulur. 2. `closeAccount(accountNumber)` çağrılır. |
| **Beklenen / Gerçekleşen** | **Beklenen:** `InvalidAccountStateException` (`409 Conflict`) ile reddedilmeli, hesap durumu değişmemeli. **Gerçekleşen:** Hesap `CLOSED` olur ve içindeki 100 TL erişilemez hale gelir (para kaybı). |
| **Yakalayan test** | `AccountServiceBlackBoxTest.hesap_aktifHesapBakiyeliKapatilamaz`, `AccountServiceBlackBoxTest.hesap_dondurulmusHesapBakiyeliKapatilamaz`; `hesap_durumu.feature` → *"Bakiyesi olan hesap kapatılamaz"* |
| **Hangi teknikle bulundu** | Kara Kutu (Durum Geçişi), BDD |
| **Etki seviyesi** | Kritik |

#### H-06
| Alan | Bilgi |
|------|-------|
| **Hata No** | H-06 |
| **Açıklama** | Zaten `FROZEN` durumdaki bir hesap tekrar dondurulabilmektedir (`AccountService.java:136` yalnızca `CLOSED` kontrolü yapıyor). |
| **İhlal edilen gereksinim** | `R-5.1` |
| **Yeniden üretme adımları** | 1. 100 TL bakiyeli hesap açılır ve `freezeAccount` ile dondurulur. 2. Aynı hesapta `freezeAccount` ikinci kez çağrılır. |
| **Beklenen / Gerçekleşen** | **Beklenen:** `InvalidAccountStateException` (`409 Conflict`) ile reddedilmeli. **Gerçekleşen:** İstisna atılmadan başarılı döner. |
| **Yakalayan test** | `AccountServiceBlackBoxTest.hesap_dondurulmusHesapTekrarDondurulemez`; `hesap_durumu.feature` → *"Zaten dondurulmuş hesap tekrar dondurulamaz"* |
| **Hangi teknikle bulundu** | Kara Kutu (Durum Geçişi), BDD |
| **Etki seviyesi** | Yüksek |

#### H-07
| Alan | Bilgi |
|------|-------|
| **Hata No** | H-07 |
| **Açıklama** | Negatif başlangıç bakiyesiyle hesap açılabilmektedir (`AccountService.java:53` negatif kontrolü yapmıyor). |
| **İhlal edilen gereksinim** | `R-1.4` |
| **Yeniden üretme adımları** | 1. `createAccount("Ali", "STANDARD", -10.0)` (veya `-100.0`) çağrılır. |
| **Beklenen / Gerçekleşen** | **Beklenen:** `IllegalArgumentException` (`400 Bad Request`) ile reddedilmeli. **Gerçekleşen:** Negatif bakiyeli `ACTIVE` hesap oluşturulur. |
| **Yakalayan test** | `AccountServiceBlackBoxTest.createAccount_negatifBaslangicBakiyesi_reddedilmeli`; `hesap_acma.feature` → *"Negatif başlangıç bakiyesi ile hesap açılamaz"* |
| **Hangi teknikle bulundu** | Kara Kutu (EP), BDD |
| **Etki seviyesi** | Yüksek |

#### H-08
| Alan | Bilgi |
|------|-------|
| **Hata No** | H-08 |
| **Açıklama** | `FROZEN` durumdaki hesaptan para çekilebilmektedir (`AccountService.java:94–107` — `withdraw` içinde `requireActive(account)` çağrısı eksiktir). |
| **İhlal edilen gereksinim** | `R-3.3` |
| **Yeniden üretme adımları** | 1. 100 TL (veya 500 TL) bakiyeli hesap açılır ve dondurulur. 2. `withdraw(accountNumber, 50.0)` çağrılır. |
| **Beklenen / Gerçekleşen** | **Beklenen:** `InvalidAccountStateException` (`409 Conflict`) ile reddedilmeli, bakiye değişmemeli. **Gerçekleşen:** Para çekilir ve bakiye düşer. |
| **Yakalayan test** | `AccountServiceBlackBoxTest.withdraw_dondurulmusHesap_reddedilmeli`; `para_cekme.feature` → *"Dondurulmuş hesaptan para çekilemez"* |
| **Hangi teknikle bulundu** | Kara Kutu (EP), BDD |
| **Etki seviyesi** | Yüksek |

#### H-09
| Alan | Bilgi |
|------|-------|
| **Hata No** | H-09 |
| **Açıklama** | `PREMIUM` hesapta günlük çekim limiti tam `20.000,00 TL` çekilmek istendiğinde reddedilmektedir (`AccountService.java:223` — `total >= PREMIUM_DAILY_WITHDRAWAL_LIMIT`). |
| **İhlal edilen gereksinim** | `R-3.5` (ve Bölüm 3 kapsayıcı limit kuralı) |
| **Yeniden üretme adımları** | 1. 25.000 TL bakiyeli `ACTIVE` `PREMIUM` hesap açılır. 2. `withdraw(accountNumber, 20000.0)` çağrılır. |
| **Beklenen / Gerçekleşen** | **Beklenen:** Çekim başarılı olmalı ve bakiye `5.000,00` TL olmalıdır. **Gerçekleşen:** `LimitExceededException` (`422`) fırlatılır. |
| **Yakalayan test** | `AccountServiceBlackBoxTest.withdraw_premiumGunlukLimit_20000TL_gecerli` |
| **Hangi teknikle bulundu** | Kara Kutu (BVA) |
| **Etki seviyesi** | Orta |

#### H-10
| Alan | Bilgi |
|------|-------|
| **Hata No** | H-10 |
| **Açıklama** | Aylık faiz hesabında tam sayı bölmesi (`account.getBalance().longValue() * annualRate / 100 / 12`, `AccountService.java:172`) yapıldığı için kuruş kısmı kaybolmaktadır. |
| **İhlal edilen gereksinim** | `R-8.3` |
| **Yeniden üretme adımları** | 1. 1.000 TL bakiyeli `STANDARD` ve `PREMIUM` hesaplar açılır. 2. Her ikisi için `calculateInterest(accountNumber)` çağrılır. |
| **Beklenen / Gerçekleşen** | **Beklenen:** `STANDARD` → `2,50 TL` (bakiye `1.002,50`); `PREMIUM` → `4,17 TL` (bakiye `1.004,17`). **Gerçekleşen:** `STANDARD` → `2,00 TL` (`1.002,00`); `PREMIUM` → `4,00 TL` (`1.004,00`). |
| **Yakalayan test** | `AccountServiceWhiteBoxTest.calculateInterest_standartHesap_dogruFaiz`, `AccountServiceWhiteBoxTest.calculateInterest_premiumHesap_dogruFaiz`; `faiz_hesaplama.feature` → *"Kuruşlu aylık faiz kuruşa yuvarlanarak eklenmeli"* |
| **Hangi teknikle bulundu** | Statik Analiz (SpotBugs `ICAST_IDIV_CAST_TO_DOUBLE`), Beyaz Kutu, BDD |
| **Etki seviyesi** | Kritik |

#### H-11
| Alan | Bilgi |
|------|-------|
| **Hata No** | H-11 |
| **Açıklama** | Günlük çekim limiti sorgusu tarih filtresi olmadan tüm zamanların başarılı çekimlerini toplamaktadır (`TransactionService.java:60–67`), bu nedenle limit ertesi gün sıfırlanmaz. |
| **İhlal edilen gereksinim** | `G-6`, `R-3.5` (Bölüm 3) |
| **Yeniden üretme adımları** | 1. 10.000 TL bakiyeli `STANDARD` hesap açılır. 2. Dün tarihli (`minusDays(1)`) `4.000 TL` `SUCCESS` `WITHDRAWAL` kaydı eklenir. 3. Bugün `withdraw(accountNumber, 3000.0)` çağrılır. |
| **Beklenen / Gerçekleşen** | **Beklenen:** Dünkü çekim bugünün limitine sayılmamalı, `3.000 TL` çekilip bakiye `7.000 TL` olmalıdır. **Gerçekleşen:** Toplam `7.000 > 5.000` hesaplanarak `LimitExceededException` fırlatılır. |
| **Yakalayan test** | `AccountServiceWhiteBoxTest.withdraw_dunkuCekimBugununLimitineDahilOlmamali` |
| **Hangi teknikle bulundu** | Beyaz Kutu |
| **Etki seviyesi** | Yüksek |

#### H-12
| Alan | Bilgi |
|------|-------|
| **Hata No** | H-12 |
| **Açıklama** | Reddedilen para yatırma (ve para çekme) denemelerinde `FAILED` durumunda işlem kaydı oluşturulmamaktadır (`AccountService.java:78–107`). |
| **İhlal edilen gereksinim** | `R-2.7`, `R-3.8` (Bölüm 6) |
| **Yeniden üretme adımları** | 1. 100 TL bakiyeli `STANDARD` hesap açılır. 2. Limit aşan `deposit(accountNumber, 15000.0)` çağrılır (`LimitExceededException` beklenir). 3. `getTransactionHistory(accountNumber)` sorgulanır. |
| **Beklenen / Gerçekleşen** | **Beklenen:** İşlem geçmişinde `DEPOSIT` tipinde, `FAILED` durumunda 1 kayıt bulunmalıdır. **Gerçekleşen:** İşlem geçmişi boştur (`isEmpty() == true`). |
| **Yakalayan test** | `AccountServiceWhiteBoxTest.deposit_reddedilenIslem_failedKayitOlusturmali` |
| **Hangi teknikle bulundu** | Beyaz Kutu |
| **Etki seviyesi** | Orta |

#### H-13
| Alan | Bilgi |
|------|-------|
| **Hata No** | H-13 |
| **Açıklama** | Mevcut olmayan hesap sorgulandığında `404 Not Found` yerine `200 OK` ve `null` gövde dönmektedir (`AccountController.java:48–52`). |
| **İhlal edilen gereksinim** | `R-10.2` |
| **Yeniden üretme adımları** | 1. `GET /api/accounts/0000000000` isteği gönderilir. |
| **Beklenen / Gerçekleşen** | **Beklenen:** HTTP `404 Not Found` ve JSON hata gövdesi. **Gerçekleşen:** HTTP `200 OK` ve `null` yanıt gövdesi. |
| **Yakalayan test** | `AccountControllerIntegrationTest.getAccount_bulunamayan_404Donmeli`; Postman koleksiyonu (olmayan hesap sorgusu) |
| **Hangi teknikle bulundu** | API / Entegrasyon (`MockMvc`), Postman / Canlı Servis |
| **Etki seviyesi** | Orta |

#### H-14
| Alan | Bilgi |
|------|-------|
| **Hata No** | H-14 |
| **Açıklama** | Aynı hesaba eşzamanlı para yatırma isteklerinde yarış durumu (race condition / lost update) oluşmakta ve bakiye ciddi oranda eksik kalmaktadır (`AccountService.java:86`). |
| **İhlal edilen gereksinim** | `G-4`, `G-5` (bakiye tutarlılığı / eşzamanlılık), `R-2.5` (başarılı yatırmada yeni bakiye = eski bakiye + tutar) |
| **Yeniden üretme adımları** | 1. Canlı serviste 0 TL bakiyeli hesap açılır. 2. JMeter ile 50 eşzamanlı kullanıcı 60 saniye boyunca aynı hesaba `10 TL` `POST /deposit` gönderir (`13.281` başarılı HTTP `200`). 3. Test sonunda bakiye sorgulanır. |
| **Beklenen / Gerçekleşen** | **Beklenen:** `13.281 × 10 = 132.810,00 TL`. **Gerçekleşen:** `94.330,00 TL` (**`38.480,00 TL` / `%28,97` para kaybı**). |
| **Yakalayan test** | `performans/bankaccount-yuk-testi.jmx` (JMeter yük testi — canlı servis) |
| **Hangi teknikle bulundu** | Performans / Yük Testi (JMeter + Canlı Servis) |
| **Etki seviyesi** | Kritik |

---

## 10. Sonuç ve Değerlendirme

### Hangi Teknik Hangi Tür Hatayı Buldu?

| Teknik | Bulduğu Hatalar | Güçlü Olduğu Hata Türü |
|--------|-----------------|------------------------|
| Statik Analiz (SpotBugs, PMD) | H-03, H-10 | Kod düzeyinde tip/bölme hataları ve kullanılmayan parametreler |
| Kara Kutu — EP | H-01, H-07, H-08 | Geçersiz girdi sınıfları ve yasaklı hesap durumları |
| Kara Kutu — BVA | H-01, H-02, H-09 | `<` / `<=` ve `>` / `>=` gibi sınır operatörü hataları |
| Kara Kutu — Karar Tablosu | H-03, H-04 | Çok koşullu iş kuralları (transfer tarafları) |
| Kara Kutu — Durum Geçişi | H-05, H-06 | Geçersiz durum geçişleri ve geçiş ön koşulları |
| Beyaz Kutu | H-10, H-11, H-12 | Kaynak koda ve zamana/kayıt üretimine bağlı iç mantık hataları |
| BDD / Cucumber | H-02, H-03, H-04, H-05, H-06, H-07, H-08, H-10 | İş diliyle uçtan uca davranış doğrulama |
| API / Entegrasyon (`MockMvc` + Postman) | H-13 | HTTP durum kodu ve REST sözleşme ihlalleri |
| Performans / Yük (JMeter — Canlı Servis) | H-14 | Eşzamanlılık, yarış durumu (lost update) ve veri tutarlılığı |

### Yalnızca Belirli Bir Teknikle Bulunabilen Hatalar

- **`H-13` (Olmayan hesapta `200 null`):** Yalnızca **API/Entegrasyon (`MockMvc`) ve Postman** ile yakalanabildi; servis katmanı birim testleri `AccountController`'a uğramadığı için bu hatayı göremez.
- **`H-14` (Race Condition / Lost Update):** Yalnızca **canlı servis üzerinde JMeter eşzamanlı yük testiyle** yakalanabildi; tek iş parçacıklı tüm fonksiyonel testler ve statik analiz araçları bu hatayı tespit edemedi.
- **`H-11` (Tarih filtresi eksikliği):** Zaman manipülasyonu (`TransactionRepository` ile geçmiş tarihli kayıt) gerektirdiği için **beyaz kutu** bakış açısıyla yakalanabildi.
- **`H-10` (Faizde tam sayı bölmesi) ve `H-03` (Kullanılmayan `target`):** Dinamik testlere ek olarak **statik analiz** ile kod çalıştırılmadan doğrudan kök neden satırında yakalanabildi.

### Ek Gözlemler (Doğrulanmış Hata Değil)

- **R-1.5 gözlemi (benzersiz hesap numarası):** `AccountService.java:233–236` hesap numarasını `java.util.Random` ile üretmekte, veritabanında çakışma kontrolü yapmamaktadır (`Account.java:24–25` sütununda `unique = true` kısıtı da yoktur). `9 × 10⁹` uzayında çakışma olasılığı düşük olduğu için testlerde gözlemlenmemiş, bu nedenle doğrulanmış hata yerine kod incelemesi gözlemi olarak not edilmiştir.
- **H-12'nin para çekme kapsamı (`R-3.8`):** `AccountService.withdraw` içinde de reddedilen çekim denemelerinde `FAILED` işlem kaydı oluşturulmamaktadır; `H-12` testi `deposit` (`R-2.7`) üzerinden yazılmış olsa da aynı eksiklik `withdraw` (`R-3.8`) için de geçerlidir.

### Projeye Yeniden Başlasaydım

1. **Test ID'lerini baştan koda yazardım:** Kara kutu test metotlarının `@DisplayName` veya yorum satırlarına `EP-xx`, `BVA-xx`, `DT-xx`, `ST-xx` ID'lerini baştan ekleyerek kod–rapor izlenebilirliğini doğrudan kurardım.
2. **Karar tablosu eksik hücrelerini kapatırdım:** Kaynak `CLOSED` iken transfer (`K4`), `PREMIUM` hesaba `10.000,01 TL` yatırma (`L3`) ve `PREMIUM` hesaptan `5.000,01 TL` çekim (`L8`) vakalarını da test suite'ine eklerdim.
3. **İşlem kaydı (§6) kurallarını genişletirdim:** Reddedilen çekim (`R-3.8`), transferde çift `TRANSFER` kaydı (`R-4.7`) ve `getSummary`'deki `TRANSFER`/`INTEREST` dalı (`TransactionService.java:51`) için ayrı doğrulamalar eklerdim.
4. **JMeter'e eşzamanlı transfer senaryosu eklerdim:** Yük testini yalnızca eşzamanlı `deposit` ile sınırlamayıp iki hesap arasında karşılıklı eşzamanlı transfer (toplam para korunumu ve deadlock kontrolü) senaryosuyla genişletirdim.

---

# KISIM 2 — Selenium + Cucumber Web UI Test Otomasyonu

**Repo URL:** [https://github.com/Azmi580/bil002-selenium-cucumber-azmi](https://github.com/Azmi580/bil002-selenium-cucumber-azmi)

## K2.1 Seçilen Uygulama

- **Seçilen Uygulama:** [SauceDemo (Swag Labs)](https://www.saucedemo.com)
- **Seçim Gerekçesi:**
  - Test otomasyonu için tasarlanmış kararlı bir e-ticaret demo uygulamasıdır; CAPTCHA, 2FA, e-posta doğrulaması veya gerçek ödeme geçidi gibi otomasyonu kıran engeller içermez.
  - Farklı kullanıcı rollerini test etmeye uygun sabit demo hesapları sunar (`standard_user`, `locked_out_user` — ortak şifre: `secret_sauce`).
  - Giriş/çıkış, katalog sıralama, sepete çoklu ürün ekleme/çıkarma, teslimat formu doğrulama, vergi dahil tutar hesaplama ve sipariş onayı/iptali gibi çok sayfalı gerçekçi bir E2E akış sunar.
  - Kararlı `data-test` ve `id` öznitelikleri kırılgan olmayan seçiciler yazılmasına olanak tanır.
- **Test Edilen Akışlar:** Kullanıcı girişi ve oturum kapatma, ürün sıralama ve sepet yönetimi, ödeme formu doğrulama ve uçtan uca sipariş tamamlama/iptal.

## K2.2 Senaryo Tablosu

Projede **3 `.feature` dosyası** altında **8 `Scenario`** ve **3 `Scenario Outline` (10 `Examples` satırı)** olmak üzere toplam **18 yürütülebilir senaryo** (10 pozitif/alternatif, 8 negatif) yer alır:

| Feature Dosyası | Senaryo Sayısı | Pozitif/Negatif | Scenario Outline? | Kısa Açıklama |
|-----------------|----------------|-----------------|-------------------|---------------|
| `giris.feature` | 7 (`3 Scenario` + `1 Outline` [4 `Examples`]) | 2 Pozitif / 5 Negatif | Evet (1) | Geçerli giriş, yan menüden çıkış, geçersiz/eksik bilgiler (`locked_out_user`, yanlış şifre, boş alanlar) ve hata kutusu kapatma |
| `urun_ve_sepet.feature` | 6 (`3 Scenario` + `1 Outline` [3 `Examples`]) | 6 Pozitif / 0 Negatif | Evet (1) | Fiyata göre artan sıralama, sıralama seçeneğine göre ilk ürün (`A-Z`, `Z-A`, `high-low`), çoklu ürün ekleme ve sepetten çıkarma |
| `odeme.feature` | 5 (`2 Scenario` + `1 Outline` [3 `Examples`]) | 2 Pozitif / 3 Negatif | Evet (1) | İki ürünle uçtan uca sipariş ve vergi dahil toplam doğrulaması, boş ad/soyad/posta kodu hata mesajları, ödeme özetinde iptal |
| **Toplam** | **18 çalıştırma** | **10 Pozitif / 8 Negatif** | **3 Scenario Outline** | **Giriş, katalog/sepet ve ödeme E2E akışlarının tamamı** |

## K2.3 Page Object Model Yapısı

Adım tanımı sınıfları (`stepdefs/`: `GirisAdimlari`, `UrunVeSepetAdimlari`, `OdemeAdimlari`, `Hooks`) hiçbir çıplak locator (`By.*`), `driver.findElement` veya `WebDriverWait` içermez; tüm tarayıcı etkileşimleri `pages/` altındaki 6 POM sınıfı üzerinden yürütülür.

| Page Sınıfı | Sorumluluğu |
|-------------|-------------|
| `BasePage` | (Soyut temel sınıf) Ortak `protected` explicit-wait metotları (`waitVisible`, `waitClickable`, `click`, `type`, `getText`, `isVisible`, `waitInvisible`, `waitUrlContains`, `waitUrlContainsSafe`, `findAllVisible`, `selectByValue`, `selectByVisibleText`), güvenli `xpathLiteral` kaçışlama ve `urunKartiXpath` üretici. |
| `LoginPage` | (Sayfa nesnesi) Giriş sayfasını açma, kullanıcı adı/şifre girme, hata mesajını okuma/kapatma ve giriş formu görünürlüğü doğrulama. |
| `InventoryPage` | (Sayfa nesnesi) Envanter sayfası doğrulaması (`Products`), ürün sıralama (aktif seçenek etiketi doğrulamalı), ad/fiyat listelerini okuma ve isme göre sepete ekleme. |
| `CartPage` | (Sayfa nesnesi) Sepet sayfası doğrulaması (`Your Cart`), sepetteki ürünleri listeleme, ürün çıkarma ve ödeme adımına geçiş. |
| `CheckoutPage` | (Sayfa nesnesi) Teslimat formu doldurma/hata okuma, sipariş özetinde `BigDecimal` ile ara toplam + vergi = genel toplam doğrulaması, siparişi tamamlama veya iptal etme. |
| `HeaderComponent` | (Ortak bileşen) Giriş yapılmış tüm sayfalarda ortak üst çubuk: yan menüyü açıp oturum kapatma, sepete gitme ve sepet rozet sayısını okuma. |

## K2.4 Bekleme (Wait) Stratejisi

- **Implicit wait sıfırdır:** `DriverFactory.initDriver()` içinde `driver.manage().timeouts().implicitlyWait(Duration.ZERO)` ayarlanarak implicit ve explicit wait karışımından doğan öngörülemez gecikmeler engellenmiştir (`pageLoadTimeout = 30 sn`).
- **Yalnızca Explicit Wait:** Tüm etkileşimler `BasePage` içindeki `WebDriverWait` + `ExpectedConditions` (görünürlük, tıklanabilirlik, görünmezlik, URL kontrolü vb.) ile senkronize edilir.
- **Yapılandırılabilir süre:** Varsayılan bekleme süresi **`10` saniyedir** ve `-DtimeoutSeconds` sistem özelliği ile değiştirilebilir.
- **`Thread.sleep` yoktur:** Proje genelinde hiçbir sabit bekleme (`Thread.sleep`) kullanılmamıştır.

## K2.5 Karşılaşılan Sorunlar ve Çözümler

| Sorun | Kök Neden | Uygulanan Çözüm |
|-------|-----------|-----------------|
| GitHub Actions CI'da bağımlılık indirme hatası (`429 Too Many Requests`) | Maven Central geçici hız sınırlaması nedeniyle bağımlılık indirilemedi; önceki başarılı koşu olmadığı için Maven önbelleği henüz oluşmamıştı ve build testlere başlamadan düştü. | İş yeniden çalıştırıldı, önbellek oluştu ve sonraki tüm CI koşuları yeşil geçti. |
| Chrome parola yöneticisi / sızıntı uyarısı popup'ı | Chrome'un yerleşik şifre yöneticisi `standard_user` / `secret_sauce` girişinde uyarı penceresi çıkararak etkileşimi engelleyebiliyor. | `DriverFactory.createChromeOptions()` içinde `--incognito` ve `prefs` (`credentials_enable_service=false`, `profile.password_manager_enabled=false`, `profile.password_manager_leak_detection=false`) kapatıldı. |
| Headless modda dar pencere ve CI uyumluluğu | Varsayılan headless pencere boyutu bazı elementlerin görünüm dışı kalmasına yol açabiliyor. | Varsayılan `headless=true` ile `--headless=new`, `--window-size=1920,1080`, `--no-sandbox`, `--disable-dev-shm-usage`, `--disable-gpu` bayrakları eklendi. |
| Yan menü, sepet rozeti ve dinamik ürün kartı seçicileri | Tekrarlanan üst çubuk mantığı ve tek tırnak içeren ürün adlarında XPath kırılma riski. | Ortak `HeaderComponent` ayrıldı (`6ca9605`), `BasePage`'e güvenli `xpathLiteral` + `urunKartiXpath` eklendi ve durum-duyarlı explicit wait'ler iyileştirildi (`171b01a`). |

## K2.6 Çalıştırma Sonucu

- **Yerel Çalıştırma (`mvn test`, headless Chrome):** `Tests run: 18, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS` (~38 sn).
- Konsol çıktısı (18 Aralık 2026, yerel çalıştırma):

```text
Tests run: 18, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 34.22 s
  -- in tr.edu.sakarya.bil002.ui.runner.CucumberTestRunner

Results:

Tests run: 18, Failures: 0, Errors: 0, Skipped: 0

BUILD SUCCESS
Total time:  38.076 s
Finished at: 2026-12-18T16:45:31+03:00
```

- **CI Durumu:** GitHub Actions **UI Test CI** (`.github/workflows/ci.yml`, `ubuntu-latest`, Java 17, Google Chrome + Selenium Manager) son commit'te (`171b01a`) **YEŞİL**.
- **Hata Anında Ekran Görüntüsü:** `Hooks.@After` içinde başarısız senaryolarda PNG ekran görüntüsü `target/screenshots/` dizinine kaydedilir ve Cucumber HTML raporuna gömülür.
- **Cucumber HTML Raporu (Kısım 2 reposu):** [docs/cucumber.html](https://github.com/Azmi580/bil002-selenium-cucumber-azmi/blob/main/docs/cucumber.html)
