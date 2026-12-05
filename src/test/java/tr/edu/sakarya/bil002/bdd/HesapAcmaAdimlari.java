package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertTrue;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

import tr.edu.sakarya.bil002.service.AccountService;

/** Hesap açma adımları (hesap_acma.feature). */
public class HesapAcmaAdimlari {

    @Autowired
    private SenaryoBaglami baglam;

    @Autowired
    private AccountService accountService;

    @When("{string} adına {word} türünde {double} TL bakiyeyle hesap açılır")
    public void hesapAcilir(String ad, String tur, double bakiye) {
        baglam.setHesapNo(accountService.createAccount(ad, tur, bakiye).getAccountNumber());
    }

    @When("{string} adına {word} türünde başlangıç bakiyesi verilmeden hesap açılır")
    public void bakiyesizHesapAcilir(String ad, String tur) {
        baglam.setHesapNo(accountService.createAccount(ad, tur, null).getAccountNumber());
    }

    @When("{string} adına {word} türünde {double} TL bakiyeyle hesap açılmaya çalışılır")
    public void hesapAcilmayaCalisilir(String ad, String tur, double bakiye) {
        baglam.dene(() -> baglam.setHesapNo(accountService.createAccount(ad, tur, bakiye).getAccountNumber()));
    }

    @Then("hesap numarası 10 haneli olmalı ve 0 ile başlamamalı")
    public void hesapNumarasiGecerliOlmali() {
        String no = baglam.getHesapNo();
        assertTrue(no.matches("[1-9][0-9]{9}"), "Geçersiz hesap numarası: " + no);
    }
}
