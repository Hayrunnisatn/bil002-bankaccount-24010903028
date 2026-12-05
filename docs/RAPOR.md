# BIL 002 Dönem Projesi Test Raporu

**Öğrenci Adı:** Hayrunnisa TAN
**Öğrenci No:** 24010903028
**Tarih:**
**Kısım 1 Repo URL (BankAccount):** https://github.com/Hayrunnisatn/bil002-bankaccount-24010903028
**Kısım 2 Repo URL (Selenium + Cucumber):**

---

# KISIM 1 — BankAccount API Testleri

## 1. Statik Test Sonuçları
(SonarQube / Checkstyle bulguları)

| # | Araç | Dosya:Satır | Kural / Bulgu | Önem | Yorum |
|---|------|-------------|---------------|------|-------|
| 1 | | | | | |

---

## 2. Kara Kutu Test Vakaları

Tüm kara kutu testleri `src/test/java/tr/edu/sakarya/bil002/blackbox/AccountServiceBlackBoxTest.java`
dosyasındadır ve yalnızca Gereksinimler belgesi esas alınarak, kaynak kod okunmadan tasarlanmıştır.
Her test kendi hesabını oluşturur; reddedilen işlemlerde bakiyenin değişmediği (G-4) ayrıca doğrulanır.
Hatayı yakalayan testler `@Tag("hata")` ile etiketlenmiştir.

**Özet:** 40 test — 29 geçti (✔), 11 hata yakaladı (✘, `@Tag("hata")`). Bulunan hata sayısı: 8 (bkz. Bölüm 9).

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

Denklik sınıfları: tutar için {tutar ≤ 0 → geçersiz (0 ve negatifler ayrı temsil edildi), 0 < tutar ≤ limit → geçerli,
tutar > limit → geçersiz}; hesap durumu için {ACTIVE → geçerli, FROZEN → geçersiz, CLOSED → geçersiz}.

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

- Branch Coverage: %
- Statement Coverage: %

| Metot | Dal (koşul) | Test Metodu | Kapsandı mı? |
|-------|-------------|-------------|--------------|
| | | | |

---

## 4. TDD Uygulaması
(Hangi özellik için, nasıl uygulandı)

- **Özellik:**
- **Kırmızı (Red):** Yazılan başarısız test ve hata çıktısı
- **Yeşil (Green):** Testi geçiren en küçük kod değişikliği
- **Yeniden düzenleme (Refactor):** Yapılan iyileştirme
- **İlgili commit'ler:**

---

## 5. BDD Senaryoları
(Feature dosyalarının listesi ve açıklamaları)

| Feature Dosyası | Senaryo Sayısı | Açıklama | Sonuç |
|-----------------|----------------|----------|-------|
| | | | |

---

## 6. Entegrasyon ve API Testleri
(Postman koleksiyonu özeti)

| Test ID | Metot | Endpoint | Beklenen Kod | Gerçekleşen Kod | Sonuç |
|---------|-------|----------|--------------|-----------------|-------|
| API-01 | | | | | ✔ / ✘ |

---

## 7. Performans Testi Sonuçları
(JMeter raporu özeti, grafik)

| Senaryo | Kullanıcı Sayısı | Ort. Yanıt Süresi (ms) | 90p (ms) | Throughput (istek/sn) | Hata % |
|---------|------------------|------------------------|----------|-----------------------|--------|
| | | | | | |

---

## 8. CI/CD Pipeline
(GitHub Actions ekran görüntüsü)

Pipeline (`.github/workflows/ci.yml`) `main` dalına yapılan her push'ta çalışır: Checkstyle → derleme →
`@hata` etiketi olmayan testler (geçmek zorunda) → `@hata` etiketli testler (kırmızı olmaları beklenir) →
JaCoCo raporu. Hatayı yakalayan testler `@Tag("hata")` ile etiketlendiği için pipeline yeşil kalmaktadır.

<!-- Ekran görüntüsü: docs/img/ altına eklenecek -->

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
| H-07 | Dondurulmuş hesaptan para çekilebiliyor | R-3.3, §4.3 | EP (geçersiz durum sınıfı) | Yüksek |
| H-08 | PREMIUM hesapta tam 20.000 TL günlük çekim reddediliyor | R-3.5, §3 | Karar tablosu (hesap türü × tutar) + BVA | Orta |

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

#### H-07 — Dondurulmuş hesaptan para çekilebiliyor
- **İhlal edilen gereksinim:** R-3.3 ("Hesap ACTIVE olmalıdır. FROZEN veya CLOSED hesaptan çekim reddedilir"), §4.3
- **Yeniden üretme:** STANDARD hesap aç (1.000) → `freezeAccount` → `withdraw(hesapNo, 100)`
- **Beklenen:** Çekim reddedilmeli (API'de 409), bakiye 1.000 kalmalı
- **Gerçekleşen:** İstisna fırlatılmadı, çekim yapıldı
- **Yakalayan test:** `AccountServiceBlackBoxTest.withdraw_dondurulmusHesap_reddedilmeli`
- **Teknik:** EP (hesap durumu için geçersiz sınıf). FROZEN hesaba yatırma doğru reddediliyor (EP-04); durum kontrolü işlemler arasında tutarsız.
- **Etki:** Yüksek (dondurulmuş hesaptan para çıkışına izin veriliyor)

#### H-08 — PREMIUM hesapta tam 20.000 TL günlük çekim reddediliyor
- **İhlal edilen gereksinim:** R-3.5, §3 ("Limitler kapsayıcıdır… Bir PREMIUM hesaptan bir gün içinde toplam tam 20.000,00 TL çekilebilir")
- **Yeniden üretme:** PREMIUM hesap aç (bakiye 30.000) → `withdraw(hesapNo, 20000.0)`
- **Beklenen:** Çekim kabul edilmeli, bakiye 10.000 olmalı
- **Gerçekleşen:** `LimitExceededException: Günlük çekim limiti aşıldı: 20000.0 TL` (API'de 422 beklenir)
- **Yakalayan test:** `AccountServiceBlackBoxTest.limit_premium_tamGunlukLimit_kabul`
- **Teknik:** Karar tablosu (hesap türü × tutar) + BVA. STANDARD hesapta tam 5.000 TL doğru kabul ediliyor (DT-L1); hata yalnızca PREMIUM'da.
- **Etki:** Orta (sınır değerde yanlış davranış)

---

## 10. Sonuç ve Değerlendirme

---

# KISIM 2 — Selenium + Cucumber (Web Otomasyonu)

### K2.1 Seçilen Uygulama
- **Site / uygulama:**
- **Neden seçildi:**
- **Test edilen akışlar (en az 2):**

### K2.2 Senaryo Tablosu

| Feature Dosyası | Senaryo Sayısı | Pozitif/Negatif | Scenario Outline? | Kısa Açıklama |
|-----------------|----------------|-----------------|-------------------|---------------|
| | | | | |

### K2.3 Page Object Model Yapısı

| Page Sınıfı | Sorumluluğu (hangi sayfa/eleman) |
|-------------|----------------------------------|
| | |

### K2.4 Bekleme (Wait) Stratejisi

### K2.5 Karşılaşılan Sorunlar ve Çözümler

### K2.6 Çalıştırma Sonucu
