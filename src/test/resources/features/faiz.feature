# Gereksinimler: R-8.1 – R-8.5 ve §5.8 örnek tablosu
# Adım tanımları: OrtakAdimlar.java, FaizAdimlari.java

Feature: Aylık Faiz Hesaplama
  Banka aktif hesaplara aylık faiz uygulamak istiyor

  Scenario Outline: Gereksinimlerdeki örneklerle aylık faiz
    Given <tur> türünde aktif bir hesap mevcut ve bakiyesi <bakiye> TL
    When hesaba aylık faiz uygulanır
    Then bakiye <yeniBakiye> TL olmalı

    Examples:
      | tur      | bakiye | yeniBakiye |
      | STANDARD | 12000  | 12030      |
      | STANDARD | 0      | 0          |

    # Rapor: H-09 (faiz kuruşa yuvarlanmıyor)
    @hata
    Examples: Kuruşlu faiz çıkan örnekler
      | tur      | bakiye  | yeniBakiye |
      | STANDARD | 1000    | 1002.50    |
      | PREMIUM  | 1000    | 1004.17    |
      | PREMIUM  | 2500.50 | 2510.92    |

  Scenario: Faiz işlem geçmişine kaydedilir
    Given STANDARD türünde aktif bir hesap mevcut ve bakiyesi 12000 TL
    When hesaba aylık faiz uygulanır
    Then işlem geçmişinde INTEREST kaydı bulunmalı

  Scenario: Dondurulmuş hesaba faiz uygulanamaz
    Given dondurulmuş bir hesap mevcut ve bakiyesi 1000 TL
    When hesaba aylık faiz uygulanmaya çalışılır
    Then işlem reddedilmeli
    And bakiye değişmemeli
