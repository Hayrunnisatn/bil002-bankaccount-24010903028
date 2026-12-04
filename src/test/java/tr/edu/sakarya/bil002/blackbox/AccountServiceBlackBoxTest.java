package tr.edu.sakarya.bil002.blackbox;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import tr.edu.sakarya.bil002.service.AccountService;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import tr.edu.sakarya.bil002.model.Account;

/**
 * Kara kutu testleri: yalnızca docs/GEREKSINIMLER.md belgesine bakarak yazılmalıdır.
 * Kaynak kodu okumadan, girdi/çıktı davranışını test edin.
 */
@ExtendWith(SpringExtension.class)
@SpringBootTest
class AccountServiceBlackBoxTest {

    @Autowired
    private AccountService accountService;

    // ===================== EP TESTLERİ — Denklik Sınıfı Bölümleme =====================

    @Test
    void deposit_gecerliMiktar_basarili() {
        // EP-01 | R-2.5: Geçerli tutar yatırılabilmeli
        Account hesap = accountService.createAccount("Ali Veli", "STANDARD", 1000.0);
        accountService.deposit(hesap.getAccountNumber(), 500.0);
        double yeniBakiye = accountService.getAccount(hesap.getAccountNumber()).getBalance();
        assertEquals(1500.0, yeniBakiye, 0.001);
    }

    @Tag("hata")
    @Test
    void deposit_sifirMiktar_reddedilmeli() {
        // EP-02 | R-2.2: 0 TL yatırma reddedilmeli, bakiye değişmemeli (G-4). Rapor: H-01
        Account hesap = accountService.createAccount("Ayşe Kaya", "STANDARD", 1000.0);
        assertThrows(Exception.class,
                () -> accountService.deposit(hesap.getAccountNumber(), 0.0));
        double bakiye = accountService.getAccount(hesap.getAccountNumber()).getBalance();
        assertEquals(1000.0, bakiye, 0.001);
    }

    @Test
    void deposit_negatifMiktar_reddedilmeli() {
        // EP-03 | R-2.2: Negatif tutar yatırma reddedilmeli, bakiye değişmemeli (G-4)
        Account hesap = accountService.createAccount("Mehmet Demir", "STANDARD", 1000.0);
        assertThrows(Exception.class,
                () -> accountService.deposit(hesap.getAccountNumber(), -100.0));
        double bakiye = accountService.getAccount(hesap.getAccountNumber()).getBalance();
        assertEquals(1000.0, bakiye, 0.001);
    }

    @Test
    void deposit_dondurulmusHesap_reddedilmeli() {
        // EP-04 | R-2.3: FROZEN hesaba para yatırma reddedilmeli, bakiye değişmemeli (G-4)
        Account hesap = accountService.createAccount("Zeynep Ak", "STANDARD", 1000.0);
        accountService.freezeAccount(hesap.getAccountNumber());
        assertThrows(Exception.class,
                () -> accountService.deposit(hesap.getAccountNumber(), 100.0));
        double bakiye = accountService.getAccount(hesap.getAccountNumber()).getBalance();
        assertEquals(1000.0, bakiye, 0.001);
    }

    @Test
    void deposit_kapaliHesap_reddedilmeli() {
        // EP-05 | R-2.3: CLOSED hesaba para yatırma reddedilmeli, bakiye değişmemeli (G-4)
        Account hesap = accountService.createAccount("Can Yurt", "STANDARD", 0.0);
        accountService.closeAccount(hesap.getAccountNumber());
        assertThrows(Exception.class,
                () -> accountService.deposit(hesap.getAccountNumber(), 100.0));
        double bakiye = accountService.getAccount(hesap.getAccountNumber()).getBalance();
        assertEquals(0.0, bakiye, 0.001);
    }

