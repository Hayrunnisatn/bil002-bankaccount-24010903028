# Gereksinimler: R-3.5, §3 (hesap türleri ve limitler)
# Adım tanımları: OrtakAdimlar.java, ParaCekmeAdimlari.java

Feature: Günlük Para Çekme Limiti
  Banka, hesap türüne göre günlük çekim limitini uygulamak istiyor

  Scenario Outline: Günlük limitin tam sınırında çekim
    Given <tur> türünde aktif bir hesap mevcut ve bakiyesi 30000 TL
    When hesaptan <tutar> TL çekilmeye çalışılır
    Then işlem başarılı olmalı

    Examples:
      | tur      | tutar |
      | STANDARD | 5000  |

    # Rapor: H-08
    @hata
    Examples: PREMIUM sınırı
      | tur     | tutar |
      | PREMIUM | 20000 |

  Scenario Outline: Günlük limiti aşan çekim girişimi
    Given <tur> türünde aktif bir hesap mevcut ve bakiyesi 30000 TL
    When hesaptan <tutar> TL çekilmeye çalışılır
    Then işlem reddedilmeli
    And bakiye değişmemeli

    Examples:
      | tur      | tutar    |
      | STANDARD | 5000.01  |
      | PREMIUM  | 20000.01 |

  Scenario: Gün içindeki çekimler toplanır
    Given aktif bir hesap mevcut ve bakiyesi 20000 TL
    When hesaptan 3000 TL çekilir
    And hesaptan 2000 TL çekilir
    And hesaptan 0.01 TL çekilmeye çalışılır
    Then işlem reddedilmeli
    And bakiye 15000 TL olmalı

  Scenario: Reddedilen çekim denemesi limite sayılmaz
    Given aktif bir hesap mevcut ve bakiyesi 20000 TL
    When hesaptan 6000 TL çekilmeye çalışılır
    And hesaptan 5000 TL çekilmeye çalışılır
    Then işlem başarılı olmalı
    And bakiye 15000 TL olmalı
