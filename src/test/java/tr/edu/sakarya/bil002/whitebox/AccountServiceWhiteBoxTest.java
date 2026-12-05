package tr.edu.sakarya.bil002.whitebox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import tr.edu.sakarya.bil002.exception.LimitExceededException;
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.repository.TransactionRepository;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Beyaz kutu testleri: kaynak kodu inceleyerek dal kapsama (branch coverage) hedefleyin.
 * Her if-else dalı için en az bir test olmalı. Kapsama raporu: mvn test → target/site/jacoco/index.html
 *
 * Kara kutu testleri (blackbox/) service paketinde dal kapsamını %89'a (48 daldan 43) çıkarmıştı.
 * Bu sınıf, JaCoCo raporunda kapsanmamış görünen 5 dalı ve yalnızca kod/veri kontrolüyle test
 * edilebilen zamana bağlı kuralı (G-6) hedefler. Her testin yorumunda hedeflediği metot ve dal yazılıdır.
 */
@ExtendWith(SpringExtension.class)
@SpringBootTest
class AccountServiceWhiteBoxTest {

    @Autowired
    private AccountService accountService;

    @Autowired
    private TransactionRepository transactionRepository;

    // ===================== calculateInterest — oran seçimi (PREMIUM ? 5 : 3) =====================

    @Test
    void calculateInterest_standartHesap_dogruFaiz() {
        // WB-01 | calculateInterest: "PREMIUM.equals(tür) ? 5 : 3" ifadesinin YANLIŞ dalı (STANDARD -> %3).
        // Faizi tam TL çıkan bir bakiye seçildi: 12.000 x 0,03 / 12 = 30,00 -> 12.030,00
        Account hesap = accountService.createAccount("Beyaz Faiz Bir", "STANDARD", 12000.0);
        accountService.calculateInterest(hesap.getAccountNumber());
        assertEquals(12030.0, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }

    @Test
    void calculateInterest_premiumHesap_dogruFaiz() {
        // WB-02 | calculateInterest: aynı ifadenin DOĞRU dalı (PREMIUM -> %5).
        // 2.400 x 0,05 / 12 = 10,00 -> 2.410,00
        Account hesap = accountService.createAccount("Beyaz Faiz Iki", "PREMIUM", 2400.0);
        accountService.calculateInterest(hesap.getAccountNumber());
        assertEquals(2410.0, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }

    @Tag("hata")
    @Test
    void calculateInterest_kusuratliBakiye_kurusDikkateAlinmali() {
        // WB-03 | R-8.3. Rapor: H-09
        // Kod incelemesi: faiz "getBalance().longValue() * oran / 100 / 12" ile hesaplanıyor.
        // longValue() bakiyenin kuruşunu atıyor, ardından tam sayı bölmesi yapılıyor.
        // Bu test bakiyenin kuruş kısmının hesaba katılıp katılmadığını hedefler:
        // 1.000,99 x 0,03 / 12 = 2,5024.. -> 2,50 -> beklenen 1.003,49 (kod: 1.000 x 3 / 100 / 12 = 2 -> 1.002,99)
        Account hesap = accountService.createAccount("Beyaz Faiz Uc", "STANDARD", 1000.99);
        accountService.calculateInterest(hesap.getAccountNumber());
        assertEquals(1003.49, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }

    // ===================== checkDailyWithdrawalLimit — tür ve limit dalları =====================

    @Test
    void withdraw_gunlukLimitKontrol_standart() {
        // WB-04 | checkDailyWithdrawalLimit: PREMIUM kontrolünün YANLIŞ dalı -> "else if (total > 5000)".
        // Önce 4.000 çekim: else-if YANLIŞ dalı (limit altında, kabul).
        // Sonra 1.000,01 çekim: toplam 5.000,01 -> else-if DOĞRU dalı (LimitExceededException).
        Account hesap = accountService.createAccount("Beyaz Limit Bir", "STANDARD", 20000.0);
        accountService.withdraw(hesap.getAccountNumber(), 4000.0);
        assertThrows(LimitExceededException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 1000.01));
        assertEquals(16000.0, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }

    @Test
    void withdraw_gunlukLimitKontrol_premium() {
        // WB-05 | checkDailyWithdrawalLimit: PREMIUM kontrolünün DOĞRU dalı -> iç "if (total >= 20000)".
        // Önce 10.000 çekim: iç if'in YANLIŞ dalı (limit altında, kabul) — kara kutuda kapsanmamış dal.
        // Sonra 10.000,01 çekim: toplam 20.000,01 -> iç if'in DOĞRU dalı (LimitExceededException).
        Account hesap = accountService.createAccount("Beyaz Limit Iki", "PREMIUM", 30000.0);
        accountService.withdraw(hesap.getAccountNumber(), 10000.0);
        assertThrows(LimitExceededException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 10000.01));
        assertEquals(20000.0, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }

    // ===================== Tutar doğrulama — kapsanmamış "amount == null" ve transfer dalları ===========

    @Test
    void deposit_nullTutar_reddedilmeli() {
        // WB-06 | deposit: "if (amount == null || amount < 0)" — "amount == null" DOĞRU dalı.
        Account hesap = accountService.createAccount("Beyaz Null Bir", "STANDARD", 1000.0);
        assertThrows(IllegalArgumentException.class,
                () -> accountService.deposit(hesap.getAccountNumber(), null));
        assertEquals(1000.0, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }

    @Test
    void withdraw_nullTutar_reddedilmeli() {
        // WB-07 | withdraw: "if (amount == null || amount <= 0)" — "amount == null" DOĞRU dalı.
        Account hesap = accountService.createAccount("Beyaz Null Iki", "STANDARD", 1000.0);
        assertThrows(IllegalArgumentException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), null));
        assertEquals(1000.0, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }

    @Test
    void transfer_nullTutar_reddedilmeli() {
        // WB-08 | transfer: "if (amount == null || amount <= 0)" — "amount == null" DOĞRU dalı.
        Account kaynak = accountService.createAccount("Beyaz Transfer Bir", "STANDARD", 1000.0);
        Account hedef = accountService.createAccount("Beyaz Transfer Bir H", "STANDARD", 500.0);
        assertThrows(IllegalArgumentException.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), null));
        assertEquals(1000.0, accountService.getAccount(kaynak.getAccountNumber()).getBalance(), 0.001);
        assertEquals(500.0, accountService.getAccount(hedef.getAccountNumber()).getBalance(), 0.001);
    }

    @Test
    void transfer_sifirTutar_reddedilmeli() {
        // WB-09 | transfer: "amount <= 0" DOĞRU dalı (sınır değeri 0). R-4.1 — kara kutuda gözden kaçmıştı.
        Account kaynak = accountService.createAccount("Beyaz Transfer Iki", "STANDARD", 1000.0);
        Account hedef = accountService.createAccount("Beyaz Transfer Iki H", "STANDARD", 500.0);
        assertThrows(IllegalArgumentException.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 0.0));
        assertEquals(1000.0, accountService.getAccount(kaynak.getAccountNumber()).getBalance(), 0.001);
        assertEquals(500.0, accountService.getAccount(hedef.getAccountNumber()).getBalance(), 0.001);
    }

