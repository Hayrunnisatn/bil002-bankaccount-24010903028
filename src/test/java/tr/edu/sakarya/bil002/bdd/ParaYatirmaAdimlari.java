package tr.edu.sakarya.bil002.bdd;

import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

import tr.edu.sakarya.bil002.service.AccountService;

/**
 * ÖRNEK adım tanımları: src/test/resources/features/ornek_senaryo.feature için yazılmıştır.
 *
 * Not: Ortak adımlar (hesap hazırlama, bakiye ve hata kontrolleri) birden fazla feature dosyasında
 * kullanıldığı için OrtakAdimlar sınıfına taşındı; senaryo verisi SenaryoBaglami üzerinden paylaşılır.
 * Bu sınıfta yalnızca para yatırmaya özgü adımlar kaldı.
 */
public class ParaYatirmaAdimlari {

    @Autowired
    private SenaryoBaglami baglam;

    @Autowired
    private AccountService accountService;

    @When("hesaba {double} TL yatırılır")
    public void hesabaParaYatirilir(double tutar) {
        accountService.deposit(baglam.getHesapNo(), tutar);
    }

    @When("hesaba {double} TL yatırılmaya çalışılır")
    public void hesabaParaYatirilmayaCalisilir(double tutar) {
        baglam.oncekiBakiyeyiKaydet();
        baglam.dene(() -> accountService.deposit(baglam.getHesapNo(), tutar));
    }
}
