package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

import tr.edu.sakarya.bil002.service.AccountService;

/** Hesaplar arası transfer adımları (transfer.feature). Hesaplar "gönderen", "alıcı" gibi adlarla tutulur. */
public class TransferAdimlari {

    @Autowired
    private SenaryoBaglami baglam;

    @Autowired
    private AccountService accountService;

    @Given("{word} hesap {word} ve bakiyesi {double} TL")
    public void adliHesapMevcut(String ad, String durumAdi, double bakiye) {
        baglam.adliHesapEkle(ad, baglam.hesapHazirla("STANDARD", durumAdi, bakiye));
    }

    @When("{word} hesaptan {word} hesaba {double} TL transfer edilir")
    public void transferEdilir(String gonderen, String alici, double tutar) {
        accountService.transfer(baglam.adliHesapNo(gonderen), baglam.adliHesapNo(alici), tutar);
    }

    @When("{word} hesaptan {word} hesaba {double} TL transfer edilmeye çalışılır")
    public void transferEdilmeyeCalisilir(String gonderen, String alici, double tutar) {
        baglam.dene(() -> accountService.transfer(
                baglam.adliHesapNo(gonderen), baglam.adliHesapNo(alici), tutar));
    }

    @Then("{word} hesabın bakiyesi {double} TL olmalı")
    public void adliHesabinBakiyesiOlmali(String ad, double beklenen) {
        assertEquals(beklenen, baglam.adliHesap(ad).getBalance(), 0.001);
    }
}
