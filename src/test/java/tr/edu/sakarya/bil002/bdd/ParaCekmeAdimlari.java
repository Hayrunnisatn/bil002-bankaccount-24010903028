package tr.edu.sakarya.bil002.bdd;

import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

import tr.edu.sakarya.bil002.service.AccountService;

/** Para çekme adımları (para_cekme.feature, gunluk_limit.feature). */
public class ParaCekmeAdimlari {

    @Autowired
    private SenaryoBaglami baglam;

    @Autowired
    private AccountService accountService;

    @When("hesaptan {double} TL çekilir")
    public void hesaptanParaCekilir(double tutar) {
        accountService.withdraw(baglam.getHesapNo(), tutar);
    }

    @When("hesaptan {double} TL çekilmeye çalışılır")
    public void hesaptanParaCekilmeyeCalisilir(double tutar) {
        baglam.oncekiBakiyeyiKaydet();
        baglam.dene(() -> accountService.withdraw(baglam.getHesapNo(), tutar));
    }
}
