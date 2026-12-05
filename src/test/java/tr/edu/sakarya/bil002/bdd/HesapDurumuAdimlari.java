package tr.edu.sakarya.bil002.bdd;

import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

import tr.edu.sakarya.bil002.service.AccountService;

/** Dondurma, dondurmayı kaldırma (çözme) ve kapatma adımları (hesap_durumu.feature). */
public class HesapDurumuAdimlari {

    @Autowired
    private SenaryoBaglami baglam;

    @Autowired
    private AccountService accountService;

    @When("hesaba {word} işlemi uygulanır")
    public void hesabaIslemUygulanir(String islem) {
        uygula(islem);
    }

    @When("hesaba {word} işlemi uygulanmaya çalışılır")
    public void hesabaIslemUygulanmayaCalisilir(String islem) {
        baglam.oncekiBakiyeyiKaydet();
        baglam.dene(() -> uygula(islem));
    }

    private void uygula(String islem) {
        String no = baglam.getHesapNo();
        switch (islem) {
            case "dondurma":
                accountService.freezeAccount(no);
                break;
            case "çözme":
                accountService.unfreezeAccount(no);
                break;
            case "kapatma":
                accountService.closeAccount(no);
                break;
            default:
                throw new IllegalArgumentException("Bilinmeyen işlem: " + islem);
        }
    }
}
