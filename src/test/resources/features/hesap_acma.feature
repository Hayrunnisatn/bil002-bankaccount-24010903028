# Gereksinimler: R-1.1 – R-1.7
# Adım tanımları: OrtakAdimlar.java, HesapAcmaAdimlari.java

Feature: Hesap Açma
  Müşteri bankada yeni bir hesap açmak istiyor

  Scenario: Geçerli bilgilerle hesap açma
    When "Ayşe Yılmaz" adına STANDARD türünde 1000 TL bakiyeyle hesap açılır
    Then hesap durumu aktif olmalı
    And bakiye 1000 TL olmalı
    And hesap numarası 10 haneli olmalı ve 0 ile başlamamalı

  Scenario: Başlangıç bakiyesi verilmeden hesap açma
    When "Ali Veli" adına PREMIUM türünde başlangıç bakiyesi verilmeden hesap açılır
    Then hesap durumu aktif olmalı
    And bakiye 0 TL olmalı

  Scenario Outline: Geçersiz bilgilerle hesap açma girişimi
    When "<ad>" adına <tur> türünde 100 TL bakiyeyle hesap açılmaya çalışılır
    Then işlem reddedilmeli

    Examples:
      | ad          | tur      |
      |             | STANDARD |
      | Ayşe Yılmaz | standard |
      | Ayşe Yılmaz | GOLD     |

  # Rapor: H-10
  @hata
  Scenario: Negatif başlangıç bakiyesiyle hesap açma girişimi
    When "Ayşe Yılmaz" adına STANDARD türünde -0.01 TL bakiyeyle hesap açılmaya çalışılır
    Then işlem reddedilmeli
