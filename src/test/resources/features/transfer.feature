# Gereksinimler: R-4.1 – R-4.8, G-5
# Adım tanımları: OrtakAdimlar.java, TransferAdimlari.java

Feature: Hesaplar Arası Transfer
  Müşteri bir hesaptan başka bir hesaba para göndermek istiyor

  Scenario: İki aktif hesap arasında transfer
    Given gönderen hesap aktif ve bakiyesi 1000 TL
    And alıcı hesap aktif ve bakiyesi 500 TL
    When gönderen hesaptan alıcı hesaba 300 TL transfer edilir
    Then gönderen hesabın bakiyesi 700 TL olmalı
    And alıcı hesabın bakiyesi 800 TL olmalı

  Scenario: Yetersiz bakiyeyle transfer girişimi
    Given gönderen hesap aktif ve bakiyesi 1000 TL
    And alıcı hesap aktif ve bakiyesi 500 TL
    When gönderen hesaptan alıcı hesaba 1000.01 TL transfer edilmeye çalışılır
    Then işlem reddedilmeli
    And gönderen hesabın bakiyesi 1000 TL olmalı
    And alıcı hesabın bakiyesi 500 TL olmalı

  Scenario: Gönderen hesap dondurulmuşken transfer girişimi
    Given gönderen hesap dondurulmuş ve bakiyesi 1000 TL
    And alıcı hesap aktif ve bakiyesi 500 TL
    When gönderen hesaptan alıcı hesaba 300 TL transfer edilmeye çalışılır
    Then işlem reddedilmeli
    And alıcı hesabın bakiyesi 500 TL olmalı

  # Rapor: H-05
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

  # Rapor: H-06
  @hata
  Scenario: Aynı hesaba transfer girişimi
    Given gönderen hesap aktif ve bakiyesi 1000 TL
    When gönderen hesaptan gönderen hesaba 300 TL transfer edilmeye çalışılır
    Then işlem reddedilmeli
    And gönderen hesabın bakiyesi 1000 TL olmalı
