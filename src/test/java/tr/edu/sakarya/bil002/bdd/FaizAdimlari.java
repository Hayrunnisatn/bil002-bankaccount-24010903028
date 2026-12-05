package tr.edu.sakarya.bil002.bdd;

import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

import tr.edu.sakarya.bil002.service.AccountService;

/** Aylık faiz adımları (faiz.feature). */
public class FaizAdimlari {

    @Autowired
    private SenaryoBaglami baglam;

    @Autowired
    private AccountService accountService;

    @When("hesaba aylık faiz uygulanır")
    public void hesabaAylikFaizUygulanir() {
        accountService.calculateInterest(baglam.getHesapNo());
    }

    @When("hesaba aylık faiz uygulanmaya çalışılır")
    public void hesabaAylikFaizUygulanmayaCalisilir() {
        baglam.oncekiBakiyeyiKaydet();
        baglam.dene(() -> accountService.calculateInterest(baglam.getHesapNo()));
    }
}
