package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import org.springframework.beans.factory.annotation.Autowired;

import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Birden fazla feature dosyasında kullanılan ortak adımlar (hesap hazırlama ve genel kontroller).
 * Bir adım cümlesi yalnızca bir sınıfta tanımlanır.
 */
public class OrtakAdimlar {

    @Autowired
    private SenaryoBaglami baglam;

    @Autowired
    private AccountService accountService;

    // ----------------------------- Given -----------------------------

    @Given("{word} bir hesap mevcut ve bakiyesi {double} TL")
    public void durumdaHesapMevcut(String durumAdi, double bakiye) {
        baglam.setHesapNo(baglam.hesapHazirla("STANDARD", durumAdi, bakiye));
    }

    @Given("dondurulmuş bir hesap mevcut")
    public void dondurulmusBirHesapMevcut() {
        baglam.setHesapNo(baglam.hesapHazirla("STANDARD", "dondurulmuş", 250.0));
    }

    @Given("{word} türünde aktif bir hesap mevcut ve bakiyesi {double} TL")
    public void turundeAktifHesapMevcut(String tur, double bakiye) {
        baglam.setHesapNo(baglam.hesapHazirla(tur, "aktif", bakiye));
    }

    // ----------------------------- Then ------------------------------

    @Then("bakiye {double} TL olmalı")
    public void bakiyeOlmali(double beklenen) {
        assertEquals(beklenen, baglam.guncelHesap().getBalance(), 0.001);
    }

    @Then("bakiye değişmemeli")
    public void bakiyeDegismemeli() {
        assertEquals(baglam.getOncekiBakiye(), baglam.guncelHesap().getBalance(), 0.001);
    }

    @Then("işlem reddedilmeli")
    public void islemReddedilmeli() {
        assertNotNull(baglam.getSonHata(), "İşlemin reddedilmesi bekleniyordu ama başarılı oldu");
    }

    @Then("işlem başarılı olmalı")
    public void islemBasariliOlmali() {
        Exception hata = baglam.getSonHata();
        assertNull(hata, "İşlemin başarılı olması bekleniyordu ama reddedildi: "
                + (hata == null ? "" : hata.getMessage()));
    }

    @Then("işlem geçmişinde {word} kaydı bulunmalı")
    public void islemGecmisindeKayitBulunmali(String tip) {
        TransactionType beklenenTip = TransactionType.valueOf(tip);
        boolean varMi = accountService.getTransactionHistory(baglam.getHesapNo()).stream()
                .anyMatch(t -> t.getType() == beklenenTip);
        assertTrue(varMi, "İşlem geçmişinde " + tip + " kaydı bulunamadı");
    }

    @Then("hesap durumu {word} olmalı")
    public void hesapDurumuOlmali(String durumAdi) {
        assertEquals(SenaryoBaglami.durum(durumAdi), baglam.guncelHesap().getStatus());
    }
}