    // ===================== BVA TESTLERİ — Sınır Değer Analizi =====================
    @Tag("hata")
    @Test
    void deposit_sifirTL_sinirDegeri() {
        // BVA-01 | R-2.2: Alt sınır. 0 TL (sınırın kendisi, geçersiz) reddedilmeli. Rapor: H-01
        Account hesap = accountService.createAccount("Elif Su", "STANDARD", 1000.0);
        assertThrows(Exception.class,
                () -> accountService.deposit(hesap.getAccountNumber(), 0.0));
    }

    @Test
    void deposit_birKurus_minimumGecerli() {
        // BVA-02 | R-2.2, G-1: Alt sınırın hemen üstü. 0,01 TL (en küçük geçerli tutar) kabul edilmeli
        Account hesap = accountService.createAccount("Ahmet Ok", "STANDARD", 1000.0);
        accountService.deposit(hesap.getAccountNumber(), 0.01);
        double bakiye = accountService.getAccount(hesap.getAccountNumber()).getBalance();
        assertEquals(1000.01, bakiye, 0.001);
    }

    @Test
    void deposit_standartMaksimum_10000TL() {
        // BVA-03 | R-2.4, §3: Üst sınır. STANDARD hesaba tam 10.000 TL yatırılabilmeli (limit dahil)
        Account hesap = accountService.createAccount("Seda Gül", "STANDARD", 0.0);
        accountService.deposit(hesap.getAccountNumber(), 10000.0);
        double bakiye = accountService.getAccount(hesap.getAccountNumber()).getBalance();
        assertEquals(10000.0, bakiye, 0.001);
    }

    @Test
    void deposit_standartMaksimumuAsan_10001TL() {
        // BVA-04 | R-2.4, §3: Üst sınırın hemen üstü. 10.000,01 TL reddedilmeli, bakiye değişmemeli
        Account hesap = accountService.createAccount("Burak Taş", "STANDARD", 1000.0);
        assertThrows(Exception.class,
                () -> accountService.deposit(hesap.getAccountNumber(), 10000.01));
        double bakiye = accountService.getAccount(hesap.getAccountNumber()).getBalance();
        assertEquals(1000.0, bakiye, 0.001);
    }

    @Tag("hata")
    @Test
    void withdraw_tamBakiye_cekilebilmeli() {
        // BVA-05 | R-3.4: Bakiyenin tamamı çekilebilmeli, bakiye 0 olmalı. Rapor: H-02
        Account hesap = accountService.createAccount("Deniz Er", "STANDARD", 1000.0);
        accountService.withdraw(hesap.getAccountNumber(), 1000.0);
        double bakiye = accountService.getAccount(hesap.getAccountNumber()).getBalance();
        assertEquals(0.0, bakiye, 0.001);
    }

    @Test
    void withdraw_bakiyedenFazla_reddedilmeli() {
        // BVA-06 | R-3.4: Bakiyeden 1 kuruş fazla çekim reddedilmeli, bakiye değişmemeli
        Account hesap = accountService.createAccount("Ece Nur", "STANDARD", 1000.0);
        assertThrows(Exception.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 1000.01));
        double bakiye = accountService.getAccount(hesap.getAccountNumber()).getBalance();
        assertEquals(1000.0, bakiye, 0.001);
    }

    // ===================== DURUM GEÇİŞ TESTLERİ =====================

    @Test
    void hesap_aktiftenDonduruldu() {
        // TODO
    }

    @Test
    void hesap_donduruldutanAktife() {
        // TODO
    }

    @Test
    void hesap_aktiftenKapali() {
        // TODO
    }

    @Test
    void hesap_kapaliHesapYenidenAcilamaz() {
        // TODO
    }

    @Test
    void hesap_dondurulmusHesapKapatma_bakiyeSifirsa() {
        // TODO
    }

    // ===================== KARAR TABLOSU — Transfer kuralları =====================

    @Test
    void transfer_ikisiDeAktif_basarili() {
        // TODO
    }

    @Test
    void transfer_kaynakDondurulmus_reddedilmeli() {
        // TODO
    }

    @Test
    void transfer_hedefDondurulmus_reddedilmeli() {
        // TODO
    }

    @Test
    void transfer_ayniHesap_reddedilmeli() {
        // TODO
    }
}
