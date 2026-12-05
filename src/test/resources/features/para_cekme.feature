# Gereksinimler: R-3.1 – R-3.8
# Adım tanımları: OrtakAdimlar.java, ParaCekmeAdimlari.java

Feature: Para Çekme
  Müşteri hesabından para çekmek istiyor

  Scenario: Geçerli miktarda para çekme
    Given aktif bir hesap mevcut ve bakiyesi 1000 TL
    When hesaptan 300 TL çekilir
    Then bakiye 700 TL olmalı
    And işlem geçmişinde WITHDRAWAL kaydı bulunmalı

  Scenario Outline: Geçersiz tutarla para çekme girişimi
    Given aktif bir hesap mevcut ve bakiyesi 1000 TL
    When hesaptan <tutar> TL çekilmeye çalışılır
    Then işlem reddedilmeli
    And bakiye değişmemeli

    Examples:
      | tutar   |
      | 0       |
      | -100    |
      | 1000.01 |

  # Rapor: H-02
  @hata
  Scenario: Bakiyenin tamamını çekme
    Given aktif bir hesap mevcut ve bakiyesi 1000 TL
    When hesaptan 1000 TL çekilmeye çalışılır
    Then işlem başarılı olmalı
    And bakiye 0 TL olmalı

  # Rapor: H-07
  @hata
  Scenario: Dondurulmuş hesaptan para çekme girişimi
    Given dondurulmuş bir hesap mevcut ve bakiyesi 1000 TL
    When hesaptan 100 TL çekilmeye çalışılır
    Then işlem reddedilmeli
    And bakiye değişmemeli