    @Test
    void transfer_negatifTutar_reddedilmeli() {
        // WB-10 | transfer: "amount <= 0" DOĞRU dalı (negatif tutar). R-4.1
        Account kaynak = accountService.createAccount("Beyaz Transfer Uc", "STANDARD", 1000.0);
        Account hedef = accountService.createAccount("Beyaz Transfer Uc H", "STANDARD", 500.0);
        assertThrows(IllegalArgumentException.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), -100.0));
        assertEquals(1000.0, accountService.getAccount(kaynak.getAccountNumber()).getBalance(), 0.001);
        assertEquals(500.0, accountService.getAccount(hedef.getAccountNumber()).getBalance(), 0.001);
    }

    // ===================== G-6 — zamana bağlı kural (veriyi kontrol ederek) =====================

    @Test
    void gunlukLimit_bugunkuCekimler_sayilmali() {
        // WB-11 | §3, TransactionService.getDailyWithdrawalTotal: BUGÜN yapılmış başarılı çekim limite sayılır.
        // Bugün tarihli 5.000 TL WITHDRAWAL/SUCCESS kaydı doğrudan veritabanına eklenir;
        // aynı gün 100 TL daha çekim (toplam 5.100) reddedilmeli.
        Account hesap = accountService.createAccount("Beyaz Gun Bir", "STANDARD", 20000.0);
        cekimKaydiEkle(hesap.getAccountNumber(), 5000.0, LocalDateTime.now());
        assertThrows(LimitExceededException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 100.0));
    }

    @Tag("hata")
    @Test
    void gunlukLimit_dunkuCekimler_sayilmamali() {
        // WB-12 | G-6, §3 ("Önceki günlerin çekimleri ... limite dahil edilmez. Her gün limit sıfırlanır."). Rapor: H-12
        // Testte bir gün beklenemeyeceği için başlangıç verisi kontrol edilir: DÜN tarihli 5.000 TL
        // WITHDRAWAL/SUCCESS kaydı doğrudan veritabanına eklenir. Bugünkü çekim toplamı 0 olduğundan
        // 100 TL çekim kabul edilmeli.
        // Kod incelemesi: getDailyWithdrawalTotal tarih filtresi uygulamadan hesabın TÜM başarılı çekimlerini topluyor.
        Account hesap = accountService.createAccount("Beyaz Gun Iki", "STANDARD", 20000.0);
        cekimKaydiEkle(hesap.getAccountNumber(), 5000.0, LocalDateTime.now().minusDays(1));
        accountService.withdraw(hesap.getAccountNumber(), 100.0);
        assertEquals(19900.0, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }

    /** Belirtilen zaman damgasıyla başarılı bir çekim (WITHDRAWAL/SUCCESS) kaydını doğrudan veritabanına ekler. */
    private void cekimKaydiEkle(String hesapNo, double tutar, LocalDateTime zaman) {
        Transaction kayit = new Transaction(hesapNo, TransactionType.WITHDRAWAL, tutar, null,
                "Test verisi", TransactionStatus.SUCCESS);
        kayit.setTimestamp(zaman);
        transactionRepository.save(kayit);
    }
}
