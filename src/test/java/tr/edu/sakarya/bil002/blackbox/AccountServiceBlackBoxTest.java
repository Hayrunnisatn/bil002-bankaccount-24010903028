package tr.edu.sakarya.bil002.blackbox;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import tr.edu.sakarya.bil002.service.AccountService;
import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.AccountStatus;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

    // ===================== DURUM GEÇİŞ TESTLERİ (Gereksinimler §4.2) =====================

    @Test
    void hesap_aktiftenDonduruldu() {
        // ST-01 | R-5.1, R-5.2: ACTIVE + freeze -> FROZEN, bakiye değişmez
        Account hesap = accountService.createAccount("Durum Bir", "STANDARD", 500.0);
        accountService.freezeAccount(hesap.getAccountNumber());
        Account guncel = accountService.getAccount(hesap.getAccountNumber());
        assertEquals(AccountStatus.FROZEN, guncel.getStatus());
        assertEquals(500.0, guncel.getBalance(), 0.001);
    }

    @Test
    void hesap_aktifHesapCozme_reddedilmeli() {
        // ST-02 | R-6.1: ACTIVE + unfreeze -> reddedilir, ACTIVE kalır
        Account hesap = accountService.createAccount("Durum Iki", "STANDARD", 500.0);
        assertThrows(Exception.class, () -> accountService.unfreezeAccount(hesap.getAccountNumber()));
        assertEquals(AccountStatus.ACTIVE, accountService.getAccount(hesap.getAccountNumber()).getStatus());
    }

    @Test
    void hesap_aktiftenKapali() {
        // ST-03 | R-7.1, R-7.3: ACTIVE + close (bakiye = 0) -> CLOSED
        Account hesap = accountService.createAccount("Durum Uc", "STANDARD", 0.0);
        accountService.closeAccount(hesap.getAccountNumber());
        assertEquals(AccountStatus.CLOSED, accountService.getAccount(hesap.getAccountNumber()).getStatus());
    }

    @Tag("hata")
    @Test
    void hesap_aktifBakiyeliKapatma_reddedilmeli() {
        // ST-04 | R-7.2: ACTIVE + close (bakiye != 0) -> reddedilir, ACTIVE kalır, bakiye değişmez. Rapor: H-03
        Account hesap = accountService.createAccount("Durum Dort", "STANDARD", 500.0);
        assertThrows(Exception.class, () -> accountService.closeAccount(hesap.getAccountNumber()));
        Account guncel = accountService.getAccount(hesap.getAccountNumber());
        assertEquals(AccountStatus.ACTIVE, guncel.getStatus());
        assertEquals(500.0, guncel.getBalance(), 0.001);
    }

    @Tag("hata")
    @Test
    void hesap_dondurulmusTekrarDondurma_reddedilmeli() {
        // ST-05 | R-5.1: FROZEN + freeze -> reddedilir (zaten dondurulmuş), FROZEN kalır. Rapor: H-04
        Account hesap = accountService.createAccount("Durum Bes", "STANDARD", 500.0);
        accountService.freezeAccount(hesap.getAccountNumber());
        assertThrows(Exception.class, () -> accountService.freezeAccount(hesap.getAccountNumber()));
        assertEquals(AccountStatus.FROZEN, accountService.getAccount(hesap.getAccountNumber()).getStatus());
    }

    @Test
    void hesap_donduruldutanAktife() {
        // ST-06 | R-6.1, R-6.2: FROZEN + unfreeze -> ACTIVE, bakiye değişmez
        Account hesap = accountService.createAccount("Durum Alti", "STANDARD", 500.0);
        accountService.freezeAccount(hesap.getAccountNumber());
        accountService.unfreezeAccount(hesap.getAccountNumber());
        Account guncel = accountService.getAccount(hesap.getAccountNumber());
        assertEquals(AccountStatus.ACTIVE, guncel.getStatus());
        assertEquals(500.0, guncel.getBalance(), 0.001);
    }

    @Test
    void hesap_dondurulmusHesapKapatma_bakiyeSifirsa() {
        // ST-07 | R-7.1, R-7.3: FROZEN + close (bakiye = 0) -> CLOSED
        Account hesap = accountService.createAccount("Durum Yedi", "STANDARD", 0.0);
        accountService.freezeAccount(hesap.getAccountNumber());
        accountService.closeAccount(hesap.getAccountNumber());
        assertEquals(AccountStatus.CLOSED, accountService.getAccount(hesap.getAccountNumber()).getStatus());
    }

    @Tag("hata")
    @Test
    void hesap_dondurulmusBakiyeliKapatma_reddedilmeli() {
        // ST-08 | R-7.2: FROZEN + close (bakiye != 0) -> reddedilir, FROZEN kalır, bakiye değişmez. Rapor: H-03
        Account hesap = accountService.createAccount("Durum Sekiz", "STANDARD", 500.0);
        accountService.freezeAccount(hesap.getAccountNumber());
        assertThrows(Exception.class, () -> accountService.closeAccount(hesap.getAccountNumber()));
        Account guncel = accountService.getAccount(hesap.getAccountNumber());
        assertEquals(AccountStatus.FROZEN, guncel.getStatus());
        assertEquals(500.0, guncel.getBalance(), 0.001);
    }

    @Test
    void hesap_kapaliHesapDondurma_reddedilmeli() {
        // ST-09 | R-5.1: CLOSED + freeze -> reddedilir, CLOSED kalır
        Account hesap = accountService.createAccount("Durum Dokuz", "STANDARD", 0.0);
        accountService.closeAccount(hesap.getAccountNumber());
        assertThrows(Exception.class, () -> accountService.freezeAccount(hesap.getAccountNumber()));
        assertEquals(AccountStatus.CLOSED, accountService.getAccount(hesap.getAccountNumber()).getStatus());
    }

    @Test
    void hesap_kapaliHesapYenidenAcilamaz() {
        // ST-10 | R-6.1, R-7.4: CLOSED + unfreeze -> reddedilir (kapalı hesap tekrar açılamaz), CLOSED kalır
        Account hesap = accountService.createAccount("Durum On", "STANDARD", 0.0);
        accountService.closeAccount(hesap.getAccountNumber());
        assertThrows(Exception.class, () -> accountService.unfreezeAccount(hesap.getAccountNumber()));
        assertEquals(AccountStatus.CLOSED, accountService.getAccount(hesap.getAccountNumber()).getStatus());
    }

    @Test
    void hesap_kapaliHesapTekrarKapatma_reddedilmeli() {
        // ST-11 | R-7.1: CLOSED + close -> reddedilir (zaten kapalı), CLOSED kalır
        Account hesap = accountService.createAccount("Durum Onbir", "STANDARD", 0.0);
        accountService.closeAccount(hesap.getAccountNumber());
        assertThrows(Exception.class, () -> accountService.closeAccount(hesap.getAccountNumber()));
        assertEquals(AccountStatus.CLOSED, accountService.getAccount(hesap.getAccountNumber()).getStatus());
    }

    // ===================== KARAR TABLOSU — Transfer kuralları (R-4.x) =====================

    @Test
    void transfer_ikisiDeAktif_basarili() {
        // DT-K1 | R-4.6: ikisi ACTIVE, farklı hesap, bakiye yeterli -> başarılı
        Account kaynak = accountService.createAccount("Kaynak Bir", "STANDARD", 1000.0);
        Account hedef = accountService.createAccount("Hedef Bir", "STANDARD", 500.0);
        accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 300.0);
        assertEquals(700.0, accountService.getAccount(kaynak.getAccountNumber()).getBalance(), 0.001);
        assertEquals(800.0, accountService.getAccount(hedef.getAccountNumber()).getBalance(), 0.001);
    }

    @Test
    void transfer_kaynakDondurulmus_reddedilmeli() {
        // DT-K2 | R-4.3, G-4, G-5: kaynak FROZEN -> reddedilir, iki bakiye de değişmez
        Account kaynak = accountService.createAccount("Kaynak Iki", "STANDARD", 1000.0);
        Account hedef = accountService.createAccount("Hedef Iki", "STANDARD", 500.0);
        accountService.freezeAccount(kaynak.getAccountNumber());
        assertThrows(Exception.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 300.0));
        assertEquals(1000.0, accountService.getAccount(kaynak.getAccountNumber()).getBalance(), 0.001);
        assertEquals(500.0, accountService.getAccount(hedef.getAccountNumber()).getBalance(), 0.001);
    }

    @Tag("hata")
    @Test
    void transfer_hedefDondurulmus_reddedilmeli() {
        // DT-K3 | R-4.3, G-4, G-5: hedef FROZEN -> reddedilir, iki bakiye de değişmez. Rapor: H-05
        Account kaynak = accountService.createAccount("Kaynak Uc", "STANDARD", 1000.0);
        Account hedef = accountService.createAccount("Hedef Uc", "STANDARD", 500.0);
        accountService.freezeAccount(hedef.getAccountNumber());
        assertThrows(Exception.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 300.0));
        assertEquals(1000.0, accountService.getAccount(kaynak.getAccountNumber()).getBalance(), 0.001);
        assertEquals(500.0, accountService.getAccount(hedef.getAccountNumber()).getBalance(), 0.001);
    }

    @Tag("hata")
    @Test
    void transfer_hedefKapali_reddedilmeli() {
        // DT-K4 | R-4.3, G-4: hedef CLOSED -> reddedilir, kaynak bakiyesi değişmez. Rapor: H-05
        Account kaynak = accountService.createAccount("Kaynak Dort", "STANDARD", 1000.0);
        Account hedef = accountService.createAccount("Hedef Dort", "STANDARD", 0.0);
        accountService.closeAccount(hedef.getAccountNumber());
        assertThrows(Exception.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 300.0));
        assertEquals(1000.0, accountService.getAccount(kaynak.getAccountNumber()).getBalance(), 0.001);
    }

    @Tag("hata")
    @Test
    void transfer_ayniHesap_reddedilmeli() {
        // DT-K5 | R-4.4, G-4: aynı hesaba transfer -> reddedilir, bakiye değişmez. Rapor: H-06
        Account hesap = accountService.createAccount("Ayni Hesap", "STANDARD", 1000.0);
        assertThrows(Exception.class,
                () -> accountService.transfer(hesap.getAccountNumber(), hesap.getAccountNumber(), 300.0));
        assertEquals(1000.0, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }

    @Test
    void transfer_yetersizBakiye_reddedilmeli() {
        // DT-K6 | R-4.5, G-5: bakiye yetersiz (bakiye + 0,01) -> reddedilir, iki bakiye de değişmez
        Account kaynak = accountService.createAccount("Kaynak Alti", "STANDARD", 1000.0);
        Account hedef = accountService.createAccount("Hedef Alti", "STANDARD", 500.0);
        assertThrows(Exception.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 1000.01));
        assertEquals(1000.0, accountService.getAccount(kaynak.getAccountNumber()).getBalance(), 0.001);
        assertEquals(500.0, accountService.getAccount(hedef.getAccountNumber()).getBalance(), 0.001);
    }

    @Test
    void transfer_tamBakiye_basarili() {
        // DT-K7 | R-4.5: bakiyenin tamamı transfer edilebilir -> kaynak 0, hedef +1000
        Account kaynak = accountService.createAccount("Kaynak Yedi", "STANDARD", 1000.0);
        Account hedef = accountService.createAccount("Hedef Yedi", "STANDARD", 500.0);
        accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 1000.0);
        assertEquals(0.0, accountService.getAccount(kaynak.getAccountNumber()).getBalance(), 0.001);
        assertEquals(1500.0, accountService.getAccount(hedef.getAccountNumber()).getBalance(), 0.001);
    }

    // ===================== EK EP TESTLERİ — Para çekme (R-3.x) =====================

    @Test
    void withdraw_sifirMiktar_reddedilmeli() {
        // EP-06 | R-3.2, G-4: 0 TL çekim reddedilmeli, bakiye değişmemeli
        Account hesap = accountService.createAccount("Cekim Bir", "STANDARD", 1000.0);
        assertThrows(Exception.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 0.0));
        assertEquals(1000.0, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }

    @Test
    void withdraw_negatifMiktar_reddedilmeli() {
        // EP-07 | R-3.2, G-4: negatif tutar çekim reddedilmeli, bakiye değişmemeli
        Account hesap = accountService.createAccount("Cekim Iki", "STANDARD", 1000.0);
        assertThrows(Exception.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), -100.0));
        assertEquals(1000.0, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }

    @Tag("hata")
    @Test
    void withdraw_dondurulmusHesap_reddedilmeli() {
        // EP-08 | R-3.3, G-4: FROZEN hesaptan çekim reddedilmeli, bakiye değişmemeli. Rapor: H-07
        Account hesap = accountService.createAccount("Cekim Uc", "STANDARD", 1000.0);
        accountService.freezeAccount(hesap.getAccountNumber());
        assertThrows(Exception.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 100.0));
        assertEquals(1000.0, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }

    // ===================== KARAR TABLOSU + BVA — Günlük çekim limiti (R-3.5, §3) =====================

    @Test
    void limit_standart_tamGunlukLimit_kabul() {
        // DT-L1 | R-3.5, §3: STANDARD, gün içi toplam tam 5.000 TL (3.000 + 2.000) kabul edilmeli (limit dahil)
        Account hesap = accountService.createAccount("Limit Bir", "STANDARD", 20000.0);
        accountService.withdraw(hesap.getAccountNumber(), 3000.0);
        accountService.withdraw(hesap.getAccountNumber(), 2000.0);
        assertEquals(15000.0, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }

    @Test
    void limit_standart_toplamLimitiAsan_reddedilmeli() {
        // DT-L2 / BVA-07 | R-3.5: STANDARD, bugün 5.000 çekildikten sonra 0,01 TL daha reddedilmeli
        Account hesap = accountService.createAccount("Limit Iki", "STANDARD", 20000.0);
        accountService.withdraw(hesap.getAccountNumber(), 5000.0);
        assertThrows(Exception.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 0.01));
        assertEquals(15000.0, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }

    @Test
    void limit_standart_tekSeferdeLimitiAsan_reddedilmeli() {
        // DT-L3 / BVA-08 | R-3.5: STANDARD, tek seferde 5.000,01 TL çekim reddedilmeli
        Account hesap = accountService.createAccount("Limit Uc", "STANDARD", 20000.0);
        assertThrows(Exception.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 5000.01));
        assertEquals(20000.0, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }

    @Tag("hata")
    @Test
    void limit_premium_tamGunlukLimit_kabul() {
        // DT-L4 / BVA-09 | R-3.5, §3: PREMIUM, tek seferde tam 20.000 TL çekim kabul edilmeli. Rapor: H-08
        Account hesap = accountService.createAccount("Limit Dort", "PREMIUM", 30000.0);
        accountService.withdraw(hesap.getAccountNumber(), 20000.0);
        assertEquals(10000.0, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }

    @Test
    void limit_premium_limitiAsan_reddedilmeli() {
        // DT-L5 / BVA-10 | R-3.5, §3: PREMIUM, tek seferde 20.000,01 TL çekim reddedilmeli
        Account hesap = accountService.createAccount("Limit Bes", "PREMIUM", 30000.0);
        assertThrows(Exception.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 20000.01));
        assertEquals(30000.0, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }

    @Test
    void limit_basarisizDeneme_limiteSayilmamali() {
        // DT-L6 | §3, §6: reddedilen (FAILED) çekim günlük limite sayılmaz.
        // 6.000 denemesi reddedilir; ardından 5.000 çekim kabul edilmeli.
        Account hesap = accountService.createAccount("Limit Alti", "STANDARD", 20000.0);
        assertThrows(Exception.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 6000.0));
        accountService.withdraw(hesap.getAccountNumber(), 5000.0);
        assertEquals(15000.0, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }

    @Test
    void limit_transfer_limiteSayilmamali() {
        // DT-L7 | R-4.8, §3: transfer günlük çekim limitine sayılmaz.
        // 5.000 transferden sonra aynı gün 5.000 çekim kabul edilmeli.
        Account kaynak = accountService.createAccount("Limit Yedi", "STANDARD", 20000.0);
        Account hedef = accountService.createAccount("Limit Yedi Hedef", "STANDARD", 0.0);
        accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 5000.0);
        accountService.withdraw(kaynak.getAccountNumber(), 5000.0);
        assertEquals(10000.0, accountService.getAccount(kaynak.getAccountNumber()).getBalance(), 0.001);
    }

    @Test
    void transfer_gunlukLimittenBuyukTutar_kabul() {
        // DT-L8 | R-4.8: transferin ayrı limiti yoktur; STANDARD hesaptan 6.000 TL transfer kabul edilmeli
        Account kaynak = accountService.createAccount("Limit Sekiz", "STANDARD", 20000.0);
        Account hedef = accountService.createAccount("Limit Sekiz Hedef", "STANDARD", 0.0);
        accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 6000.0);
        assertEquals(14000.0, accountService.getAccount(kaynak.getAccountNumber()).getBalance(), 0.001);
        assertEquals(6000.0, accountService.getAccount(hedef.getAccountNumber()).getBalance(), 0.001);
    }

    // ===================== EK EP/BVA — Hesap açma (R-1.x) =====================

    @Test
    void create_bosIsim_reddedilmeli() {
        // EP-09 | R-1.1: boş ad ("") reddedilmeli
        assertThrows(Exception.class, () -> accountService.createAccount("", "STANDARD", 100.0));
    }

    @Test
    void create_sadeceBoslukIsim_reddedilmeli() {
        // EP-10 | R-1.1: yalnızca boşluklardan oluşan ad reddedilmeli
        assertThrows(Exception.class, () -> accountService.createAccount("   ", "STANDARD", 100.0));
    }

    @Test
    void create_nullIsim_reddedilmeli() {
        // EP-11 | R-1.1: null ad reddedilmeli
        assertThrows(Exception.class, () -> accountService.createAccount(null, "STANDARD", 100.0));
    }

    @Test
    void create_kucukHarfTur_reddedilmeli() {
        // EP-12 | R-1.2: "standard" (küçük harf) birebir eşleşmediği için reddedilmeli
        assertThrows(Exception.class, () -> accountService.createAccount("Tur Bir", "standard", 100.0));
    }

    @Test
    void create_gecersizTur_reddedilmeli() {
        // EP-13 | R-1.2: tanımsız hesap türü ("GOLD") reddedilmeli
        assertThrows(Exception.class, () -> accountService.createAccount("Tur Iki", "GOLD", 100.0));
    }

    @Test
    void create_nullTur_reddedilmeli() {
        // EP-14 | R-1.2: null hesap türü reddedilmeli
        assertThrows(Exception.class, () -> accountService.createAccount("Tur Uc", null, 100.0));
    }

    @Tag("hata")
    @Test
    void create_negatifBaslangicBakiyesi_reddedilmeli() {
        // BVA-11 | R-1.4: başlangıç bakiyesi alt sınırının hemen altı (-0,01) reddedilmeli. Rapor: H-10
        assertThrows(Exception.class, () -> accountService.createAccount("Bakiye Bir", "STANDARD", -0.01));
    }

    @Test
    void create_sifirBaslangicBakiyesi_kabul() {
        // BVA-12 | R-1.4: başlangıç bakiyesi 0 (sınırın kendisi) kabul edilmeli
        Account hesap = accountService.createAccount("Bakiye Iki", "STANDARD", 0.0);
        assertEquals(0.0, hesap.getBalance(), 0.001);
    }

    @Test
    void create_nullBaslangicBakiyesi_sifirKabul() {
        // EP-15 | R-1.3: initialBalance null ise bakiye 0.0 kabul edilmeli
        Account hesap = accountService.createAccount("Bakiye Uc", "STANDARD", null);
        assertEquals(0.0, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }

    @Test
    void create_yeniHesap_aktifNumaraGecerliGecmisBos() {
        // EP-16 | R-1.5, R-1.6, R-1.7, §2.1: yeni hesap ACTIVE; numara 10 hane, yalnız rakam, ilk hane 0 değil;
        // hesap açılışı için işlem kaydı oluşmaz
        Account hesap = accountService.createAccount("Yeni Hesap", "PREMIUM", 250.0);
        assertEquals(AccountStatus.ACTIVE, hesap.getStatus());
        assertTrue(hesap.getAccountNumber().matches("[1-9][0-9]{9}"),
                "Geçersiz hesap numarası formatı: " + hesap.getAccountNumber());
        assertTrue(accountService.getTransactionHistory(hesap.getAccountNumber()).isEmpty(),
                "Hesap açılışı için işlem kaydı oluşmamalı");
    }

    @Test
    void create_cokSayidaHesap_numaralarBenzersizVeGecerli() {
        // EP-17 | R-1.5, §2.1: 200 hesabın numaraları benzersiz ve formatı geçerli olmalı
        Set<String> numaralar = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            String no = accountService.createAccount("Toplu " + i, "STANDARD", 0.0).getAccountNumber();
            assertTrue(no.matches("[1-9][0-9]{9}"), "Geçersiz hesap numarası formatı: " + no);
            assertTrue(numaralar.add(no), "Tekrarlanan hesap numarası: " + no);
        }
    }

    // ===================== EK BVA — PREMIUM yatırma limiti (R-2.4, §3) =====================

    @Test
    void deposit_premiumMaksimum_50000TL() {
        // BVA-13 | R-2.4, §3: PREMIUM hesaba tek seferde tam 50.000 TL yatırılabilmeli (limit dahil)
        Account hesap = accountService.createAccount("Premium Bir", "PREMIUM", 0.0);
        accountService.deposit(hesap.getAccountNumber(), 50000.0);
        assertEquals(50000.0, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }

    @Test
    void deposit_premiumMaksimumuAsan_reddedilmeli() {
        // BVA-14 | R-2.4, §3: PREMIUM hesaba 50.000,01 TL reddedilmeli, bakiye değişmemeli
        Account hesap = accountService.createAccount("Premium Iki", "PREMIUM", 1000.0);
        assertThrows(Exception.class,
                () -> accountService.deposit(hesap.getAccountNumber(), 50000.01));
        assertEquals(1000.0, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }

    // ===================== EK EP — Faiz (R-8.x, belgedeki örnek tablo) =====================

    @Tag("hata")
    @Test
    void faiz_standart1000_ornek1() {
        // EP-18 | R-8.2, R-8.3, R-8.4: STANDARD 1.000,00 -> faiz 2,50 -> 1.002,50. Rapor: H-09
        Account hesap = accountService.createAccount("Faiz Bir", "STANDARD", 1000.0);
        accountService.calculateInterest(hesap.getAccountNumber());
        assertEquals(1002.50, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }

    @Tag("hata")
    @Test
    void faiz_premium1000_ornek2_yuvarlama() {
        // EP-19 | R-8.2, R-8.3: PREMIUM 1.000,00 -> 4,1666.. yarım yukarı 4,17 -> 1.004,17. Rapor: H-09
        Account hesap = accountService.createAccount("Faiz Iki", "PREMIUM", 1000.0);
        accountService.calculateInterest(hesap.getAccountNumber());
        assertEquals(1004.17, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }

    @Test
    void faiz_standart12000_ornek3() {
        // EP-20 | R-8.2, R-8.3: STANDARD 12.000,00 -> faiz 30,00 -> 12.030,00
        Account hesap = accountService.createAccount("Faiz Uc", "STANDARD", 12000.0);
        accountService.calculateInterest(hesap.getAccountNumber());
        assertEquals(12030.00, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }

    @Tag("hata")
    @Test
    void faiz_premium2500_50_ornek4_yuvarlama() {
        // EP-21 | R-8.2, R-8.3: PREMIUM 2.500,50 -> 10,41875 yarım yukarı 10,42 -> 2.510,92. Rapor: H-09
        Account hesap = accountService.createAccount("Faiz Dort", "PREMIUM", 2500.50);
        accountService.calculateInterest(hesap.getAccountNumber());
        assertEquals(2510.92, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }

    @Test
    void faiz_sifirBakiye_ornek5() {
        // EP-22 | R-8.3: STANDARD 0,00 -> faiz 0,00 -> 0,00
        Account hesap = accountService.createAccount("Faiz Bes", "STANDARD", 0.0);
        accountService.calculateInterest(hesap.getAccountNumber());
        assertEquals(0.0, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }

    @Test
    void faiz_dondurulmusHesap_reddedilmeli() {
        // EP-23 | R-8.1, G-4: FROZEN hesaba faiz uygulanmamalı, bakiye değişmemeli
        Account hesap = accountService.createAccount("Faiz Alti", "STANDARD", 1000.0);
        accountService.freezeAccount(hesap.getAccountNumber());
        assertThrows(Exception.class, () -> accountService.calculateInterest(hesap.getAccountNumber()));
        assertEquals(1000.0, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }

    @Test
    void faiz_kapaliHesap_reddedilmeli() {
        // EP-24 | R-8.1: CLOSED hesaba faiz uygulanmamalı
        Account hesap = accountService.createAccount("Faiz Yedi", "STANDARD", 0.0);
        accountService.closeAccount(hesap.getAccountNumber());
        assertThrows(Exception.class, () -> accountService.calculateInterest(hesap.getAccountNumber()));
    }

    @Tag("hata")
    @Test
    void faiz_islemKaydi_interestSuccess() {
        // EP-25 | R-8.5, §6: faiz için INTEREST/SUCCESS kaydı oluşmalı, amount = faiz tutarı (4,17). Rapor: H-09
        Account hesap = accountService.createAccount("Faiz Sekiz", "PREMIUM", 1000.0);
        accountService.calculateInterest(hesap.getAccountNumber());
        List<Transaction> gecmis = accountService.getTransactionHistory(hesap.getAccountNumber());
        assertEquals(1, gecmis.size());
        assertEquals(TransactionType.INTEREST, gecmis.get(0).getType());
        assertEquals(TransactionStatus.SUCCESS, gecmis.get(0).getStatus());
        assertEquals(4.17, gecmis.get(0).getAmount(), 0.001);
        assertEquals(1004.17, gecmis.get(0).getBalanceAfter(), 0.001);
    }

    // ===================== EK EP — İşlem geçmişi ve kayıtlar (R-9.x, §6) =====================

    @Test
    void gecmis_basariliYatirma_successKaydi() {
        // EP-26 | R-2.6, §6: başarılı yatırmada DEPOSIT/SUCCESS kaydı, balanceAfter = yeni bakiye
        Account hesap = accountService.createAccount("Gecmis Bir", "STANDARD", 1000.0);
        accountService.deposit(hesap.getAccountNumber(), 500.0);
        List<Transaction> gecmis = accountService.getTransactionHistory(hesap.getAccountNumber());
        assertEquals(1, gecmis.size());
        assertEquals(TransactionType.DEPOSIT, gecmis.get(0).getType());
        assertEquals(TransactionStatus.SUCCESS, gecmis.get(0).getStatus());
        assertEquals(500.0, gecmis.get(0).getAmount(), 0.001);
        assertEquals(1500.0, gecmis.get(0).getBalanceAfter(), 0.001);
    }

    @Tag("hata")
    @Test
    void gecmis_reddedilenYatirma_failedKaydi() {
        // EP-27 | R-2.7, §6: reddedilen yatırmada DEPOSIT/FAILED kaydı, balanceAfter = değişmemiş bakiye. Rapor: H-11
        Account hesap = accountService.createAccount("Gecmis Iki", "STANDARD", 1000.0);
        assertThrows(Exception.class, () -> accountService.deposit(hesap.getAccountNumber(), -100.0));
        List<Transaction> gecmis = accountService.getTransactionHistory(hesap.getAccountNumber());
        assertEquals(1, gecmis.size());
        assertEquals(TransactionType.DEPOSIT, gecmis.get(0).getType());
        assertEquals(TransactionStatus.FAILED, gecmis.get(0).getStatus());
        assertEquals(1000.0, gecmis.get(0).getBalanceAfter(), 0.001);
    }

    @Tag("hata")
    @Test
    void gecmis_reddedilenCekim_failedKaydi() {
        // EP-28 | R-3.8, §6: reddedilen çekimde WITHDRAWAL/FAILED kaydı, balanceAfter = değişmemiş bakiye. Rapor: H-11
        Account hesap = accountService.createAccount("Gecmis Uc", "STANDARD", 1000.0);
        assertThrows(Exception.class, () -> accountService.withdraw(hesap.getAccountNumber(), 2000.0));
        List<Transaction> gecmis = accountService.getTransactionHistory(hesap.getAccountNumber());
        assertEquals(1, gecmis.size());
        assertEquals(TransactionType.WITHDRAWAL, gecmis.get(0).getType());
        assertEquals(TransactionStatus.FAILED, gecmis.get(0).getStatus());
        assertEquals(1000.0, gecmis.get(0).getBalanceAfter(), 0.001);
    }

    @Test
    void gecmis_transfer_ikiHesaptaKayit() {
        // EP-29 | R-4.7, §6: başarılı transferde her iki hesapta TRANSFER/SUCCESS kaydı, ilgili yeni bakiye
        Account kaynak = accountService.createAccount("Gecmis Dort", "STANDARD", 1000.0);
        Account hedef = accountService.createAccount("Gecmis Dort Hedef", "STANDARD", 500.0);
        accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 300.0);
        List<Transaction> kaynakGecmis = accountService.getTransactionHistory(kaynak.getAccountNumber());
        List<Transaction> hedefGecmis = accountService.getTransactionHistory(hedef.getAccountNumber());
        assertEquals(1, kaynakGecmis.size());
        assertEquals(1, hedefGecmis.size());
        assertEquals(TransactionType.TRANSFER, kaynakGecmis.get(0).getType());
        assertEquals(TransactionStatus.SUCCESS, kaynakGecmis.get(0).getStatus());
        assertEquals(700.0, kaynakGecmis.get(0).getBalanceAfter(), 0.001);
        assertEquals(TransactionType.TRANSFER, hedefGecmis.get(0).getType());
        assertEquals(TransactionStatus.SUCCESS, hedefGecmis.get(0).getStatus());
        assertEquals(800.0, hedefGecmis.get(0).getBalanceAfter(), 0.001);
    }

    @Test
    void gecmis_siralama_enYeniIlk() throws InterruptedException {
        // EP-30 | R-9.3: işlem geçmişi tarihe göre azalan sırada (en yeni ilk) olmalı
        Account hesap = accountService.createAccount("Gecmis Bes", "STANDARD", 1000.0);
        accountService.deposit(hesap.getAccountNumber(), 100.0);
        Thread.sleep(50); // iki işlemin zaman damgası ayrışsın diye
        accountService.withdraw(hesap.getAccountNumber(), 50.0);
        List<Transaction> gecmis = accountService.getTransactionHistory(hesap.getAccountNumber());
        assertEquals(2, gecmis.size());
        assertEquals(TransactionType.WITHDRAWAL, gecmis.get(0).getType());
        assertEquals(TransactionType.DEPOSIT, gecmis.get(1).getType());
    }

    @Test
    void gecmis_dondurmaCozme_kayitOlusturmaz() {
        // EP-31 | §6: dondurma / çözme işlemleri işlem kaydı oluşturmaz
        Account hesap = accountService.createAccount("Gecmis Alti", "STANDARD", 1000.0);
        accountService.freezeAccount(hesap.getAccountNumber());
        accountService.unfreezeAccount(hesap.getAccountNumber());
        assertTrue(accountService.getTransactionHistory(hesap.getAccountNumber()).isEmpty(),
                "Dondurma/çözme için işlem kaydı oluşmamalı");
    }

    @Test
    void gecmis_kapaliHesap_sorgulanabilir() {
        // EP-32 | R-9.4, §4.3: CLOSED hesabın işlem geçmişi sorgulanabilmeli (boş liste)
        Account hesap = accountService.createAccount("Gecmis Yedi", "STANDARD", 0.0);
        accountService.closeAccount(hesap.getAccountNumber());
        assertTrue(accountService.getTransactionHistory(hesap.getAccountNumber()).isEmpty());
    }

    @Test
    void gecmis_olmayanHesap_reddedilmeli() {
        // EP-33 | R-9.1: var olmayan hesabın geçmişi istenince "hesap bulunamadı" hatası
        // ("0000000000" geçerli formatta olmadığı için hiçbir hesaba ait olamaz)
        assertThrows(Exception.class, () -> accountService.getTransactionHistory("0000000000"));
    }

    @Test
    void sorgu_olmayanHesap_reddedilmeli() {
        // EP-34 | R-10.2, R-2.1: var olmayan hesap sorgulanınca / para yatırılınca "hesap bulunamadı"
        assertThrows(Exception.class, () -> accountService.getAccount("0000000000"));
        assertThrows(Exception.class, () -> accountService.deposit("0000000000", 100.0));
    }

    // ===================== EK TESTLER — İzlenebilirlik kontrolünde bulunan boşluklar =====================

    @Tag("hata")
    @Test
    void withdraw_kapaliHesap_durumHatasiVermeli() {
        // EP-35 | R-3.3, §4.3, §7: CLOSED hesaptan çekim "hesap durumu uygun değil" (409) ile reddedilmeli.
        // Kapatma için bakiye 0 olmalı (R-7.2); bu yüzden bakiye yetersizliği değil, durum hatası beklenir. Rapor: H-07
        Account hesap = accountService.createAccount("Kapali Cekim", "STANDARD", 0.0);
        accountService.closeAccount(hesap.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 50.0));
        assertEquals(AccountStatus.CLOSED, accountService.getAccount(hesap.getAccountNumber()).getStatus());
        assertEquals(0.0, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }

    @Test
    void withdraw_basarili_bakiyeVeKayit() {
        // EP-36 | R-3.6, R-3.7, §6: başarılı çekimde yeni bakiye = eski - amount; WITHDRAWAL/SUCCESS kaydı,
        // balanceAfter = yeni bakiye
        Account hesap = accountService.createAccount("Basarili Cekim", "STANDARD", 1000.0);
        Account guncel = accountService.withdraw(hesap.getAccountNumber(), 300.0);
        assertEquals(700.0, guncel.getBalance(), 0.001);
        List<Transaction> gecmis = accountService.getTransactionHistory(hesap.getAccountNumber());
        assertEquals(1, gecmis.size());
        assertEquals(TransactionType.WITHDRAWAL, gecmis.get(0).getType());
        assertEquals(TransactionStatus.SUCCESS, gecmis.get(0).getStatus());
        assertEquals(300.0, gecmis.get(0).getAmount(), 0.001);
        assertEquals(700.0, gecmis.get(0).getBalanceAfter(), 0.001);
    }

    @Test
    void transfer_kaynakKapali_reddedilmeli() {
        // EP-37 | R-4.3, §4.3, G-4: kaynak CLOSED -> durum hatasıyla reddedilir, hedef bakiyesi değişmez
        Account kaynak = accountService.createAccount("Kaynak Kapali", "STANDARD", 0.0);
        Account hedef = accountService.createAccount("Hedef Acik", "STANDARD", 500.0);
        accountService.closeAccount(kaynak.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 100.0));
        assertEquals(500.0, accountService.getAccount(hedef.getAccountNumber()).getBalance(), 0.001);
        assertEquals(AccountStatus.CLOSED, accountService.getAccount(kaynak.getAccountNumber()).getStatus());
    }
}
