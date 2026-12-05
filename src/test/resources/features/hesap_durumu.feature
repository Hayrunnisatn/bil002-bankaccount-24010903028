# Gereksinimler: §4.2 durum geçiş tablosu, R-5.x, R-6.x, R-7.x
# Adım tanımları: OrtakAdimlar.java, HesapDurumuAdimlari.java

Feature: Hesap Durumu Yönetimi
  Banka bir hesabı dondurmak, dondurmasını kaldırmak veya kapatmak istiyor

  Scenario Outline: İzin verilen durum geçişleri
    Given <baslangic> bir hesap mevcut ve bakiyesi 0 TL
    When hesaba <islem> işlemi uygulanır
    Then hesap durumu <sonuc> olmalı

    Examples:
      | baslangic   | islem    | sonuc       |
      | aktif       | dondurma | dondurulmuş |
      | dondurulmuş | çözme    | aktif       |
      | aktif       | kapatma  | kapalı      |
      | dondurulmuş | kapatma  | kapalı      |

  Scenario Outline: İzin verilmeyen durum geçişleri
    Given <baslangic> bir hesap mevcut ve bakiyesi <bakiye> TL
    When hesaba <islem> işlemi uygulanmaya çalışılır
    Then işlem reddedilmeli
    And hesap durumu <baslangic> olmalı

    Examples:
      | baslangic | islem    | bakiye |
      | aktif     | çözme    | 500    |
      | kapalı    | dondurma | 0      |
      | kapalı    | çözme    | 0      |
      | kapalı    | kapatma  | 0      |

    # Rapor: H-03 (bakiyeli hesap kapatma), H-04 (tekrar dondurma)
    @hata
    Examples: Uygulamada izin verilen yasaklı geçişler
      | baslangic   | islem    | bakiye |
      | aktif       | kapatma  | 500    |
      | dondurulmuş | kapatma  | 500    |
      | dondurulmuş | dondurma | 500    |

  Scenario: Dondurma ve çözme bakiyeyi değiştirmez
    Given aktif bir hesap mevcut ve bakiyesi 750 TL
    When hesaba dondurma işlemi uygulanır
    And hesaba çözme işlemi uygulanır
    Then hesap durumu aktif olmalı
    And bakiye 750 TL olmalı
