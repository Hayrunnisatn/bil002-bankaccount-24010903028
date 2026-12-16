# BIL 002 Dönem Projesi Test Raporu

**Öğrenci Adı:** Hayrunnisa TAN
**Öğrenci No:** 24010903028
**Tarih:** 7 Aralık 2026
**Kısım 1 Repo URL (BankAccount):** https://github.com/Hayrunnisatn/bil002-bankaccount-24010903028
**Kısım 2 Repo URL (Selenium + Cucumber):** https://github.com/Hayrunnisatn/bil002-selenium-24010903028

---

# KISIM 1 — BankAccount API Testleri

## 1. Statik Test Sonuçları

Statik test, kodu çalıştırmadan inceleyerek yapılmıştır. Kapsam: `src/main/java` (uygulama kodu; testler hariç).
Üç kaynak kullanılmıştır:

1. **Checkstyle 10.17.0** (`checkstyle.xml`, `mvn checkstyle:check`; CI'da her push'ta da çalışır)
2. **IntelliJ IDEA "Inspect Code"** (varsayılan "Project Default" profili, `src/main` dizini)
3. **Elle kod incelemesi** (gereksinimlerle karşılaştırarak; kök neden analizi için bkz. Bölüm 3.4)

**Checkstyle:** 0 ihlal (`You have 0 Checkstyle violations`, `BUILD SUCCESS`). Kod; içe aktarma düzeni, adlandırma,
süslü parantez, boşluk, girinti ve 120 karakter satır uzunluğu kurallarına uygundur. Checkstyle yalnızca biçim/stil
denetlediği için kasıtlı hataların hiçbirini göstermez.

![Checkstyle sonucu](img/checkstyle.png)

**IntelliJ incelemesi:** 41 uyarı (+108 yazım uyarısı; Türkçe metinler İngilizce sözlükle denetlendiği için dikkate
alınmamıştır).

| Grup | Uyarı | Değerlendirme |
|------|-------|---------------|
| JPA – Unresolved database references | 2 | Yanlış alarm: IDE'de veritabanı bağlantısı tanımlı olmadığı için `accounts` / `transactions` tabloları çözümlenemiyor; tablolar çalışma anında H2'de oluşturuluyor |
| Java – Declaration redundancy | 38 | Kullanılmayan setter, yapıcı vb. (çoğu JPA ve JSON eşlemesi için gerekli); işlevsel etkisi yok |
| Java – Numeric issues – Integer division in floating-point context | 1 | **Gerçek hata (H-09)** |

![IntelliJ inceleme özeti](img/intellij_inceleme.png)

