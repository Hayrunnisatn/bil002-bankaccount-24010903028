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
        // TODO
    }

    @Test
    void deposit_kapaliHesap_reddedilmeli() {
        // TODO
    }

    // ===================== BVA TESTLERİ — Sınır Değer Analizi =====================

    @Test
    void deposit_sifirTL_sinirDegeri() {
        // TODO
    }

    @Test
    void deposit_birKurus_minimumGecerli() {
        // TODO
    }

    @Test
    void deposit_standartMaksimum_10000TL() {
        // TODO
    }

    @Test
    void deposit_standartMaksimumuAsan_10001TL() {
        // TODO
    }

    @Test
    void withdraw_tamBakiye_cekilebilmeli() {
        // TODO
    }

    @Test
    void withdraw_bakiyedenFazla_reddedilmeli() {
        // TODO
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