![IntelliJ - H-09'u gösteren uyarı](img/intellij_h09.png)

**Bulgular tablosu:**

| # | Araç | Dosya:Satır | Kural / Bulgu | Önem | Yorum |
|---|------|-------------|---------------|------|-------|
| 1 | Checkstyle | — | 0 ihlal | — | Kod stili kurallara uygun; CI'daki Checkstyle adımı geçiyor |
| 2 | IntelliJ | `AccountService.java:172` | Integer division in floating-point context: `getBalance().longValue() * annualRate / 100 / 12` | Kritik | Kuruşlar `longValue()` ile atılıyor, bölme tam sayıyla yapılıyor → faiz kuruşa yuvarlanmıyor. **H-09'u kod çalıştırılmadan tespit etti** |
| 3 | IntelliJ | `Account.java`, `Transaction.java` | Unresolved database references (JPA) | Bilgi | Yanlış alarm (IDE'de veri kaynağı yok) |
| 4 | IntelliJ | `dto/*`, `Transaction.java` | Declaration redundancy (38) | Düşük | Kullanılmayan erişimciler; temizlenebilir, davranışı etkilemez |
| 5 | Kod incelemesi | `Account.java:31` | Para tutarı `Double` ile tutuluyor | Orta | G-1 "en küçük birim 1 kuruş" kuralı için ikili kayan nokta uygun değil (`BigDecimal` beklenir); yuvarlama hatalarına açık. Testlerde 0,001 tolerans kullanıldı (G-2) |
| 6 | Kod incelemesi | `AccountService.java:233-234`, `Account.java:24` | Hesap numarası rastgele üretiliyor; tekrar kontrolü ve `unique` kısıtı yok | Yüksek (risk) | R-1.5 "hiçbir koşulda iki hesap aynı numarayı almamalı" kod düzeyinde garanti edilmiyor; testle kanıtlanmadı |
| 7 | Kod incelemesi | `AccountService.java:86, 122, 126`; `Account.java` | Bakiye kilitsiz "oku → topla → yaz" ile güncelleniyor; `@Version` / satır kilidi yok | Kritik | Eşzamanlı isteklerde kayıp güncelleme riski. Performans testinde doğrulandı (**H-14, H-15**) |
| 8 | Kod incelemesi | `AccountController.java:51` | Hesap yoksa `ResponseEntity.ok(null)` | Orta | 404 yerine 200 döner (**H-13**); servisteki 404 fırlatan `getAccount` kullanılmamış |
| 9 | Kod incelemesi | `AccountController.java:36` | `createAccount` isteğinde `@Valid` yok, `AccountCreateRequest` alanlarında doğrulama anotasyonu yok | Düşük | Doğrulama yalnızca servise bırakılmış; negatif başlangıç bakiyesi kontrolü de servis tarafında unutulmuş (**H-10**) |
| 10 | Kod incelemesi | `AccountService.java:80, 207, 223` | Sınır karşılaştırmalarında tutarsız operatörler (`< 0`, `>=`) | Orta | Aynı türden kontroller farklı operatörlerle yazılmış; sınır değer hataları (**H-01, H-02, H-08**) |

**Değerlendirme:** Biçim denetleyicisi (Checkstyle) temiz sonuç verse de kodda ciddi mantık hataları vardır; stil
uygunluğu doğruluk anlamına gelmez. IntelliJ'in sayısal analiz kuralı, dinamik testlerle bulunan H-09'u kod
çalıştırılmadan tek başına göstermiştir. Elle yapılan inceleme ise diğer hataların kök nedenlerini doğrulamış ve
eşzamanlılık riskini (H-14/H-15) performans testinden önce işaret etmiştir.

---

## 2. Kara Kutu Test Vakaları

Tüm kara kutu testleri `src/test/java/tr/edu/sakarya/bil002/blackbox/AccountServiceBlackBoxTest.java`
dosyasındadır ve yalnızca Gereksinimler belgesi esas alınarak, kaynak kod okunmadan tasarlanmıştır.
Her test kendi hesabını oluşturur; reddedilen işlemlerde bakiyenin değişmediği (G-4) ayrıca doğrulanır.
Hatayı yakalayan testler `@Tag("hata")` ile etiketlenmiştir.

**Özet:** 73 test — 54 geçti (✔), 19 hata yakaladı (✘, `@Tag("hata")`). Gereksinimler belgesindeki tüm kurallar
(R-1.x … R-10.x, §3 limitleri, §4.2 durum geçişleri, §4.3 izin tablosu, §6 işlem kaydı kuralları) en az bir testle
kapsanmıştır. Bu iddia, her kuralın testlerle tek tek eşleştirildiği bir izlenebilirlik kontrolüyle doğrulanmış; kontrolde
bulunan üç boşluk EP-35…EP-37 ile kapatılmıştır.
Bulunan hata sayısı: 11 (bkz. Bölüm 9; beyaz kutu ile bulunan H-12 için bkz. Bölüm 3).

### 2.1 Denklik Sınıfı Tablosu

| Test ID | Test Metodu | Kural | Giriş | Beklenen | Gerçekleşen | Sonuç |
|---------|-------------|-------|-------|----------|-------------|-------|
| EP-01 | deposit_gecerliMiktar_basarili | R-2.5 | ACTIVE hesap (1000), yatırma 500 | Bakiye 1500 | Bakiye 1500 | ✔ |
| EP-02 | deposit_sifirMiktar_reddedilmeli | R-2.2, G-4 | Yatırma 0 TL | İstisna, bakiye 1000 | İstisna fırlatılmadı, işlem kabul edildi | ✘ (H-01) |
| EP-03 | deposit_negatifMiktar_reddedilmeli | R-2.2, G-4 | Yatırma -100 TL | İstisna, bakiye 1000 | İstisna, bakiye 1000 | ✔ |
| EP-04 | deposit_dondurulmusHesap_reddedilmeli | R-2.3, G-4 | FROZEN hesaba 100 TL | İstisna, bakiye 1000 | İstisna, bakiye 1000 | ✔ |
| EP-05 | deposit_kapaliHesap_reddedilmeli | R-2.3, G-4 | CLOSED hesaba 100 TL | İstisna, bakiye 0 | İstisna, bakiye 0 | ✔ |
| EP-06 | withdraw_sifirMiktar_reddedilmeli | R-3.2, G-4 | Çekim 0 TL | İstisna, bakiye 1000 | İstisna, bakiye 1000 | ✔ |
| EP-07 | withdraw_negatifMiktar_reddedilmeli | R-3.2, G-4 | Çekim -100 TL | İstisna, bakiye 1000 | İstisna, bakiye 1000 | ✔ |
| EP-08 | withdraw_dondurulmusHesap_reddedilmeli | R-3.3, G-4 | FROZEN hesaptan 100 TL çekim | İstisna, bakiye 1000 | İstisna fırlatılmadı, çekim yapıldı | ✘ (H-07) |
| EP-09 | create_bosIsim_reddedilmeli | R-1.1 | ownerName = "" | İstisna | İstisna | ✔ |
| EP-10 | create_sadeceBoslukIsim_reddedilmeli | R-1.1 | ownerName = "   " | İstisna | İstisna | ✔ |
| EP-11 | create_nullIsim_reddedilmeli | R-1.1 | ownerName = null | İstisna | İstisna | ✔ |
| EP-12 | create_kucukHarfTur_reddedilmeli | R-1.2 | accountType = "standard" | İstisna | İstisna | ✔ |
| EP-13 | create_gecersizTur_reddedilmeli | R-1.2 | accountType = "GOLD" | İstisna | İstisna | ✔ |
| EP-14 | create_nullTur_reddedilmeli | R-1.2 | accountType = null | İstisna | İstisna | ✔ |
| EP-15 | create_nullBaslangicBakiyesi_sifirKabul | R-1.3 | initialBalance = null | Bakiye 0,0 | Bakiye 0,0 | ✔ |
| EP-16 | create_yeniHesap_aktifNumaraGecerliGecmisBos | R-1.5, R-1.6, R-1.7, §2.1 | PREMIUM, 250 TL | ACTIVE; numara 10 hane, rakam, ilk hane ≠ 0; işlem geçmişi boş | Hepsi sağlandı | ✔ |
| EP-17 | create_cokSayidaHesap_numaralarBenzersizVeGecerli | R-1.5, §2.1 | Art arda 200 hesap | Tüm numaralar benzersiz ve geçerli formatta | Sağlandı | ✔ |
| EP-18 | faiz_standart1000_ornek1 | R-8.2, R-8.3, R-8.4 | STANDARD, 1.000,00 | Bakiye 1.002,50 | Bakiye 1.002,00 | ✘ (H-09) |
| EP-19 | faiz_premium1000_ornek2_yuvarlama | R-8.2, R-8.3 | PREMIUM, 1.000,00 | Bakiye 1.004,17 | Bakiye 1.004,00 | ✘ (H-09) |
| EP-20 | faiz_standart12000_ornek3 | R-8.2, R-8.3 | STANDARD, 12.000,00 | Bakiye 12.030,00 | Bakiye 12.030,00 | ✔ |
| EP-21 | faiz_premium2500_50_ornek4_yuvarlama | R-8.2, R-8.3 | PREMIUM, 2.500,50 | Bakiye 2.510,92 | Bakiye 2.510,50 | ✘ (H-09) |
| EP-22 | faiz_sifirBakiye_ornek5 | R-8.3 | STANDARD, 0,00 | Bakiye 0,00 | Bakiye 0,00 | ✔ |
| EP-23 | faiz_dondurulmusHesap_reddedilmeli | R-8.1, G-4 | FROZEN, 1.000 | İstisna, bakiye 1.000 | İstisna, bakiye 1.000 | ✔ |
| EP-24 | faiz_kapaliHesap_reddedilmeli | R-8.1 | CLOSED hesap | İstisna | İstisna | ✔ |
| EP-25 | faiz_islemKaydi_interestSuccess | R-8.5, §6 | PREMIUM, 1.000 → faiz | 1 kayıt: INTEREST / SUCCESS, amount 4,17 | Kayıt türü ve durumu doğru, amount 4,00 | ✘ (H-09) |
| EP-26 | gecmis_basariliYatirma_successKaydi | R-2.6, §6 | 1.000 + 500 yatırma | DEPOSIT / SUCCESS, balanceAfter 1.500 | Doğru | ✔ |
| EP-27 | gecmis_reddedilenYatirma_failedKaydi | R-2.7, §6 | -100 yatırma (reddedilir) | 1 kayıt: DEPOSIT / FAILED, balanceAfter 1.000 | Hiç kayıt oluşmadı | ✘ (H-11) |
| EP-28 | gecmis_reddedilenCekim_failedKaydi | R-3.8, §6 | Bakiye 1.000, 2.000 çekim (reddedilir) | 1 kayıt: WITHDRAWAL / FAILED, balanceAfter 1.000 | Hiç kayıt oluşmadı | ✘ (H-11) |
| EP-29 | gecmis_transfer_ikiHesaptaKayit | R-4.7, §6 | 300 TL transfer | Her iki hesapta TRANSFER / SUCCESS; balanceAfter 700 / 800 | Doğru | ✔ |
| EP-30 | gecmis_siralama_enYeniIlk | R-9.3 | Önce yatırma, sonra çekim | Liste: [WITHDRAWAL, DEPOSIT] | Doğru | ✔ |
| EP-31 | gecmis_dondurmaCozme_kayitOlusturmaz | §6 | freeze + unfreeze | İşlem geçmişi boş | Boş | ✔ |
| EP-32 | gecmis_kapaliHesap_sorgulanabilir | R-9.4 | CLOSED hesabın geçmişi | Boş liste (hata yok) | Boş liste | ✔ |
| EP-33 | gecmis_olmayanHesap_reddedilmeli | R-9.1 | Hesap no "0000000000" | İstisna (hesap bulunamadı) | İstisna | ✔ |
| EP-34 | sorgu_olmayanHesap_reddedilmeli | R-10.2, R-2.1 | Hesap no "0000000000" (sorgu, yatırma) | İstisna | İstisna | ✔ |
| EP-35 | withdraw_kapaliHesap_durumHatasiVermeli | R-3.3, §4.3, §7 | CLOSED hesaptan (bakiye 0) 50 TL çekim | Durum hatası (`InvalidAccountStateException`, API 409), CLOSED kalır | Yetersiz bakiye hatası (`InsufficientBalanceException`, API 422) | ✘ (H-07) |
| EP-36 | withdraw_basarili_bakiyeVeKayit | R-3.6, R-3.7, §6 | 1.000 TL bakiyeden 300 TL çekim | Bakiye 700; WITHDRAWAL/SUCCESS kaydı, balanceAfter 700 | Bakiye 700; kayıt doğru | ✔ |
| EP-37 | transfer_kaynakKapali_reddedilmeli | R-4.3, §4.3, G-4 | CLOSED kaynaktan 100 TL transfer | Durum hatası, hedef bakiyesi 500 kalır | Durum hatası, hedef 500 | ✔ |

Denklik sınıfları:
- **Tutar:** {tutar ≤ 0 → geçersiz (0 ve negatifler ayrı temsil edildi), 0 < tutar ≤ limit → geçerli, tutar > limit → geçersiz}
- **Hesap durumu:** {ACTIVE → geçerli, FROZEN → geçersiz, CLOSED → geçersiz}
- **ownerName:** {dolu → geçerli, "" / yalnız boşluk / null → geçersiz}
- **accountType:** {"STANDARD", "PREMIUM" → geçerli, küçük harf / tanımsız / null → geçersiz}
- **initialBalance:** {null → 0 kabul, ≥ 0 → geçerli, < 0 → geçersiz}
- **Faiz:** Gereksinimler §5.8'deki örnek tablonun 5 satırının her biri ayrı bir test olarak kullanıldı.

### 2.2 Sınır Değer Analizi Tablosu

| Test ID | Test Metodu | Değişken | Sınır | Test Değeri | Beklenen | Gerçekleşen | Sonuç |
|---------|-------------|----------|-------|-------------|----------|-------------|-------|
| BVA-01 | deposit_sifirTL_sinirDegeri | Yatırma tutarı | > 0 (R-2.2) | 0,00 | Red | Kabul edildi | ✘ (H-01) |
| BVA-02 | deposit_birKurus_minimumGecerli | Yatırma tutarı | > 0 (R-2.2, G-1) | 0,01 | Kabul, bakiye 1000,01 | Bakiye 1000,01 | ✔ |
| BVA-03 | deposit_standartMaksimum_10000TL | Yatırma tutarı (STANDARD) | ≤ 10.000 (R-2.4, §3) | 10.000,00 | Kabul | Kabul | ✔ |
| BVA-04 | deposit_standartMaksimumuAsan_10001TL | Yatırma tutarı (STANDARD) | ≤ 10.000 (R-2.4, §3) | 10.000,01 | Red, bakiye 1000 | Red, bakiye 1000 | ✔ |
| BVA-05 | withdraw_tamBakiye_cekilebilmeli | Çekim tutarı | ≤ bakiye (R-3.4) | 1.000 (bakiye 1.000) | Kabul, bakiye 0 | Red: "Yetersiz bakiye" | ✘ (H-02) |
| BVA-06 | withdraw_bakiyedenFazla_reddedilmeli | Çekim tutarı | ≤ bakiye (R-3.4) | 1.000,01 (bakiye 1.000) | Red, bakiye 1000 | Red, bakiye 1000 | ✔ |
| BVA-07 | limit_standart_toplamLimitiAsan_reddedilmeli | Günlük çekim toplamı (STANDARD) | ≤ 5.000 (R-3.5) | 5.000 + 0,01 | 0,01 red | Red | ✔ |
| BVA-08 | limit_standart_tekSeferdeLimitiAsan_reddedilmeli | Günlük çekim toplamı (STANDARD) | ≤ 5.000 (R-3.5) | 5.000,01 | Red | Red | ✔ |
| BVA-09 | limit_premium_tamGunlukLimit_kabul | Günlük çekim toplamı (PREMIUM) | ≤ 20.000 (R-3.5) | 20.000,00 | Kabul, bakiye 10.000 | Red: "Günlük çekim limiti aşıldı" | ✘ (H-08) |
| BVA-10 | limit_premium_limitiAsan_reddedilmeli | Günlük çekim toplamı (PREMIUM) | ≤ 20.000 (R-3.5) | 20.000,01 | Red | Red | ✔ |
| BVA-11 | create_negatifBaslangicBakiyesi_reddedilmeli | Başlangıç bakiyesi | ≥ 0 (R-1.4) | -0,01 | Red | Hesap açıldı | ✘ (H-10) |
| BVA-12 | create_sifirBaslangicBakiyesi_kabul | Başlangıç bakiyesi | ≥ 0 (R-1.4) | 0,00 | Kabul | Kabul | ✔ |
| BVA-13 | deposit_premiumMaksimum_50000TL | Yatırma tutarı (PREMIUM) | ≤ 50.000 (R-2.4, §3) | 50.000,00 | Kabul | Kabul | ✔ |
| BVA-14 | deposit_premiumMaksimumuAsan_reddedilmeli | Yatırma tutarı (PREMIUM) | ≤ 50.000 (R-2.4, §3) | 50.000,01 | Red, bakiye 1.000 | Red, bakiye 1.000 | ✔ |

### 2.3 Karar Tablosu

**2.3.1 Transfer kuralları** (kaynak/hedef durumu × aynı hesap × bakiye yeterliliği)

| Koşul / Eylem | K1 | K2 | K3 | K4 | K5 | K6 | K7 |
|---------------|----|----|----|----|----|----|----|
| **Koşul:** Kaynak ACTIVE mi? | E | H (FROZEN) | E | E | E | E | E |
| **Koşul:** Hedef ACTIVE mi? | E | E | H (FROZEN) | H (CLOSED) | — (aynı hesap) | E | E |
| **Koşul:** Aynı hesap mı? | H | H | H | H | E | H | H |
| **Koşul:** Bakiye yeterli mi? | E | E | E | E | E | H (bakiye + 0,01) | E (tam bakiye) |
| **Eylem:** Beklenen | Başarılı | Red (409) | Red (409) | Red (409) | Red (400) | Red (422) | Başarılı |
| Test ID | DT-K1 | DT-K2 | DT-K3 | DT-K4 | DT-K5 | DT-K6 | DT-K7 |
| Test Metodu | transfer_ikisiDeAktif_basarili | transfer_kaynakDondurulmus_reddedilmeli | transfer_hedefDondurulmus_reddedilmeli | transfer_hedefKapali_reddedilmeli | transfer_ayniHesap_reddedilmeli | transfer_yetersizBakiye_reddedilmeli | transfer_tamBakiye_basarili |
| Sonuç | ✔ | ✔ | ✘ (H-05) | ✘ (H-05) | ✘ (H-06) | ✔ | ✔ |

Reddedilen transferlerde iki hesabın bakiyesinin de değişmediği doğrulanmıştır (G-4, G-5).

**2.3.2 Günlük çekim limiti kuralları** (hesap türü × tutar × limite sayılan işlemler)

| Koşul / Eylem | L1 | L2 | L3 | L4 | L5 | L6 | L7 | L8 |
|---------------|----|----|----|----|----|----|----|----|
| **Koşul:** Hesap türü | STANDARD | STANDARD | STANDARD | PREMIUM | PREMIUM | STANDARD | STANDARD | STANDARD |
| **Koşul:** İşlem | 3.000 + 2.000 çekim | 5.000 + 0,01 çekim | Tek seferde 5.000,01 | Tek seferde 20.000 | Tek seferde 20.000,01 | 6.000 (red) + 5.000 çekim | 5.000 transfer + 5.000 çekim | 6.000 transfer |
| **Koşul:** Bugünkü toplam limite göre | = limit | > limit | > limit | = limit | > limit | FAILED sayılmaz → = limit | Transfer sayılmaz → = limit | Transfer limiti yok |
| **Eylem:** Beklenen | Kabul | 0,01 red | Red | Kabul | Red | 5.000 kabul | 5.000 kabul | Kabul |
| Test ID | DT-L1 | DT-L2 | DT-L3 | DT-L4 | DT-L5 | DT-L6 | DT-L7 | DT-L8 |
| Test Metodu | limit_standart_tamGunlukLimit_kabul | limit_standart_toplamLimitiAsan_reddedilmeli | limit_standart_tekSeferdeLimitiAsan_reddedilmeli | limit_premium_tamGunlukLimit_kabul | limit_premium_limitiAsan_reddedilmeli | limit_basarisizDeneme_limiteSayilmamali | limit_transfer_limiteSayilmamali | transfer_gunlukLimittenBuyukTutar_kabul |
| Sonuç | ✔ | ✔ | ✔ | ✘ (H-08) | ✔ | ✔ | ✔ | ✔ |

> **Not (L6):** Reddedilen işlemler için FAILED kaydı hiç oluşmadığından (H-11), L6 testinin geçmesi kısmen bu hatadan
> kaynaklanıyor olabilir. Kural ("FAILED denemeler limite sayılmaz") gözlenen davranışla uyumludur, ancak FAILED kayıt
> oluşturulduğunda limitin nasıl hesaplandığı ayrıca (beyaz kutu ile) doğrulanmalıdır.

### 2.4 Durum Geçiş Tablosu

Gereksinimler §4.2 tablosundaki 11 satırın tamamı test edilmiştir.

| Test ID | Test Metodu | Başlangıç Durumu | Olay | Koşul | Beklenen Durum | Gerçekleşen Durum | Sonuç |
|---------|-------------|------------------|------|-------|----------------|-------------------|-------|
| ST-01 | hesap_aktiftenDonduruldu | ACTIVE | freezeAccount | — | FROZEN (bakiye aynı) | FROZEN | ✔ |
| ST-02 | hesap_aktifHesapCozme_reddedilmeli | ACTIVE | unfreezeAccount | — | Red, ACTIVE | Red, ACTIVE | ✔ |
| ST-03 | hesap_aktiftenKapali | ACTIVE | closeAccount | bakiye = 0 | CLOSED | CLOSED | ✔ |
| ST-04 | hesap_aktifBakiyeliKapatma_reddedilmeli | ACTIVE | closeAccount | bakiye ≠ 0 | Red, ACTIVE | Kapatıldı (CLOSED) | ✘ (H-03) |
| ST-05 | hesap_dondurulmusTekrarDondurma_reddedilmeli | FROZEN | freezeAccount | — | Red, FROZEN | Kabul edildi | ✘ (H-04) |
| ST-06 | hesap_donduruldutanAktife | FROZEN | unfreezeAccount | — | ACTIVE (bakiye aynı) | ACTIVE | ✔ |
| ST-07 | hesap_dondurulmusHesapKapatma_bakiyeSifirsa | FROZEN | closeAccount | bakiye = 0 | CLOSED | CLOSED | ✔ |
| ST-08 | hesap_dondurulmusBakiyeliKapatma_reddedilmeli | FROZEN | closeAccount | bakiye ≠ 0 | Red, FROZEN | Kapatıldı (CLOSED) | ✘ (H-03) |
| ST-09 | hesap_kapaliHesapDondurma_reddedilmeli | CLOSED | freezeAccount | — | Red, CLOSED | Red, CLOSED | ✔ |
| ST-10 | hesap_kapaliHesapYenidenAcilamaz | CLOSED | unfreezeAccount | — | Red, CLOSED | Red, CLOSED | ✔ |
| ST-11 | hesap_kapaliHesapTekrarKapatma_reddedilmeli | CLOSED | closeAccount | — | Red, CLOSED | Red, CLOSED | ✔ |

---

## 3. Beyaz Kutu Test Sonuçları
(JaCoCo ekran görüntüsü ve açıklama)

Beyaz kutu testleri `src/test/java/tr/edu/sakarya/bil002/whitebox/AccountServiceWhiteBoxTest.java` dosyasındadır
(12 test, 2'si `@Tag("hata")`). `AccountService` ve `TransactionService` kaynak kodu incelenerek, JaCoCo raporunda
kapsanmamış görünen dallar ve yalnızca test verisi kontrol edilerek sınanabilen zamana bağlı kural (G-6) hedeflenmiştir.
Kapsam, `mvn test` ile tüm testler (etiketli ve etiketsiz) birlikte çalıştırılarak ölçülmüştür. CSV çıktısı:
`docs/kapsama/jacoco.csv`.

**`service` paketi (hedef: dal kapsamı ≥ %80):**

| Ölçüm anı | Branch Coverage | Statement (Instruction) Coverage | Ekran görüntüsü |
|-----------|-----------------|----------------------------------|-----------------|
| Yalnızca kara kutu testleri (70 test) | %89 (48 dalın 43'ü) | %97 | `docs/img/jacoco_kara_kutu.png` |
| Kara kutu + beyaz kutu testleri (82 test) | **%100 (48/48)** | **%98** | `docs/img/jacoco.png` |

- Branch Coverage: **%100** (service paketi) — proje geneli %96
- Statement Coverage: **%98** (service paketi) — proje geneli %64

![JaCoCo — yalnızca kara kutu testleri](img/jacoco_kara_kutu.png)

![JaCoCo — kara kutu + beyaz kutu testleri](img/jacoco.png)

### 3.1 Kara kutu sonrası kapsanmamış dallar ve hedefleyen beyaz kutu testleri

| Metot | Dal (koşul) | Test Metodu | Kapsandı mı? |
|-------|-------------|-------------|--------------|
| `deposit` | `amount == null` → DOĞRU | WB-06 `deposit_nullTutar_reddedilmeli` | ✔ |
| `withdraw` | `amount == null` → DOĞRU | WB-07 `withdraw_nullTutar_reddedilmeli` | ✔ |
| `transfer` | `amount == null` → DOĞRU | WB-08 `transfer_nullTutar_reddedilmeli` | ✔ |
| `transfer` | `amount <= 0` → DOĞRU (0 TL) | WB-09 `transfer_sifirTutar_reddedilmeli` | ✔ |
| `transfer` | `amount <= 0` → DOĞRU (negatif) | WB-10 `transfer_negatifTutar_reddedilmeli` | ✔ |
| `checkDailyWithdrawalLimit` | PREMIUM iç `if (total >= limit)` → YANLIŞ (limit altı çekim) | WB-05 `withdraw_gunlukLimitKontrol_premium` | ✔ |

Not: Kapsam ölçümü, kara kutu aşamasında gözden kaçan bir kuralı ortaya çıkarmıştır: transferde 0/negatif tutar
(R-4.1) hiç denenmemişti. Bu dallar WB-09/WB-10 ile kapsanmış ve uygulamanın doğru davrandığı görülmüştür.

### 3.2 Tüm beyaz kutu testleri

| Test ID | Test Metodu | Metot / Dal | Kural | Sonuç |
|---------|-------------|-------------|-------|-------|
| WB-01 | calculateInterest_standartHesap_dogruFaiz | `calculateInterest`: `PREMIUM ? 5 : 3` → YANLIŞ (STANDARD, %3) | R-8.2 | ✔ |
| WB-02 | calculateInterest_premiumHesap_dogruFaiz | `calculateInterest`: `PREMIUM ? 5 : 3` → DOĞRU (PREMIUM, %5) | R-8.2 | ✔ |
| WB-03 | calculateInterest_kusuratliBakiye_kurusDikkateAlinmali | `calculateInterest`: `getBalance().longValue()` (bakiyenin kuruşu) | R-8.3 | ✘ (H-09) |
| WB-04 | withdraw_gunlukLimitKontrol_standart | `checkDailyWithdrawalLimit`: `else if (total > 5000)` → YANLIŞ ve DOĞRU | R-3.5 | ✔ |
| WB-05 | withdraw_gunlukLimitKontrol_premium | `checkDailyWithdrawalLimit`: PREMIUM iç `if` → YANLIŞ ve DOĞRU | R-3.5 | ✔ |
| WB-06 | deposit_nullTutar_reddedilmeli | `deposit`: `amount == null` | R-2.2 | ✔ |
| WB-07 | withdraw_nullTutar_reddedilmeli | `withdraw`: `amount == null` | R-3.2 | ✔ |
| WB-08 | transfer_nullTutar_reddedilmeli | `transfer`: `amount == null` | R-4.1 | ✔ |
| WB-09 | transfer_sifirTutar_reddedilmeli | `transfer`: `amount <= 0` (0) | R-4.1 | ✔ |
| WB-10 | transfer_negatifTutar_reddedilmeli | `transfer`: `amount <= 0` (negatif) | R-4.1 | ✔ |
| WB-11 | gunlukLimit_bugunkuCekimler_sayilmali | `getDailyWithdrawalTotal`: bugün tarihli kayıt toplanır | §3 | ✔ |
| WB-12 | gunlukLimit_dunkuCekimler_sayilmamali | `getDailyWithdrawalTotal`: dün tarihli kayıt toplanmamalı | G-6, §3 | ✘ (H-12) |

**Zamana bağlı kural (G-6) nasıl test edildi?** Testte gerçekten bir gün beklenemeyeceği için başlangıç verisi
kontrol edilmiştir: `TransactionRepository` teste enjekte edilerek, zaman damgası `LocalDateTime.now().minusDays(1)`
olan bir WITHDRAWAL/SUCCESS kaydı doğrudan veritabanına yazılmıştır (`Transaction` varlığının `@PrePersist` metodu zaman
damgası boşsa doldurduğu için verilen değer korunur). WB-11 aynı senaryoyu bugünün tarihiyle tekrarlayarak
karşılaştırma sağlar.

### 3.3 Kapsanamayan dallar ve nedenleri

- **`service` paketi:** Kapsanmayan dal kalmamıştır (48/48). Yalnızca 2 komut kapsanmamıştır: `findAccount` ve
  `getAllAccounts` metotlarının gövdeleri. Bu metotlar servis testlerinden çağrılmaz, controller katmanında
  kullanılır ve dal içermez. Entegrasyon testleriyle (Bölüm 6) kapsanacaktır.
- **`controller`, `dto`, `exception` paketleri:** Kapsamları düşüktür (%0–%16), çünkü kara ve beyaz kutu testleri
  servis katmanını doğrudan çağırır; HTTP katmanı bu testlerde devreye girmez. Bu paketler hedefin dışındadır ve
  MockMvc entegrasyon testleriyle kapsanacaktır.

### 3.4 Kod incelemesiyle doğrulanan hata kök nedenleri

Kara kutu testleriyle bulunan hataların kaynak koddaki nedenleri beyaz kutu incelemesiyle doğrulanmıştır
(kodda değişiklik yapılmamıştır):

| Hata | Metot | Koddaki neden |
|------|-------|---------------|
| H-01 | `deposit` | `amount < 0` kontrolü (doğrusu `<= 0`); aynı kontrol `withdraw`'da doğru yazılmış (`<= 0`) |
| H-02 | `ensureSufficientBalance` | `amount >= balance` (doğrusu `amount > balance`) |
| H-03 | `closeAccount` | Yalnızca "zaten kapalı mı" kontrolü var; bakiye kontrolü yok |
| H-04 | `freezeAccount` | Yalnızca CLOSED kontrolü var; FROZEN durumu kontrol edilmiyor |
| H-05 | `validateTransferParties` | Yalnızca kaynak hesabın ACTIVE olduğu kontrol ediliyor; hedef kontrol edilmiyor |
| H-06 | `transfer` | Kaynak ve hedefin aynı hesap olup olmadığı kontrol edilmiyor |
| H-07 | `withdraw` | `requireActive(account)` çağrısı yok (`deposit`'te var) |
| H-08 | `checkDailyWithdrawalLimit` | PREMIUM için `total >= limit` (STANDARD'ta doğru: `total > limit`) |
| H-09 | `calculateInterest` | `getBalance().longValue() * oran / 100 / 12`: bakiyenin kuruşu atılıyor ve tam sayı bölmesi yapılıyor; faiz tam TL'ye aşağı yuvarlanıyor |
| H-10 | `createAccount` | `initialBalance`'ın negatif olup olmadığı kontrol edilmiyor |
| H-11 | `TransactionService.record` | Durum her zaman `SUCCESS` yazılıyor; reddedilen denemeler için FAILED kaydı oluşturan kod yok |
| H-12 | `TransactionService.getDailyWithdrawalTotal` | Tarih filtresi yok; hesabın tüm geçmiş başarılı çekimleri toplanıyor |
| H-13 | `AccountController.getAccount` | Servisin `getAccount` (404 fırlatan) metodu yerine `findAccount` (Optional) kullanılıyor; hesap yoksa `ResponseEntity.ok(null)` ile 200 dönülüyor (entegrasyon testiyle bulundu) |
| H-14 | `deposit` (ve `Account` varlığı) | Bakiye "oku → topla → yaz" biçiminde güncelleniyor (`setBalance(getBalance() + amount)`); `Account`'ta `@Version` (iyimser kilit) ya da satır kilidi (`SELECT … FOR UPDATE`) yok. Aynı anda çalışan iki işlem aynı eski bakiyeyi okuyup birbirinin yazdığını eziyor (kayıp güncelleme). Olası neden; performans testiyle bulundu |
| H-15 | `transfer` | Aynı kilit eksikliği nedeniyle iki hesabın bakiyeleri eşzamanlı transferlerde birbirinin üzerine yazılıyor; ters yönlü transferler iki satırı ters sırada güncellediği için veritabanında kilit çakışması/kilitlenme oluşup genel `Exception` işleyicisine (500) düşüyor olabilir. Olası neden (sunucu logu görülemedi); performans testiyle bulundu |

**Ek gözlem (risk, testle kanıtlanmadı):** `generateAccountNumber` numarayı rastgele üretiyor
(`1_000_000_000 + random.nextLong(9_000_000_000)`), ancak üretilen numaranın daha önce kullanılıp kullanılmadığını
kontrol etmiyor ve `accountNumber` sütununda benzersizlik kısıtı bulunmuyor. Format kuralları (10 hane, ilk hane ≠ 0)
kod gereği sağlanıyor; ancak R-1.5'teki "hiçbir koşulda iki hesap aynı numarayı almamalıdır" şartı kod düzeyinde
garanti edilmiyor. Eşzamanlı hesap açma canlı serviste ayrıca denenecektir.

---

## 4. TDD Uygulaması
(Hangi özellik için, nasıl uygulandı)

- **Özellik:** Hesap özeti — `GET /api/accounts/{accountNumber}/summary` (ödev rehberinde önerilen özelliklerden biri).
  Yanıt örneği:

  ```json
  { "accountNumber": "4821093375", "totalDeposited": 500.0, "totalWithdrawn": 200.0, "transactionCount": 2 }
  ```

  Ödevde yalnızca "toplam yatırılan, toplam çekilen ve işlem sayısı" belirtildiği için ayrıntılar aşağıdaki gibi tanımlanmıştır:

  | Alan | Tanım | Gerekçe |
  |------|-------|---------|
  | `totalDeposited` | Başarılı (SUCCESS) DEPOSIT kayıtlarının toplamı | Reddedilen yatırma hesaba para getirmez |
  | `totalWithdrawn` | Başarılı (SUCCESS) WITHDRAWAL kayıtlarının toplamı | Reddedilen çekim hesaptan para çıkarmaz |
  | `transactionCount` | İşlem geçmişindeki tüm kayıtların sayısı | R-9.2: işlem geçmişi tüm işlemleri içerir |
  | Transfer ve faiz | Toplamlara dahil değil, işlem sayısına dahil | Ayrı işlem türleridir (TRANSFER, INTEREST); yatırma/çekme değildir |
  | Hesap yoksa | 404 Not Found | Gereksinimler §7 ile tutarlı |

  Testler: `src/test/java/tr/edu/sakarya/bil002/tdd/AccountSummaryTddTest.java` (MockMvc ile HTTP düzeyinde, 3 test).

- **Kırmızı (Red):** Özellik yazılmadan önce yalnızca test dosyası eklendi:

  | Test | Senaryo | Beklenen |
  |------|---------|----------|
  | TDD-01 `ozet_yatirmaVeCekim_toplamlarVeIslemSayisiDogru` | 1.000 TL ile açılan hesaba 500 yatırma, 200 çekim | 200 OK; totalDeposited 500, totalWithdrawn 200, transactionCount 2 |
  | TDD-02 `ozet_transfer_toplamlaraDahilDegilIslemSayisinaDahil` | 300 TL transfer | 200 OK; totalDeposited 0, totalWithdrawn 0, transactionCount 1 |
  | TDD-03 `ozet_olmayanHesap_404Donmeli` | Var olmayan hesap | 404 Not Found |

  `mvn test -Dtest=AccountSummaryTddTest` çıktısı (BUILD FAILURE):

  ```
  Tests run: 3, Failures: 2, Errors: 0, Skipped: 0 <<< FAILURE! -- in tr.edu.sakarya.bil002.tdd.AccountSummaryTddTest
  AccountSummaryTddTest.ozet_transfer_toplamlaraDahilDegilIslemSayisinaDahil <<< FAILURE!
  java.lang.AssertionError: Status expected:<200> but was:<404>
  AccountSummaryTddTest.ozet_yatirmaVeCekim_toplamlarVeIslemSayisiDogru <<< FAILURE!
  java.lang.AssertionError: Status expected:<200> but was:<404>
  ```

  Endpoint henüz tanımlı olmadığı için istekler 404 ile sonuçlandı. **Not:** TDD-03 kırmızı aşamada da geçti, çünkü
  tanımsız bir adres de 404 döndürür; bu test asıl anlamını (hesap bulunamadığında 404) yeşil aşamadan sonra kazanmıştır.

- **Yeşil (Green):** Testleri geçiren en basit kod eklendi:
  - `dto/AccountSummary.java` (yeni): yanıtı taşıyan `record` (accountNumber, totalDeposited, totalWithdrawn, transactionCount)
  - `AccountService.getAccountSummary(...)` (yeni metot): işlem geçmişini alıp bir döngüde SUCCESS + DEPOSIT ve
    SUCCESS + WITHDRAWAL kayıtlarını iki ayrı `if` ile topluyor; hesap yoksa mevcut `getTransactionHistory` üzerinden
    `AccountNotFoundException` → 404
  - `AccountController` (yeni endpoint): `@GetMapping("/{accountNumber}/summary")`

  Sonuç: `Tests run: 3, Failures: 0, Errors: 0` — mevcut testler (`mvn test -DexcludedGroups=hata`) ve
  `mvn checkstyle:check` (0 ihlal) da başarılı.

- **Yeniden düzenleme (Refactor):** Davranış değiştirilmeden:
  - Hesaplama, işlem kayıtlarından sorumlu `TransactionService`'e taşındı (`summarize(accountNumber)`);
    `AccountService.getAccountSummary` yalnızca hesabın varlığını kontrol edip bu metodu çağırıyor.
  - Döngüdeki birbirinin tekrarı iki `if`, tek bir yardımcı metotla değiştirildi:

    ```java
    private double sumOfSuccessful(List<Transaction> history, TransactionType type) {
        return history.stream()
                .filter(t -> t.getStatus() == TransactionStatus.SUCCESS && t.getType() == type)
                .mapToDouble(Transaction::getAmount)
                .sum();
    }
    ```
  - Refactor sonrası 3 TDD testi, tüm mevcut testler ve checkstyle yeniden çalıştırıldı; hepsi yeşil kaldı.

- **İlgili commit'ler:**

  | Adım | Commit | Mesaj |
  |------|--------|-------|
  | Red | [`2f43c49`](https://github.com/Hayrunnisatn/bil002-bankaccount-24010903028/commit/2f43c49194bfe51b4621986081b3c97cb948b810) | `test(red): hesap ozeti icin basarisiz test` |
  | Green | [`97f6480`](https://github.com/Hayrunnisatn/bil002-bankaccount-24010903028/commit/97f64803335923028f7a1338830e27f4376f2ad2) | `feat(green): hesap ozeti endpoint'i` |
  | Refactor | [`20d67e3`](https://github.com/Hayrunnisatn/bil002-bankaccount-24010903028/commit/20d67e31810a88f6310f2842994a85aa40f91af4) | `refactor: ozet hesaplamasini TransactionService'e tasi` |

  Üç commit yerelde sırayla atılıp tek seferde push edildi; böylece commit geçmişinde döngünün her adımı ayrı
  görünürken CI yalnızca son (yeşil) commit için çalıştı.

- **Kural uyumu:** `src/main` altında yalnızca bu özellik için ekleme yapılmıştır (`AccountSummary` dosyası, iki yeni
  metot, bir yeni endpoint). Mevcut kod ve kasıtlı hatalar değiştirilmemiştir.

---

## 5. BDD Senaryoları
(Feature dosyalarının listesi ve açıklamaları)

Senaryolar `src/test/resources/features/` altında, iş diliyle (Gherkin, Türkçe adım cümleleri) yazılmıştır. Örnek dosya
(`ornek_senaryo.feature`) hariç **6 feature dosyası** vardır; her biri tek bir işleve odaklanır. Uygun yerlerde
`Scenario Outline` + `Examples` kullanılmıştır (toplam 8 Outline). Kasıtlı bir hatayı yakalayan senaryolar `@hata`
ile etiketlenmiştir. Çalıştırma: `CucumberRunnerTest` (JUnit 5 Platform), rapor: `target/cucumber-report.html`.

| Feature Dosyası | Senaryo Sayısı | Açıklama | Sonuç |
|-----------------|----------------|----------|-------|
| `hesap_acma.feature` | 4 senaryo (1 Outline) → 6 çalışma | Geçerli hesap açma (durum ACTIVE, numara formatı), bakiyesiz açılış (0 TL), geçersiz ad/tür (Outline: boş ad, `standard`, `GOLD`), negatif başlangıç bakiyesi | 5 ✔ · 1 ✘ `@hata` (H-10) |
| `para_cekme.feature` | 4 senaryo (1 Outline) → 6 çalışma | Geçerli çekim + işlem kaydı, geçersiz tutarlar (Outline: 0, -100, bakiye+0,01), bakiyenin tamamını çekme, dondurulmuş hesaptan çekim | 4 ✔ · 2 ✘ `@hata` (H-02, H-07) |
| `transfer.feature` | 5 senaryo (1 Outline) → 6 çalışma | Başarılı transfer, yetersiz bakiye, gönderen dondurulmuş, alıcı dondurulmuş/kapalı (Outline), aynı hesaba transfer | 3 ✔ · 3 ✘ `@hata` (H-05 ×2, H-06) |
| `hesap_durumu.feature` | 3 senaryo (2 Outline) → 12 çalışma | §4.2 tablosu: izin verilen 4 geçiş, izin verilmeyen 7 geçiş, dondurma/çözmenin bakiyeyi değiştirmemesi | 9 ✔ · 3 ✘ `@hata` (H-03 ×2, H-04) |
| `faiz.feature` | 3 senaryo (1 Outline) → 7 çalışma | Gereksinimler §5.8'deki 5 örnek (Outline), faiz işlem kaydı, dondurulmuş hesaba faiz | 4 ✔ · 3 ✘ `@hata` (H-09) |
| `gunluk_limit.feature` | 4 senaryo (2 Outline) → 6 çalışma | STANDARD/PREMIUM tam sınırda ve sınırı 0,01 aşan çekim, gün içi çekimlerin toplanması, reddedilen denemenin limite sayılmaması | 5 ✔ · 1 ✘ `@hata` (H-08) |
| *`ornek_senaryo.feature` (verilen örnek)* | 2 senaryo | Geçerli para yatırma, dondurulmuş hesaba yatırma | 2 ✔ |
| **Toplam** | **25 senaryo → 45 çalışma** | | **32 ✔ · 13 ✘ `@hata`** |

`mvn test -DexcludedGroups=hata` ile `@hata` dışındaki 32 senaryonun tamamı geçmektedir.

**Senaryo örneği** (`transfer.feature`):

```gherkin
@hata
Scenario Outline: Alıcı hesap aktif değilken transfer girişimi
  Given gönderen hesap aktif ve bakiyesi 1000 TL
  And alıcı hesap <durum> ve bakiyesi 0 TL
  When gönderen hesaptan alıcı hesaba 300 TL transfer edilmeye çalışılır
  Then işlem reddedilmeli
  And gönderen hesabın bakiyesi 1000 TL olmalı

  Examples:
    | durum       |
    | dondurulmuş |
    | kapalı      |
```

**`@hata` etiketinin `Examples` bloğuna konması:** Aynı senaryonun bazı satırları doğru, bazıları hatalı çalıştığında
etiket senaryonun tamamına değil, yalnızca hatalı satırları içeren ayrı bir `Examples` bloğuna konmuştur
(`hesap_durumu.feature`, `faiz.feature`, `gunluk_limit.feature`). Örneğin faiz senaryosunda faizi tam TL çıkan
örnekler (12.000 → 12.030, 0 → 0) etiketsiz blokta geçerken kuruşlu faiz çıkan üç örnek `@hata` bloğunda kırmızıdır.

**Adım tanımları** (`src/test/java/tr/edu/sakarya/bil002/bdd/`):

| Sınıf | Sorumluluğu |
|-------|-------------|
| `SenaryoBaglami` | Senaryo boyunca adım sınıfları arasında paylaşılan veri (`@ScenarioScope`): geçerli hesap, adlandırılmış hesaplar ("gönderen", "alıcı"), son yakalanan hata, işlem öncesi bakiye |
| `OrtakAdimlar` | Birden fazla dosyada kullanılan adımlar: hesap hazırlama (durum/tür ile), bakiye, "işlem reddedilmeli / başarılı olmalı", işlem kaydı ve hesap durumu kontrolleri |
| `ParaYatirmaAdimlari` | Verilen örnek sınıf; ortak adımlar `OrtakAdimlar`'a taşındı, yalnızca para yatırma adımları kaldı |
| `ParaCekmeAdimlari`, `TransferAdimlari`, `HesapDurumuAdimlari`, `FaizAdimlari`, `HesapAcmaAdimlari` | İlgili işleve özgü adımlar |

Her adım cümlesi yalnızca bir sınıfta tanımlıdır. "… yapılır" adımları işlemin başarılı olmasını bekler; "… yapılmaya
çalışılır" adımları ise işlemi dener, olası hatayı saklar ve sonuç `Then` adımlarıyla doğrulanır.

**Not:** Tutarlar feature dosyalarında Cucumber'ın `{double}` parametresinin beklediği biçimde ondalık noktayla
yazılmıştır (ör. `1000.01` = 1.000,01 TL).

---

## 6. Entegrasyon ve API Testleri

API katmanı iki ayrı yolla test edilmiştir:

1. **MockMvc entegrasyon testleri** (JUnit): `src/test/java/tr/edu/sakarya/bil002/integration/AccountControllerIntegrationTest.java`.
   Uygulama `@SpringBootTest` + `MockMvc` ile ayağa kaldırılır. İstekler gerçek HTTP katmanından geçer:
   controller → doğrulama (`@Valid`) → servis → `GlobalExceptionHandler` → JSON cevap.
2. **Postman koleksiyonu**: `docs/postman/bankaccount.postman_collection.json` (ortam dosyası:
   `docs/postman/yerel.postman_environment.json`). Çalışan uygulamaya (`mvn spring-boot:run`, `http://localhost:8080`)
   gerçek HTTP istekleri gönderilir ve Collection Runner ile tek seferde çalıştırılır.

Kara ve beyaz kutu testleri servis katmanını doğrudan çağırdığı için HTTP durum kodlarını, istek gövdesi doğrulamasını
ve §7'deki hata JSON biçimini test edemez. Bu bölümdeki testler bu boşluğu kapatır.

### 6.1 MockMvc entegrasyon testleri

Her test kendi hesabını hazırlar (hazırlık servis üzerinden, test edilen işlem HTTP isteğiyle yapılır). Var olmayan hesap
için `0000000000` numarası kullanılır. Durum kodu yanında cevap gövdesi de doğrulanır (bakiye, durum, hata JSON alanları
`timestamp`, `status`, `error`, `message`, `path`).

**Özet:** 32 test — 28 geçti (✔), 4 hata yakaladı (✘, `@Tag("hata")`). Hata yakalayan testlerden biri (API-01) yeni bir
hatayı (H-13) ortaya çıkardı; diğer üçü kara kutuda bulunan hataların HTTP düzeyinde de görüldüğünü gösterir.

| Test ID | Test metodu | Metot | Endpoint | Beklenen Kod | Gerçekleşen Kod | Sonuç |
|---------|-------------|-------|----------|--------------|-----------------|-------|
| API-01 | `getAccount_bulunamayan_404Donmeli` | GET | `/api/accounts/0000000000` | 404 | 200 (boş gövde) | ✘ (H-13) |
| API-02 | `createAccount_gecerliIstek_201Donmeli` | POST | `/api/accounts` | 201 | 201 | ✔ |
| API-03 | `deposit_aktifHesap_200Donmeli` | POST | `/api/accounts/{no}/deposit` (500) | 200, bakiye 1.500 | 200, bakiye 1.500 | ✔ |
| API-04 | `deposit_eksikTutar_400VeHataFormati` | POST | `/api/accounts/{no}/deposit` (`{}`) | 400 + §7 hata JSON | 400 + §7 hata JSON | ✔ |
| API-05 | `createAccount_bosIsim_400Donmeli` | POST | `/api/accounts` (boş ad) | 400 | 400 | ✔ |
| API-06 | `createAccount_bozukJson_400Donmeli` | POST | `/api/accounts` (bozuk JSON) | 400 | 400 | ✔ |
| API-07 | `getAllAccounts_200VeListeDonmeli` | GET | `/api/accounts` | 200, dizi | 200, dizi | ✔ |
| API-08 | `getAccount_mevcutHesap_200Donmeli` | GET | `/api/accounts/{no}` | 200 | 200 | ✔ |
| API-09 | `deposit_dondurulmusHesap_409Donmeli` | POST | `/api/accounts/{no}/deposit` (FROZEN) | 409 | 409 | ✔ |
| API-10 | `deposit_limitAsimi_422Donmeli` | POST | `/api/accounts/{no}/deposit` (10.000,01) | 422 | 422 | ✔ |
| API-11 | `deposit_olmayanHesap_404Donmeli` | POST | `/api/accounts/0000000000/deposit` | 404 | 404 | ✔ |
| API-12 | `deposit_sifirTutar_400Donmeli` | POST | `/api/accounts/{no}/deposit` (0) | 400 | 200 | ✘ (H-01) |
| API-13 | `withdraw_gecerliCekim_200Donmeli` | POST | `/api/accounts/{no}/withdraw` (200) | 200, bakiye 800 | 200, bakiye 800 | ✔ |
| API-14 | `withdraw_yetersizBakiye_422Donmeli` | POST | `/api/accounts/{no}/withdraw` (bakiye + 0,01) | 422 | 422 | ✔ |
| API-15 | `withdraw_dondurulmusHesap_409Donmeli` | POST | `/api/accounts/{no}/withdraw` (FROZEN) | 409 | 200 | ✘ (H-07) |
| API-16 | `freeze_aktifHesap_200VeFrozen` | POST | `/api/accounts/{no}/freeze` | 200, FROZEN | 200, FROZEN | ✔ |
| API-17 | `freeze_kapaliHesap_409Donmeli` | POST | `/api/accounts/{no}/freeze` (CLOSED) | 409 | 409 | ✔ |
| API-18 | `unfreeze_dondurulmusHesap_200VeActive` | POST | `/api/accounts/{no}/unfreeze` | 200, ACTIVE | 200, ACTIVE | ✔ |
| API-19 | `unfreeze_aktifHesap_409Donmeli` | POST | `/api/accounts/{no}/unfreeze` (ACTIVE) | 409 | 409 | ✔ |
| API-20 | `close_sifirBakiye_200VeClosed` | POST | `/api/accounts/{no}/close` (bakiye 0) | 200, CLOSED | 200, CLOSED | ✔ |
| API-21 | `close_zatenKapali_409Donmeli` | POST | `/api/accounts/{no}/close` (CLOSED) | 409 | 409 | ✔ |
| API-22 | `interest_aktifHesap_200Donmeli` | POST | `/api/accounts/{no}/interest` (12.000) | 200, bakiye 12.030 | 200, bakiye 12.030 | ✔ |
| API-23 | `interest_dondurulmusHesap_409Donmeli` | POST | `/api/accounts/{no}/interest` (FROZEN) | 409 | 409 | ✔ |
| API-24 | `transactions_islemGecmisi_200VeListe` | GET | `/api/accounts/{no}/transactions` | 200, DEPOSIT kaydı | 200, DEPOSIT kaydı | ✔ |
| API-25 | `transactions_olmayanHesap_404Donmeli` | GET | `/api/accounts/0000000000/transactions` | 404 | 404 | ✔ |
| API-26 | `transfer_gecerliIstek_200VeMesaj` | POST | `/api/transactions/transfer` | 200 + mesaj; bakiyeler 700 / 800 | 200 + mesaj; 700 / 800 | ✔ |
| API-27 | `transfer_eksikAlan_400Donmeli` | POST | `/api/transactions/transfer` (toAccount yok) | 400 | 400 | ✔ |
| API-28 | `transfer_olmayanHedef_404Donmeli` | POST | `/api/transactions/transfer` (hedef yok) | 404 | 404 | ✔ |
| API-29 | `transfer_yetersizBakiye_422Donmeli` | POST | `/api/transactions/transfer` (yetersiz bakiye) | 422 | 422 | ✔ |
| API-30 | `transfer_ayniHesap_400Donmeli` | POST | `/api/transactions/transfer` (aynı hesap) | 400 | 200 | ✘ (H-06) |
| API-31 | `transactionsAlternatif_200Donmeli` | GET | `/api/transactions/{no}` | 200 | 200 | ✔ |
| API-32 | `transactionsAlternatif_olmayanHesap_404Donmeli` | GET | `/api/transactions/0000000000` | 404 | 404 | ✔ |

`GET /api/accounts/{no}/summary` uç noktası TDD testleriyle (Bölüm 4) kapsanmaktadır.

### 6.2 Postman koleksiyonu

Koleksiyon 6 klasörde 42 istekten ve 74 `pm.test` kontrolünden oluşur. Temel adres `{{baseUrl}}` ortam değişkeniyle
verilir; yerel ortamda `http://localhost:8080`, canlı serviste ise öğrenciye özel adres kullanılır (canlı ortam dosyası
token içerdiği için repoya eklenmemiştir).

**İstek zincirleme:** Hesap açan istekler cevaptaki `accountNumber` değerini `pm.environment.set(...)` ile bir değişkene
kaydeder (`hesapNo`, `cekimNo`, `limitNo`, `premiumNo`, `hedefNo`, `faizNo`); sonraki istekler bu numarayı adreste veya
gövdede kullanır. Örneğin `01 - Hesap aç` hesabı oluşturup numarasını `hesapNo`'ya yazar, `02 - Hesap bilgisi` ise
`GET {{baseUrl}}/api/accounts/{{hesapNo}}` ile aynı hesabın döndüğünü doğrular. Her klasör kendi hesabını açtığı için
koleksiyon tekrar tekrar çalıştırılabilir.

| Klasör | İstekler | Kapsam |
|--------|----------|--------|
| 1 - Hesap açma ve okuma | 01–07 | Hesap aç, oku, listele; geçersiz tür, boş ad, negatif bakiye, olmayan hesap |
| 2 - Para yatırma | 08–13 | Geçerli yatırma, 0 TL, limit üstü, eksik alan, olmayan hesap, bakiyenin değişmediği |
| 3 - Para çekme ve günlük limit | 14–23 | Geçerli çekim, yetersiz bakiye, negatif tutar, tüm bakiye, STANDARD 5.000 sınırı, PREMIUM 20.000 sınırı |
| 4 - Transfer | 24–30 | Geçerli transfer ve iki tarafın bakiyesi, aynı hesap, yetersiz bakiye, eksik alan |
| 5 - Hesap durumları | 31–38 | Dondur, dondurulmuş hesapta yatırma/çekme/transfer, tekrar dondur, aktifleştir, bakiyeli hesabı kapat |
| 6 - Faiz, özet ve işlem geçmişi | 39–42 | Aylık faiz, hesap özeti (TDD özelliği), işlem geçmişi |

Adında `[HATA H-xx]` geçen 11 istek gereksinimdeki doğru davranışı bekler; kırmızı çıkmaları uygulamadaki hatayı gösterir.

**Collection Runner sonucu (yerel, 6 Aralık 2026):** 42 istek, 74 test — **63 geçti, 11 kaldı, 0 script hatası**;
toplam süre 5,5 sn, ortalama yanıt süresi 33 ms.

![Postman Runner özeti](img/postman_ozet.png)

| İstek | Beklenen | Gerçekleşen | Hata |
|-------|----------|-------------|------|
| 06 - Negatif başlangıç bakiyesi | 400 | 201 | H-10 |
| 07 - Olmayan hesap | 404 | 200 | H-13 |
| 09 - Sıfır TL yatır | 400 | 200 | H-01 |
| 18 - Bakiyenin tamamını çek | 200 | 422 | H-02 |
| 23 - PREMIUM tam 20.000 çek | 200 | 422 | H-08 |
| 28 - Aynı hesaba transfer | 400 | 200 | H-06 |
| 33 - Dondurulmuştan para çek | 409 | 200 | H-07 |
| 34 - Dondurulmuşa transfer | 409 | 200 | H-05 |
| 35 - Tekrar dondur | 409 | 200 | H-04 |
| 38 - Bakiyeli hesabı kapat | 409 | 200 | H-03 |
| 40 - Aylık faiz %3 (1.000 TL) | bakiye 1.002,50 | bakiye 1.002 | H-09 |

![Postman Runner — kalan testler (1)](img/postman_hatalar.png)

![Postman Runner — kalan testler (2)](img/postman_hatalar2.png)

### 6.3 Değerlendirme

- **H-13 yalnızca HTTP katmanında görülebildi.** Servis katmanında var olmayan hesap doğru şekilde
  `AccountNotFoundException` fırlatıyor (kara kutu EP-34). Hata controller'dadır: `GET /{accountNumber}` metodu
  servisin `getAccount` metodu yerine `findAccount` (Optional) metodunu kullanıyor ve hesap yoksa `200 OK` dönüyor.
- **Postman, 13 hatanın 11'ini bağımsız bir araçla ve gerçek HTTP üzerinden yeniden doğruladı.** H-11 (FAILED kaydı)
  ve H-12 (önceki günlerin çekimleri) koleksiyona alınmadı: H-12 için zamanın ilerletilmesi gerekir; H-11 kara kutu ve
  servis düzeyinde kanıtlanmıştır.
- Doğru çalışan senaryolarda (`@Valid` alan kontrolleri, 404/409/422 eşlemeleri, §7 hata JSON biçimi) uygulama
  gereksinimlere uygun davranmıştır.

---

## 7. Performans Testi Sonuçları

### 7.1 Test düzeni

- **Araç:** Apache JMeter 5.6.3, komut satırı (non-GUI) modu. Test planı: `performans/bankaccount-yuk-testi.jmx`.
- **Hedef:** Canlı servis (`https://lab.mykucukkara.com/s/<TOKEN>`, öğrenciye özel örnek). Adres, kullanıcı sayısı ve
  süre komut satırından `-J` parametreleriyle verilir; token test planına ve sonuç dosyalarına yazılmamıştır.
- **Yük:** 50 eşzamanlı sanal kullanıcı, 10 sn kademeli başlatma (ramp-up), her senaryo 60 sn. Senaryolar sırayla çalışır.
- **Çalıştırma:** 7 Aralık 2026, 13:32–13:34. Komut:

```
jmeter -n -t performans/bankaccount-yuk-testi.jmx -Jprotokol=https -Jsunucu=lab.mykucukkara.com -Jport=443
       -Jonek=/s/<TOKEN> -Jkullanici=50 -Jrampa=10 -Jsure=60 -Jjmeter.save.saveservice.url=false
       -l performans/sonuclar/canli.jtl -e -o performans/sonuclar/rapor
```

| Adım | Ne yapar |
|------|----------|
| 0 - Hazırlık (setUp, 1 kez) | Bakiyesi 0 olan PREMIUM bir hesap (Senaryo A) ve 10.000'er TL'lik iki STANDARD hesap (Senaryo B) açar |
| A - Aynı hesaba eşzamanlı para yatırma | 50 kullanıcı 60 sn boyunca **aynı** hesaba 10'ar TL yatırır |
| B - Eşzamanlı karşılıklı transfer | 50 kullanıcı 60 sn boyunca iki hesap arasında A→B ve B→A 1'er TL transfer yapar |
| 9 - Kontrol (tearDown, 1 kez) | **Tutarlılık:** A'da `bakiye = başarılı yatırma sayısı × 10`; B'de `A + B = 20.000` olmalıdır |

Başarılı istek sayıları test boyunca ortak bir sayaçla (`AtomicLong`) tutulur; kontrol adımı bu sayıyı sunucudan okunan
bakiyeyle karşılaştırır ve tutmazsa başarısız olur. Böylece test yalnızca hızı değil, eşzamanlı yük altında **verinin
doğruluğunu** da ölçer.

### 7.2 Sonuçlar (canlı servis, 50 kullanıcı)

| Senaryo | Kullanıcı Sayısı | İstek | Ort. Yanıt Süresi (ms) | Medyan (ms) | 90p (ms) | 95p (ms) | Max (ms) | Throughput (istek/sn) | Hata % |
|---------|------------------|-------|------------------------|-------------|----------|----------|----------|-----------------------|--------|
| A - Para yatır 10 TL | 50 | 18.824 | 145,3 | 140 | 161 | 175 | 697 | 313,1 | 0,00 |
| B - Transfer A → B 1 TL | 50 | 9.386 | 146,9 | 139 | 171 | 197 | 471 | 156,1 | 3,80 |
| B - Transfer B → A 1 TL | 50 | 9.360 | 145,8 | 139 | 169 | 192 | 517 | 156,5 | 3,80 |
| **Toplam** (hazırlık ve kontrol dahil) | 50 | **37.576** | **145,9** | **139** | **169** | **192** | **894** | **303,6** | **1,90** |

APDEX (T = 500 ms) toplamda **0,981**'dir. Transferlerdeki 713 hatanın tamamı `500 Internal Server Error`
("Beklenmeyen bir hata oluştu") cevabıdır; para yatırmada hiç hata yoktur. Kalan 2 hata, tutarlılık kontrollerinin
kendisidir (aşağıda).

**Tutarlılık kontrolü:**

| Senaryo | Başarılı istek | Beklenen | Gerçekleşen | Fark |
|---------|----------------|----------|-------------|------|
| A - Aynı hesaba yatırma | 18.824 yatırma (hepsi 200 OK) | Bakiye 188.240 TL | Bakiye 117.250 TL | **−70.990 TL** (%37,7 kayıp) |
| B - Karşılıklı transfer | 18.033 transfer | A + B = 20.000 TL | 9.991 + 10.023 = 20.014 TL | **+14 TL** (para yoktan oluştu) |

![JMeter HTML rapor - özet](img/jmeter_dashboard.png)

![JMeter HTML rapor - istatistik tablosu](img/jmeter_istatistik.png)

![JMeter konsolu - tutarlılık kontrolü](img/jmeter_tutarlilik.png)

Ham sonuçlar: `performans/sonuclar/canli.jtl`; HTML rapor: `performans/sonuclar/rapor/index.html`; 5 kullanıcıyla
yapılan bağlantı denemesi: `performans/sonuclar/canli-deneme.jtl`.

### 7.3 Yerel ön deneme

Test planı canlı servise uygulanmadan önce yerelde (`localhost`, JMeter arayüzü, 5 kullanıcı, senaryo başına 10 sn)
denenmiştir. Aynı tutarsızlıklar küçük yükte de ortaya çıktı: Senaryo A'da 3.561 başarılı yatırmaya karşın bakiye
35.610 TL yerine 8.670 TL oldu (−26.940 TL); Senaryo B'de toplam 20.043 TL oldu (+43 TL) ve transferlerin ~%5'i 500
döndü. Canlı serviste 5 kullanıcıyla yapılan bağlantı denemesi de aynı yönde sonuç verdi (−210 TL; toplam 19.998 TL).
Ekran görüntüleri: `performans/sonuclar/yerel/`.

### 7.4 Değerlendirme

- **Darboğaz yok:** 50 eşzamanlı kullanıcıda isteklerin %90'ı 170 ms, %99'u yaklaşık 250 ms altında yanıtlandı; saniyede
  ~300 istek işlendi ve yanıt süreleri test boyunca kararlı kaldı. Sistem hız açısından bu yükü rahatça kaldırıyor.
- **Eşzamanlılık iki ciddi hataya yol açtı:**
  1. **H-14:** Aynı hesaba eşzamanlı yatırmalarda sunucu her isteğe "başarılı" dediği hâlde tutarların %38'i bakiyeye
     yansımadı (kayıp güncelleme). Hata oranı %0 göründüğü için bu kayıp yalnızca tutarlılık kontrolüyle fark edilebildi.
  2. **H-15:** Eşzamanlı transferlerde iki hesabın toplam parası değişti (yerelde +43 TL, canlıda +14 TL ve denemede
     −2 TL; yani para hem kaybolabiliyor hem yoktan oluşabiliyor) ve geçerli transferlerin %3,8'i 500 hatası aldı.
- **Sonuç:** Yalnızca yanıt süresi ve hata yüzdesine bakılsaydı sistem "%98 başarılı ve hızlı" görünecekti. Tutarlılık
  kontrolü sayesinde, tek kullanıcılı testlerin (kara/beyaz kutu, BDD, API, Postman) hiçbirinde görülemeyen iki kritik
  veri bütünlüğü hatası bulunmuştur. Ayrıntılar Bölüm 9'dadır.

---

## 8. CI/CD Pipeline

Pipeline (`.github/workflows/ci.yml`) `main` dalına yapılan her push'ta çalışır: Checkstyle → derleme →
`@hata` etiketi olmayan testler (geçmek zorunda) → `@hata` etiketli testler (kırmızı olmaları beklenir) →
JaCoCo raporu. Hatayı yakalayan testler `@Tag("hata")` ile etiketlendiği için pipeline yeşil kalmaktadır.

Proje boyunca her adım (kara kutu, beyaz kutu, TDD'nin kırmızı/yeşil/yeniden düzenleme adımları, BDD, entegrasyon,
Postman, performans, rapor bölümleri) ayrı commit'lerle gönderilmiş ve tüm çalıştırmalar yeşil tamamlanmıştır.

![GitHub Actions - yeşil çalıştırmalar](img/ci_yesil.png)

Pipeline her çalıştırmada `@hata` etiketli testlerin özetini Actions "Summary" sayfasına yazar. Son çalıştırmada
**38 `@hata` testinin 38'i kırmızıdır**, yani hepsi hatayı yakalamaktadır (19 kara kutu, 2 beyaz kutu, 4 entegrasyon,
13 BDD senaryo satırı). Geçen hata testi yoktur (0), yani hiçbir kasıtlı hata gözden kaçmamaktadır.

![GitHub Actions Summary - @hata özeti: 38 / 38 / 0](img/ci_hata_ozeti.png)

---

## 9. Bulunan Hatalar

### 9.1 Özet

| Hata No | Açıklama | İhlal Edilen Gereksinim | Hangi Teknikle Bulundu | Etki Seviyesi |
|---------|----------|-------------------------|------------------------|---------------|
| H-01 | 0 TL para yatırma reddedilmiyor | R-2.2 | BVA (alt sınır 0) | Orta |
| H-02 | Bakiyenin tamamı çekilemiyor | R-3.4 | BVA (tutar = bakiye) | Orta |
| H-03 | Bakiyesi sıfır olmayan hesap kapatılabiliyor | R-7.2, §4.2 | Durum geçişi | Kritik |
| H-04 | Zaten dondurulmuş hesap tekrar dondurulabiliyor | R-5.1, §4.2 | Durum geçişi | Yüksek |
| H-05 | Dondurulmuş/kapalı hedef hesaba transfer yapılabiliyor | R-4.3 | Karar tablosu | Kritik |
| H-06 | Aynı hesaba transfer reddedilmiyor | R-4.4 | Karar tablosu | Yüksek |
| H-07 | Dondurulmuş hesaptan para çekilebiliyor; kapalı hesapta durum kontrolü yapılmıyor | R-3.3, §4.3, §7 | EP (geçersiz durum sınıfı) | Yüksek |
| H-08 | PREMIUM hesapta tam 20.000 TL günlük çekim reddediliyor | R-3.5, §3 | Karar tablosu (hesap türü × tutar) + BVA | Orta |
| H-09 | Aylık faiz kuruşa yuvarlanmıyor, kuruşlar kayboluyor | R-8.3 | EP (gereksinimlerdeki örnek tablo) | Kritik |
| H-10 | Negatif başlangıç bakiyesiyle hesap açılabiliyor | R-1.4 | BVA (alt sınırın hemen altı) | Yüksek |
| H-11 | Reddedilen yatırma/çekim için FAILED işlem kaydı oluşmuyor | R-2.7, R-3.8, §6 | EP (§6 işlem kaydı tablosu) | Düşük |
| H-12 | Günlük çekim limitine önceki günlerin çekimleri de sayılıyor | G-6, §3, R-3.5 | Beyaz kutu (test verisinin zamanını kontrol etme) | Yüksek |
| H-13 | Var olmayan hesap sorgulanınca 404 yerine 200 OK dönüyor | R-10.2, §7 | API / entegrasyon testi (MockMvc) | Orta |
| H-14 | Aynı hesaba eşzamanlı para yatırmalarda tutarlar kayboluyor (kayıp güncelleme) | R-2.5 | Performans (JMeter yük testi + tutarlılık kontrolü) | Kritik |
| H-15 | Eşzamanlı transferlerde toplam para değişiyor ve geçerli transferler 500 alıyor | G-5, R-4.6 | Performans (JMeter yük testi + tutarlılık kontrolü) | Kritik |

**Etki dağılımı:** 5 Kritik (H-03, H-05, H-09, H-14, H-15) · 5 Yüksek (H-04, H-06, H-07, H-10, H-12) · 4 Orta (H-01, H-02, H-08, H-13) · 1 Düşük (H-11)

**BDD senaryolarıyla da yakalanan hatalar** (bkz. Bölüm 5): H-02 ve H-07 (`para_cekme.feature`), H-03 ve H-04
(`hesap_durumu.feature`), H-05 ve H-06 (`transfer.feature`), H-08 (`gunluk_limit.feature`), H-09 (`faiz.feature`),
H-10 (`hesap_acma.feature`). Böylece bu hatalar hem birim testleriyle hem de iş diliyle yazılmış senaryolarla
gösterilmiştir.

**API düzeyinde de yakalanan hatalar** (bkz. Bölüm 6): MockMvc entegrasyon testleri H-01, H-06, H-07 ve H-13'ü;
Postman koleksiyonu H-01…H-10 ve H-13'ü (11 hata) gerçek HTTP istekleriyle yeniden göstermiştir.

**Yalnızca eşzamanlı yük altında görülen hatalar** (bkz. Bölüm 7): H-14 ve H-15, tek kullanıcılı testlerde ortaya çıkmaz;
JMeter ile 50 eşzamanlı kullanıcı altında, test sonunda bakiyelerin matematiksel tutarlılığı kontrol edilerek bulunmuştur.

### 9.2 Hata Kayıtları

#### H-01 — 0 TL para yatırma reddedilmiyor
- **İhlal edilen gereksinim:** R-2.2 ("amount <= 0 (0 dahil) reddedilir")
- **Yeniden üretme:** STANDARD hesap aç (bakiye 1.000) → `deposit(hesapNo, 0.0)`
- **Beklenen:** İşlem reddedilmeli (API'de 400), bakiye 1.000 kalmalı
- **Gerçekleşen:** İstisna fırlatılmadı, işlem kabul edildi
- **Yakalayan test:** `AccountServiceBlackBoxTest.deposit_sifirMiktar_reddedilmeli`, `AccountServiceBlackBoxTest.deposit_sifirTL_sinirDegeri`
- **Teknik:** BVA (alt sınır). Negatif tutar (-100) doğru reddedildiği için (EP-03) yalnızca sınır değeri olan 0 bu hatayı ortaya çıkardı.
- **Etki:** Orta (sınır değerde yanlış davranış)

#### H-02 — Bakiyenin tamamı çekilemiyor
- **İhlal edilen gereksinim:** R-3.4 ("Bakiyenin tamamı çekilebilir (çekim sonrası bakiye 0 olabilir)")
- **Yeniden üretme:** STANDARD hesap aç (bakiye 1.000) → `withdraw(hesapNo, 1000.0)`
- **Beklenen:** Çekim kabul edilmeli, bakiye 0 olmalı
- **Gerçekleşen:** `InsufficientBalanceException: Yetersiz bakiye`
- **Yakalayan test:** `AccountServiceBlackBoxTest.withdraw_tamBakiye_cekilebilmeli`
- **Teknik:** BVA (tutar = bakiye sınırı). Bakiyeden 0,01 fazla çekim doğru reddediliyor (BVA-06).
- **Etki:** Orta (sınır değerde yanlış davranış). Ek etki: bakiyeli bir hesap çekimle sıfırlanamadığı için R-7.2 gereği kapatılamaz hâle gelir. Tam bakiye **transferi** doğru çalışmaktadır (DT-K7), yani aynı kural iki işlemde farklı uygulanmıştır.

#### H-03 — Bakiyesi sıfır olmayan hesap kapatılabiliyor
- **İhlal edilen gereksinim:** R-7.2 ("Bakiye tam olarak 0 olmalıdır. Bakiyesi olan hesap kapatılamaz"), §4.2 (ACTIVE/FROZEN + closeAccount + bakiye ≠ 0 → Reddedilir)
- **Yeniden üretme:** STANDARD hesap aç (bakiye 500) → `closeAccount(hesapNo)`; ayrıca: hesap aç (500) → `freezeAccount` → `closeAccount`
- **Beklenen:** Kapatma reddedilmeli (API'de 409), durum ACTIVE/FROZEN kalmalı
- **Gerçekleşen:** İstisna fırlatılmadı, hesap kapatıldı
- **Yakalayan test:** `AccountServiceBlackBoxTest.hesap_aktifBakiyeliKapatma_reddedilmeli`, `AccountServiceBlackBoxTest.hesap_dondurulmusBakiyeliKapatma_reddedilmeli`
- **Teknik:** Durum geçişi (§4.2 tablosunun tüm satırları)
- **Etki:** Kritik (müşterinin parası kapalı hesapta kalır; CLOSED son durum olduğundan para geri alınamaz)

#### H-04 — Zaten dondurulmuş hesap tekrar dondurulabiliyor
- **İhlal edilen gereksinim:** R-5.1 ("Zaten FROZEN veya CLOSED olan hesap için reddedilir"), §4.2
- **Yeniden üretme:** STANDARD hesap aç (500) → `freezeAccount` → `freezeAccount`
- **Beklenen:** İkinci dondurma reddedilmeli (API'de 409)
- **Gerçekleşen:** İstisna fırlatılmadı, işlem kabul edildi
- **Yakalayan test:** `AccountServiceBlackBoxTest.hesap_dondurulmusTekrarDondurma_reddedilmeli`
- **Teknik:** Durum geçişi
- **Etki:** Yüksek (yasaklı durum geçişine izin veriliyor; bakiye etkilenmediği için pratik etkisi sınırlı)

#### H-05 — Dondurulmuş/kapalı hedef hesaba transfer yapılabiliyor
- **İhlal edilen gereksinim:** R-4.3 ("Her iki hesap da ACTIVE olmalıdır. Kaynak veya hedef hesap FROZEN / CLOSED ise transfer reddedilir"), §4.3
- **Yeniden üretme:** Kaynak hesap aç (1.000), hedef hesap aç (500) → hedefi `freezeAccount` → `transfer(kaynak, hedef, 300)`. Aynısı CLOSED hedef (bakiye 0, kapatılmış) ile.
- **Beklenen:** Transfer reddedilmeli (API'de 409), iki bakiye de değişmemeli
- **Gerçekleşen:** İstisna fırlatılmadı, transfer gerçekleşti
- **Yakalayan test:** `AccountServiceBlackBoxTest.transfer_hedefDondurulmus_reddedilmeli`, `AccountServiceBlackBoxTest.transfer_hedefKapali_reddedilmeli`
- **Teknik:** Karar tablosu. Kaynak FROZEN iken transfer doğru reddediliyor (DT-K2); yalnızca hedef durumu değiştirildiğinde hata ortaya çıktı.
- **Etki:** Kritik (para, işlem yapılamayan bir hesaba aktarılıyor; CLOSED hesaptan geri alınamaz)

#### H-06 — Aynı hesaba transfer reddedilmiyor
- **İhlal edilen gereksinim:** R-4.4 ("Bir hesaptan aynı hesaba transfer reddedilir")
- **Yeniden üretme:** Hesap aç (1.000) → `transfer(hesapNo, hesapNo, 300)`
- **Beklenen:** Transfer reddedilmeli (API'de 400)
- **Gerçekleşen:** İstisna fırlatılmadı, transfer kabul edildi
- **Yakalayan test:** `AccountServiceBlackBoxTest.transfer_ayniHesap_reddedilmeli`
- **Teknik:** Karar tablosu
- **Etki:** Yüksek (yasaklı işleme izin veriliyor)

#### H-07 — Dondurulmuş hesaptan para çekilebiliyor; kapalı hesapta durum kontrolü yapılmıyor
- **İhlal edilen gereksinim:** R-3.3 ("Hesap ACTIVE olmalıdır. FROZEN veya CLOSED hesaptan çekim reddedilir"), §4.3, §7 ("FROZEN/CLOSED hesapta işlem → 409")
- **Yeniden üretme:** (a) STANDARD hesap aç (1.000) → `freezeAccount` → `withdraw(hesapNo, 100)`; (b) STANDARD hesap aç (0) → `closeAccount` → `withdraw(hesapNo, 50)`
- **Beklenen:** (a) Çekim reddedilmeli (API'de 409), bakiye 1.000 kalmalı; (b) hesap durumu hatası (409) ile reddedilmeli
- **Gerçekleşen:** (a) İstisna fırlatılmadı, çekim yapıldı; (b) durum hiç kontrol edilmediği için çekim yalnızca bakiye 0 olduğundan "yetersiz bakiye" (422) ile reddediliyor — kapalı hesap tesadüfen korunuyor, yanlış hata kodu dönüyor
- **Yakalayan test:** `AccountServiceBlackBoxTest.withdraw_dondurulmusHesap_reddedilmeli` (EP-08), `AccountServiceBlackBoxTest.withdraw_kapaliHesap_durumHatasiVermeli` (EP-35)
- **Teknik:** EP (hesap durumu için geçersiz sınıflar: FROZEN ve CLOSED). FROZEN ve CLOSED hesaba yatırma doğru reddediliyor (EP-04, EP-05); durum kontrolü işlemler arasında tutarsız. CLOSED durumu, izlenebilirlik kontrolünde R-3.3'ün ikinci yarısının testsiz kaldığı görülünce eklenmiştir.
- **Etki:** Yüksek (dondurulmuş hesaptan para çıkışına izin veriliyor)

#### H-08 — PREMIUM hesapta tam 20.000 TL günlük çekim reddediliyor
- **İhlal edilen gereksinim:** R-3.5, §3 ("Limitler kapsayıcıdır… Bir PREMIUM hesaptan bir gün içinde toplam tam 20.000,00 TL çekilebilir")
- **Yeniden üretme:** PREMIUM hesap aç (bakiye 30.000) → `withdraw(hesapNo, 20000.0)`
- **Beklenen:** Çekim kabul edilmeli, bakiye 10.000 olmalı
- **Gerçekleşen:** `LimitExceededException: Günlük çekim limiti aşıldı: 20000.0 TL` (API'de 422 beklenir)
- **Yakalayan test:** `AccountServiceBlackBoxTest.limit_premium_tamGunlukLimit_kabul`
- **Teknik:** Karar tablosu (hesap türü × tutar) + BVA. STANDARD hesapta tam 5.000 TL doğru kabul ediliyor (DT-L1); hata yalnızca PREMIUM'da.
- **Etki:** Orta (sınır değerde yanlış davranış)

#### H-09 — Aylık faiz kuruşa yuvarlanmıyor, kuruşlar kayboluyor
- **İhlal edilen gereksinim:** R-8.3 ("Aylık faiz … kuruşa yuvarlanır (2 ondalık, yarım yukarı)"), §5.8 örnek tablosu
- **Yeniden üretme:** STANDARD hesap aç (1.000,00) → `calculateInterest(hesapNo)`; aynısı PREMIUM 1.000,00 ve PREMIUM 2.500,50 ile
- **Beklenen / Gerçekleşen:**

  | Hesap | Bakiye | Beklenen yeni bakiye | Gerçekleşen |
  |-------|--------|----------------------|-------------|
  | STANDARD | 1.000,00 | 1.002,50 | 1.002,00 |
  | PREMIUM | 1.000,00 | 1.004,17 | 1.004,00 |
  | PREMIUM | 2.500,50 | 2.510,92 | 2.510,50 |

  INTEREST işlem kaydındaki tutar da 4,17 yerine 4,00 olarak kaydediliyor.
- **Yakalayan test:** `AccountServiceBlackBoxTest.faiz_standart1000_ornek1`, `AccountServiceBlackBoxTest.faiz_premium1000_ornek2_yuvarlama`, `AccountServiceBlackBoxTest.faiz_premium2500_50_ornek4_yuvarlama`, `AccountServiceBlackBoxTest.faiz_islemKaydi_interestSuccess`, `AccountServiceWhiteBoxTest.calculateInterest_kusuratliBakiye_kurusDikkateAlinmali`
- **Teknik:** EP (gereksinimlerdeki örnek tablonun tüm satırları) + beyaz kutu. Faizi tam TL çıkan örnekler (12.000 → 30,00 ve 0 → 0,00) doğru sonuç verdiğinden, yalnızca kuruşlu faiz üreten örnekler hatayı ortaya çıkardı. Kod incelemesi (Bölüm 3.4) iki nedeni gösterdi: bakiyenin kuruşu `longValue()` ile atılıyor ve tam sayı bölmesi yapılıyor. Beyaz kutu testi WB-03 (bakiye 1.000,99 → beklenen 1.003,49, gerçekleşen 1.002,99) birinci nedeni ayrıca kanıtladı.
- **Etki:** Kritik (yanlış bakiye — müşteri her faiz uygulamasında kuruş kaybediyor)

#### H-10 — Negatif başlangıç bakiyesiyle hesap açılabiliyor
- **İhlal edilen gereksinim:** R-1.4 ("initialBalance negatif ise reddedilir")
- **Yeniden üretme:** `createAccount("Bakiye Bir", "STANDARD", -0.01)`
- **Beklenen:** Hesap açılmamalı (API'de 400)
- **Gerçekleşen:** İstisna fırlatılmadı, hesap açıldı
- **Yakalayan test:** `AccountServiceBlackBoxTest.create_negatifBaslangicBakiyesi_reddedilmeli`
- **Teknik:** BVA (alt sınırın hemen altı). Sınırın kendisi (0) doğru kabul ediliyor (BVA-12).
- **Etki:** Yüksek (negatif bakiyeli hesap oluşturulmasına izin veriliyor)

#### H-11 — Reddedilen yatırma/çekim için FAILED işlem kaydı oluşmuyor
- **İhlal edilen gereksinim:** R-2.7, R-3.8 ("Reddedilen denemede … FAILED durumunda işlem kaydı oluşturulur"), R-9.2, §6
- **Yeniden üretme:** STANDARD hesap aç (1.000) → `deposit(hesapNo, -100.0)` (reddedilir) → `getTransactionHistory(hesapNo)`. Aynısı `withdraw(hesapNo, 2000.0)` (yetersiz bakiye) ile.
- **Beklenen:** Geçmişte 1 kayıt: DEPOSIT (veya WITHDRAWAL) / FAILED, balanceAfter = 1.000
- **Gerçekleşen:** İşlem geçmişi boş, hiç kayıt oluşmuyor
- **Yakalayan test:** `AccountServiceBlackBoxTest.gecmis_reddedilenYatirma_failedKaydi`, `AccountServiceBlackBoxTest.gecmis_reddedilenCekim_failedKaydi`
- **Teknik:** EP (§6 işlem kaydı tablosunun satırları)
- **Etki:** Düşük (kayıt eksikliği). Ayrıca bkz. Bölüm 2.3.2 L6 notu.

#### H-12 — Günlük çekim limitine önceki günlerin çekimleri de sayılıyor
- **İhlal edilen gereksinim:** G-6 ("Gün … 00:00:00 – 23:59:59 aralığıdır"), §3 ("Günlük çekim limiti hesaplanırken yalnızca o gün … yapılmış başarılı WITHDRAWAL işlemleri toplanır. Önceki günlerin çekimleri … limite dahil edilmez. Her gün limit sıfırlanır."), R-3.5
- **Yeniden üretme:** STANDARD hesap aç (bakiye 20.000) → veritabanına **dün** tarihli 5.000 TL WITHDRAWAL/SUCCESS kaydı ekle → `withdraw(hesapNo, 100.0)`
- **Beklenen:** Bugünkü çekim toplamı 0 olduğundan çekim kabul edilmeli, bakiye 19.900 olmalı
- **Gerçekleşen:** `LimitExceededException: Günlük çekim limiti aşıldı: 5000.0 TL`
- **Yakalayan test:** `AccountServiceWhiteBoxTest.gunlukLimit_dunkuCekimler_sayilmamali` (karşılaştırma: `gunlukLimit_bugunkuCekimler_sayilmali` ✔)
- **Teknik:** Beyaz kutu. `TransactionService.getDailyWithdrawalTotal` incelendiğinde tarih filtresi olmadığı görüldü; test verisinin zaman damgası kontrol edilerek hata kanıtlandı. Kara kutu testlerinde zaman ilerletilemediği için bu hata yalnızca beyaz kutu yaklaşımıyla bulunabildi.
- **Etki:** Yüksek (iş kuralının ihlali: günlük limit fiilen hesabın ömrü boyunca geçerli bir toplam limite dönüşüyor; limitini dolduran müşteri sonraki günlerde de çekim yapamıyor)

#### H-13 — Var olmayan hesap sorgulanınca 404 yerine 200 OK dönüyor
- **İhlal edilen gereksinim:** R-10.2 ("Hesap mevcut değilse `404 Not Found` döner"), §7 ("Hesap bulunamadı → `404 Not Found`")
- **Yeniden üretme:** `GET /api/accounts/0000000000`
- **Beklenen:** `404 Not Found` ve §7 biçiminde hata JSON'u
- **Gerçekleşen:** `200 OK`, cevap gövdesi boş
- **Yakalayan test:** `AccountControllerIntegrationTest.getAccount_bulunamayan_404Donmeli` (API-01); Postman `07 - Olmayan hesap (404) [HATA H-13]`
- **Teknik:** API / entegrasyon testi. Servis katmanı doğru davranıyor (kara kutu EP-34'te `getAccount` istisna fırlatıyor); hata yalnızca HTTP katmanı test edildiğinde görüldü. Kod incelemesi (Bölüm 3.4) nedeni gösterdi: controller `findAccount` (Optional) kullanıp boş sonuçta `ResponseEntity.ok(null)` dönüyor. Aynı kontrolcüdeki diğer uç noktalar (`/deposit`, `/transactions` vb.) olmayan hesapta doğru şekilde 404 döndüğünden hata yalnızca bu uç noktaya özgüdür.
- **Etki:** Orta (yanlış durum kodu: istemci hesabın bulunamadığını anlayamıyor, boş cevabı başarılı sanabilir)

#### H-14 — Aynı hesaba eşzamanlı para yatırmalarda tutarlar kayboluyor (kayıp güncelleme)
- **İhlal edilen gereksinim:** R-2.5 ("Başarılı işlemde: `yeni bakiye = eski bakiye + amount`")
- **Yeniden üretme:** PREMIUM hesap aç (bakiye 0) → 50 eşzamanlı kullanıcı 60 sn boyunca aynı hesaba `POST /api/accounts/{no}/deposit` `{"amount": 10}` gönderir → test sonunda `GET /api/accounts/{no}` ile bakiye okunur (JMeter planı: `performans/bankaccount-yuk-testi.jmx`, Senaryo A)
- **Beklenen:** Her başarılı (200 OK) yatırma bakiyeye yansımalı: 18.824 × 10 = **188.240 TL**
- **Gerçekleşen:** Bakiye **117.250 TL**; 70.990 TL (%37,7) kayıp. İsteklerin hiçbiri hata almadı (hata %0). Yerel ön denemede (5 kullanıcı) de aynı hata görüldü: 3.561 yatırma, beklenen 35.610 TL, gerçek 8.670 TL.
- **Yakalayan test:** JMeter `9 - Kontrol` → "bakiye = basarili yatirma x 10 mu?" (JSR223 Assertion)
- **Teknik:** Performans / yük testi + tutarlılık kontrolü. Tek kullanıcılı testlerde istekler sırayla geldiği için görülemez. Kod incelemesi (Bölüm 3.4) olası nedeni gösterdi: bakiye kilitsiz "oku → topla → yaz" ile güncelleniyor.
- **Etki:** Kritik (müşteriye "başarılı" denilip para kayboluyor; hata hiçbir yerde görünmüyor, sessiz veri kaybı)

#### H-15 — Eşzamanlı transferlerde toplam para değişiyor ve geçerli transferler 500 alıyor
- **İhlal edilen gereksinim:** G-5 ("İşlem birden fazla hesabı etkiliyorsa … ya tamamı gerçekleşir ya hiçbiri gerçekleşmez"), R-4.6 ("kaynak bakiyeden `amount` düşülür, hedef bakiyeye `amount` eklenir")
- **Yeniden üretme:** 10.000'er TL'lik iki ACTIVE STANDARD hesap aç → 50 eşzamanlı kullanıcı 60 sn boyunca `POST /api/transactions/transfer` ile A→B ve B→A 1'er TL gönderir → test sonunda iki bakiye okunur (JMeter Senaryo B)
- **Beklenen:** Transfer para yaratmaz/yok etmez: A + B = **20.000 TL**. Tüm istekler geçerli olduğundan (hesaplar aktif, bakiye yeterli) 200 dönmeli.
- **Gerçekleşen:** A + B = 9.991 + 10.023 = **20.014 TL** (+14 TL). 18.746 transferin 713'ü (%3,8) `500 Internal Server Error` ("Beklenmeyen bir hata oluştu") aldı. Yerel ön denemede toplam 20.043 TL (+43 TL), canlı bağlantı denemesinde 19.998 TL (−2 TL) oldu; yani para hem kaybolabiliyor hem yoktan oluşabiliyor.
- **Yakalayan test:** JMeter `9 - Kontrol` → "A + B = 20000 mi?" (JSR223 Assertion); 500 cevapları Senaryo B istatistiklerinde
- **Teknik:** Performans / yük testi + tutarlılık kontrolü. Kod incelemesi (Bölüm 3.4) olası nedeni gösterdi: hesap satırları kilitlenmeden güncelleniyor; ters yönlü eşzamanlı transferler kilit çakışmasına yol açabiliyor. Sunucu logu canlı ortamda görülemediği için 500'ün kesin istisnası doğrulanamamıştır.
- **Etki:** Kritik (bankanın toplam parası değişiyor; geçerli müşteri işlemleri rastgele başarısız oluyor)

### 9.3 Canlı servis kabul / keşif testi

Bölüm 6.2'deki Postman koleksiyonu, değiştirilmeden canlı servise karşı da çalıştırılmıştır (7 Aralık 2026, 14:03).
Yalnızca ortam değişmiştir: `BIL002-Canli` ortamında `baseUrl = https://lab.mykucukkara.com/s/<TOKEN>`. Bu ortam token
içerdiği için yalnızca Postman'de tutulmuş, repoya eklenmemiştir; ekran görüntülerinde adresler kapatılmıştır.

| | Yerel (`localhost`) | Canlı servis |
|---|---|---|
| İstek / test | 42 / 74 | 42 / 74 |
| Geçen / kalan / script hatası | 63 / 11 / 0 | 61 / 13 / 0 |
| Toplam süre / ort. yanıt | 5,5 sn / 33 ms | 22,4 sn / 437 ms |

**Bulgular:**
- **11 hatanın 11'i canlı serviste de birebir tekrarlandı** (H-01…H-10, H-13). Hatalar yerel ortama özgü değildir,
  uygulamanın kendisindedir.
- **Tek fark — `GET /api/accounts/{no}/summary` canlıda 404:** Bu uç nokta Bölüm 4'te TDD ile bu projeye eklenen yeni
  özelliktir; canlı servis özgün (şablon) uygulamayı çalıştırdığı için bu özelliği içermez. Bir hata değil, iki ortam
  arasındaki sürüm farkıdır. Fazladan kalan 2 test bu tek isteğe aittir (durum kodu ve gövde kontrolü).
- **Yalnızca canlı serviste ve eşzamanlı yük altında görülen bulgular:** H-14 ve H-15 (Bölüm 7). Tek kullanıcılı Postman
  çalıştırması bu hataları göstermez; 50 eşzamanlı kullanıcıyla ve bakiyelerin tutarlılık kontrolüyle ortaya çıkmıştır.
- Canlı servis 50 eşzamanlı kullanıcıda kararlı kaldı (p90 169 ms); test sırasında servis kesintisi yaşanmadı.

![Postman canlı çalıştırma - özet](img/postman_canli_ozet.png)

![Postman canlı çalıştırma - kalan testler (adresler kapatılmıştır)](img/postman_canli_hatalar.png)

---

## 10. Sonuç ve Değerlendirme

Kısım 1'de **15 hata** bulunmuştur: 5 Kritik · 5 Yüksek · 4 Orta · 1 Düşük. Yaklaşık 165 otomatik test (73 kara kutu,
12 beyaz kutu, 3 TDD, 45 BDD çalıştırması, 32 entegrasyon), 42 istekli bir Postman koleksiyonu ve bir JMeter yük testi
yazılmıştır.

### 10.1 Hangi teknik hangi hatayı buldu?

| Hata | EP | BVA | Karar T. | Durum G. | Beyaz kutu | Statik | BDD | API (MockMvc) | Postman | Performans |
|------|----|-----|----------|----------|------------|--------|-----|---------------|---------|------------|
| H-01 0 TL yatırma | | ✔ | | | | | | ✔ | ✔ | |
| H-02 Tam bakiye çekilemiyor | | ✔ | | | | | ✔ | | ✔ | |
| H-03 Bakiyeli hesap kapanıyor | | | | ✔ | | | ✔ | | ✔ | |
| H-04 Tekrar dondurma | | | | ✔ | | | ✔ | | ✔ | |
| H-05 Kapalı/donuk hedefe transfer | | | ✔ | | | | ✔ | | ✔ | |
| H-06 Aynı hesaba transfer | | | ✔ | | | | ✔ | ✔ | ✔ | |
| H-07 Donuk hesaptan çekim | ✔ | | | | | | ✔ | ✔ | ✔ | |
| H-08 PREMIUM 20.000 sınırı | | ✔ | ✔ | | | | ✔ | | ✔ | |
| H-09 Faiz yuvarlama | ✔ | | | | ✔ | ✔ | ✔ | | ✔ | |
| H-10 Negatif başlangıç bakiyesi | | ✔ | | | | | ✔ | | ✔ | |
| H-11 FAILED kaydı yok | ✔ | | | | | | | | | |
| H-12 Günlük limit tarih filtresi | | | | | ✔ | | | | | |
| H-13 Olmayan hesap 200 | | | | | | | | ✔ | ✔ | |
| H-14 Eşzamanlı yatırma kaybı | | | | | | | | | | ✔ |
| H-15 Eşzamanlı transfer tutarsızlığı | | | | | | | | | | ✔ |

- **Sınır değer analizi** sınır operatörü hatalarını (H-01, H-02, H-08, H-10) yakaladı; aynı kuralların sınır dışı
  değerleri (ör. −100 TL) doğru çalıştığı için bu hatalar yalnızca tam sınırda görüldü.
- **Durum geçişi** ve **karar tablosu**, kuralların kombinasyonlarında unutulmuş kontrolleri (H-03, H-04, H-05, H-06)
  sistematik olarak ortaya çıkardı.
- **BDD**, kara kutuda bulunan hataların 9'unu iş diliyle yazılmış senaryolarla yeniden gösterdi; **Postman** 11
  hatayı gerçek HTTP üzerinden, yerelde ve canlı serviste aynı şekilde doğruladı.

### 10.2 Yalnızca belirli bir teknikle bulunabilen hatalar

- **H-12 → yalnızca beyaz kutu:** Kara kutu testinde zaman ilerletilemediği için "dünkü çekimler bugünün limitine
  sayılıyor mu?" sorusu sınanamadı; kod okunup test verisine dün tarihli kayıt eklenerek bulundu.
- **H-13 → yalnızca HTTP katmanı (API/Postman):** Servis katmanı doğru çalışıyor; hata controller'da olduğu için servisi
  doğrudan çağıran testler göremedi.
- **H-14, H-15 → yalnızca performans testi:** Tek kullanıcılı testlerde istekler sırayla geldiği için hiç ortaya çıkmadı.
  Üstelik yük testinin hata yüzdesi (%0 – %1,9) ve hızı iyi görünüyordu; hata ancak test sonunda bakiyelerin
  matematiksel tutarlılığı kontrol edilince görüldü. Bu, performans testinde yalnızca süre ölçmenin yetmediğini gösterdi.
- **H-11 → yalnızca kara kutu (EP, §6 tablosu):** Reddedilen işlemlerin kaydı API cevabında görünmediği için diğer
  tekniklerde gözden kaçtı.
- **H-09** ise en çok teknikle görülen hatadır; statik analiz aracı (IntelliJ) bu hatayı kodu çalıştırmadan da buldu.

### 10.3 Baştan başlasaydım neyi farklı yapardım?

- **Statik analizi en başta çalıştırırdım.** IntelliJ incelemesi H-09'u saniyeler içinde gösterdi; kod incelemesi de
  kilit eksikliğini erkenden işaret ediyordu. Testleri bu ipuçlarına göre önceliklendirmek zaman kazandırırdı.
- **Eşzamanlılığı daha erken test ederdim.** En kritik iki hata en son, yük testinde çıktı. JUnit içinde birkaç iş
  parçacığıyla aynı hesaba yatırma yapan küçük bir test, bu riski geliştirme aşamasında yakalayabilirdi.
- **Zamanı test edilebilir kılmayı önerirdim.** Günlük limit gibi tarihe bağlı kurallar için uygulamaya sabitlenebilir bir
  saat (`Clock`) verilseydi H-12 kara kutu testiyle de bulunabilirdi.
- **Test kimliklerini ve izlenebilirliği baştan planlardım.** Gereksinim → test ID → hata no eşlemesini ilk günden bir
  tabloda tutmak, raporu yazarken ve aynı hatayı farklı tekniklerle doğrularken işi kolaylaştırdı; bunu daha da erken
  kurardım.
- **Her aracın sınırını bilerek kullanırdım:** Checkstyle'ın 0 ihlal vermesi kodun doğru olduğu anlamına gelmiyor; JMeter'ın
  %0 hata vermesi verinin doğru olduğu anlamına gelmiyor. Her teknik farklı bir hata sınıfını görüyor, bu yüzden
  birlikte kullanılmaları gerekiyor.

---

# KISIM 2 — Selenium + Cucumber (Web Otomasyonu)

**Repo:** https://github.com/Hayrunnisatn/bil002-selenium-24010903028 · Kurulum ve çalıştırma ayrıntıları reponun
`README.md` dosyasındadır.

### K2.1 Seçilen Uygulama
- **Site / uygulama:** https://the-internet.herokuapp.com — UI otomasyonu alıştırması için hazırlanmış, herkese açık
  deneme sitesi (75 örnek sayfa).
- **Neden seçildi:**
  - Otomasyon amacıyla yapılmış, reklam/açılır pencere içermeyen ve uzun süredir kararlı bir site; testler
    değerlendirme günü de aynı şekilde çalışabilir.
  - Kayıt gerektirmez; giriş sayfası demo hesabını (`tomsmith` / `SuperSecretPassword!`) kendisi verir. Gerçek
    kişisel hesap, CAPTCHA, 2FA veya ödeme akışı yoktur.
  - Sonradan yüklenen, eklenen, silinen ve etkinleşen öğeler (Dynamic Loading, Dynamic Controls) içerdiği için
    açık bekleme stratejisini göstermek için uygundur.
  - Çok sayıda bağımsız sayfa olduğu için kendi akış ve senaryo seçimimizi yapabildik.
- **Test edilen akışlar (5 sayfa / işlev):**
  1. **Giriş ve güvenli alan** (`/login`, `/secure`): geçerli giriş, çıkış, giriş yapmadan erişim, geçersiz bilgiler
  2. **Dinamik yükleme** (`/dynamic_loading/1`, `/dynamic_loading/2`): butona basınca birkaç saniye sonra gelen içerik
  3. **Dinamik kontroller** (`/dynamic_controls`): onay kutusunu kaldırma/geri ekleme, metin kutusunu etkinleştirme
  4. **Açılır menü** (`/dropdown`): varsayılan durum ve seçim
  5. **Onay kutuları** (`/checkboxes`): işaretleme ve işaret kaldırma

**Teknoloji:** Java 17 · Maven · Selenium WebDriver 4.25 (sürücü Selenium Manager ile otomatik) · Cucumber-JVM 7.18.1
(`cucumber-java`, `cucumber-junit-platform-engine`) · JUnit 5 Platform Suite · Google Chrome.

### K2.2 Senaryo Tablosu

| Feature Dosyası | Senaryo Sayısı | Pozitif/Negatif | Scenario Outline? | Kısa Açıklama |
|-----------------|----------------|-----------------|-------------------|---------------|
| `giris.feature` | 4 senaryo, 8 çalıştırma | 2 pozitif, 6 negatif | ✔ Geçersiz bilgilerle giriş (5 örnek: yanlış kullanıcı adı, yanlış şifre, boş kullanıcı adı, boş şifre, büyük harfli kullanıcı adı) | Geçerli giriş, çıkış, giriş yapmadan `/secure`'a erişim engeli, hatalı girişlerde doğru hata mesajı |
| `dinamik_icerik.feature` | 3 senaryo, 4 çalıştırma | 4 pozitif | ✔ Dinamik yükleme örnek 1 (gizli öğe) ve örnek 2 (sonradan oluşturulan öğe) | Geç yüklenen metin, onay kutusunun kaldırılıp geri eklenmesi, devre dışı metin kutusunun etkinleştirilip kullanılması |
| `form_ogeleri.feature` | 3 senaryo, 4 çalıştırma | 4 pozitif | ✔ Açılır menü seçenekleri (Option 1, Option 2) | Açılır menünün varsayılan durumu ve seçim, onay kutularının durumunun değiştirilmesi |
| **Toplam** | **10 senaryo, 16 çalıştırma** | **10 pozitif, 6 negatif** | **3 Scenario Outline** | |

Her senaryoda en az bir doğrulama vardır (sayfa başlığı, adres, bildirim mesajı, öğe metni, öğenin görünür/etkin/
işaretli olması, seçili seçenek). Senaryolar iş diliyle yazılmıştır; locator ve kod ayrıntısı Gherkin'de yer almaz.

Örnek (`giris.feature`):

```gherkin
Scenario Outline: Geçersiz bilgilerle giriş reddedilir
  Given giriş sayfasındayım
  When "<kullanici>" kullanıcı adı ve "<sifre>" şifresiyle giriş yaparım
  Then giriş sayfasında kalmalıyım
  And "<mesaj>" mesajını görmeliyim

  Examples:
    | durum                  | kullanici | sifre                | mesaj                     |
    | yanlış kullanıcı adı   | ayse      | SuperSecretPassword! | Your username is invalid! |
    | yanlış şifre           | tomsmith  | yanlisSifre123       | Your password is invalid! |
    | boş kullanıcı adı      |           | SuperSecretPassword! | Your username is invalid! |
    | boş şifre              | tomsmith  |                      | Your password is invalid! |
    | büyük harfli kullanıcı | TOMSMITH  | SuperSecretPassword! | Your username is invalid! |
```

### K2.3 Page Object Model Yapısı

| Page Sınıfı | Sorumluluğu (hangi sayfa/eleman) |
|-------------|----------------------------------|
| `BasePage` | Tüm sayfaların ortak atası: `WebDriverWait` ile bekleme metotları (görünür, tıklanabilir, kaybolma, metin gelme), sitenin her sayfasındaki bildirim kutusu (`#flash`), adres/başlık |
| `LoginPage` | `/login`: kullanıcı adı (`#username`), şifre (`#password`), giriş butonu (`button[type='submit']`); `girisYap()`, `girisSayfasindaMi()` |
| `SecureAreaPage` | `/secure`: sayfa başlığı (`h2`), çıkış bağlantısı (`a[href='/logout']`); `acildiMi()`, `cikisYap()`, `dogrudanAc()` |
| `DynamicLoadingPage` | `/dynamic_loading/{1,2}`: Start butonu, yükleniyor göstergesi (`#loading`), sonuç metni (`#finish h4`) |
| `DynamicControlsPage` | `/dynamic_controls`: onay kutusu ve Remove/Add butonu, metin kutusu ve Enable/Disable butonu, ilgili durum mesajları |
| `DropdownPage` | `/dropdown`: açılır menü (`#dropdown`), Selenium `Select` sınıfıyla seçim |
| `CheckboxesPage` | `/checkboxes`: onay kutuları (`#checkboxes input[type='checkbox']`); sıraya göre işaretle/kaldır/durum |

Destek sınıfları: `DriverFactory` (Chrome'u açar/kapatır; `-Dheadless=true` ile penceresiz), `Hooks` (her senaryoda
tarayıcıyı açıp kapatır; senaryo başarısız olursa ekran görüntüsünü HTML rapora ekler ve `target/ekran-goruntuleri/`'ne
kaydeder), `CucumberTestRunner` (`@Suite` + `@SelectClasspathResource("features")`).

**Adım tanımları** (`GirisAdimlari`, `DinamikIcerikAdimlari`, `FormOgeleriAdimlari`) hiçbir locator içermez; yalnızca
page sınıflarının metotlarını çağırır ve JUnit `assert` metotlarıyla doğrulama yapar. Bütün locator'lar ilgili page
sınıfının en üstünde `private static final By` sabitleri olarak tutulur; sitenin bir öğesi değişirse yalnızca tek bir
satır güncellenir.

### K2.4 Bekleme (Wait) Stratejisi

- **Yalnızca açık bekleme (explicit wait):** `WebDriverWait` + `ExpectedConditions`, en fazla 15 saniye.
- **`Thread.sleep` hiçbir yerde kullanılmaz.** Örtük bekleme (implicit wait) bilinçli olarak 0'a ayarlanmıştır; iki
  bekleme türü karıştırıldığında beklenmedik uzun gecikmeler oluşabilir.
- Bekleme metotları `BasePage`'te toplanmıştır, page sınıfları bunları kullanır:

| Durum | Kullanılan koşul | Nerede |
|-------|------------------|--------|
| Öğe görünene kadar | `visibilityOfElementLocated` | Sayfa açılınca formun yüklenmesi; Dynamic Loading'de sonuç metni (~5 sn) |
| Tıklamadan önce | `elementToBeClickable` | Tüm butonlar; Dynamic Controls'ta etkinleşen metin kutusu |
| Öğe kaybolana kadar | `invisibilityOfElementLocated` | Remove'dan sonra onay kutusunun sayfadan silinmesi |
| Metin gelene kadar | `textToBePresentInElementLocated` | "It's gone!", "It's back!", "It's enabled!" mesajları |
| Adres değişene kadar | `urlContains` | Girişten sonra `/secure`, çıkıştan sonra `/login` |
| Kısa süreli kontrol | Ayrı, 0,5 sn'lik `WebDriverWait` | Yükleniyor göstergesinin artık görünmediğinin doğrulanması |

### K2.5 Karşılaşılan Sorunlar ve Çözümler

| Sorun | Çözüm |
|-------|-------|
| Giriş butonunun `id`'si yok (`<button class="radius" type="submit">`) | Chrome Geliştirici Araçları ile HTML incelendi; formda tek gönder butonu olduğu için CSS seçici `button[type='submit']` kullanıldı (`class` gibi görünüme bağlı özellikler tercih edilmedi) |
| Dynamic Loading'de iki örnek farklı davranıyor: örnek 1'de sonuç öğesi sayfada var ama gizli, örnek 2'de hiç yok | "Henüz görünmüyor" kontrolü beklemesiz `findElements(...)` + `isDisplayed()` ile yapıldı (öğe yoksa da gizliyse de doğru sonuç); sonuç için `visibilityOfElementLocated` ile beklendi |
| Dynamic Controls'ta butona basıldıktan hemen sonra okunan mesaj, bir önceki işlemin mesajı olabiliyor (zamanlama/yarış durumu) | Mesaj "görünene kadar" değil, **beklenen metin gelene kadar** (`textToBePresentInElementLocated`) beklendi; ayrıca işlem metotları onay kutusu kaybolana/geri gelene kadar bekliyor |
| Bildirim kutusunun metni kapatma işareti ("×") ve satır sonu içeriyor | Tam eşitlik yerine `contains` ile doğrulandı |
| Scenario Outline'da boş kullanıcı adı/şifre örneği | Gherkin'de boş hücre `""` olarak geçer; `{string}` parametresi boş metni de yakaladığı için ayrı adım gerekmedi |
| Surefire varsayılan olarak yalnızca `*Test`/`*Tests` adlı sınıfları çalıştırıyor, `CucumberTestRunner` atlanıyordu | `pom.xml`'de surefire `<includes>` ile koşucu sınıfı açıkça eklendi |
| İskelet aşamasında `NoTestsDiscoveredException` (henüz feature yokken JUnit Suite boş takımı hata sayıyor) | Beklenen bir durumdu; ilk senaryo eklenince kendiliğinden çözüldü |
| Feature dosyası yanlış adla (`giriss.feature`) oluşturulup sonra doğru adla yeniden yazılınca ilk senaryo iki kez çalıştı | Eski dosya `git rm` ile silindi; `target/` altındaki eski kopya için `mvn clean test` çalıştırıldı |
| CI'da ekran olmadığı için tarayıcı penceresi açılamaz | `-Dheadless=true` parametresiyle Chrome `--headless=new` modunda çalıştırıldı |

### K2.6 Çalıştırma Sonucu

**Yerel (Windows 11, Chrome, `mvn test`):** 16 senaryo çalıştırması, **16 geçti, 0 kaldı**; süre ≈ 1 dk 36 sn.
Cucumber HTML raporu: `target/cucumber-rapor/cucumber.html` (bir kopyası repoda `docs/cucumber-rapor.html`).

![Cucumber HTML raporu - 16 PASSED](img/k2_cucumber_rapor.png)

**GitHub Actions (Ubuntu, headless Chrome, `mvn -B test -Dheadless=true`):** Her push'ta otomatik çalışır; ilk çalıştırma
**yeşil**, süre 1 dk 19 sn. Cucumber HTML raporu çalıştırmanın "Artifacts" bölümüne yüklenir
(`.github/workflows/ui-testleri.yml`).

![GitHub Actions - UI testleri yeşil](img/k2_actions_yesil.png)

**Uygulanan öneri (bonus) maddeleri:** başarısız senaryoda ekran görüntüsü (Cucumber `@After` kancası), headless modun
parametreyle açılıp kapanması, GitHub Actions ile otomatik koşma, Cucumber HTML raporunun üretilip repoya eklenmesi.

**Commit geçmişi:** iskelet → ilk giriş senaryosu → giriş senaryolarının tamamı → dinamik içerik → form öğeleri →
README + CI; her adım ayrı commit olarak gönderilmiştir.
