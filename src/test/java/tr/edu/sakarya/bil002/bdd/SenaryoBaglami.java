package tr.edu.sakarya.bil002.bdd;

import java.util.HashMap;
import java.util.Map;

import io.cucumber.spring.ScenarioScope;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Bir senaryo boyunca adım sınıfları arasında paylaşılan "hafıza".
 * Her senaryo için yeni bir örnek oluşturulur (@ScenarioScope), böylece senaryolar birbirini etkilemez.
 *
 * - Tek hesaplı senaryolar için "geçerli hesap" (hesapNo)
 * - Transfer gibi çok hesaplı senaryolar için adlandırılmış hesaplar ("gönderen", "alıcı")
 * - "...çalışılır" adımlarında yakalanan son hata ve işlem öncesi bakiye
 */
@Component
@ScenarioScope
public class SenaryoBaglami {

    @Autowired
    private AccountService accountService;

    private String hesapNo;
    private final Map<String, String> adliHesaplar = new HashMap<>();
    private Exception sonHata;
    private double oncekiBakiye;

    /** Feature dosyasındaki Türkçe durum adını hesap durumuna çevirir. */
    public static AccountStatus durum(String durumAdi) {
        switch (durumAdi) {
            case "aktif":
                return AccountStatus.ACTIVE;
            case "dondurulmuş":
                return AccountStatus.FROZEN;
            case "kapalı":
                return AccountStatus.CLOSED;
            default:
                throw new IllegalArgumentException("Bilinmeyen hesap durumu: " + durumAdi);
        }
    }

    /** İstenen tür, durum ve bakiyeyle bir test hesabı hazırlar ve numarasını döndürür. */
    public String hesapHazirla(String tur, String durumAdi, double bakiye) {
        String no = accountService.createAccount("BDD Müşterisi", tur, bakiye).getAccountNumber();
        AccountStatus istenen = durum(durumAdi);
        if (istenen == AccountStatus.FROZEN) {
            accountService.freezeAccount(no);
        } else if (istenen == AccountStatus.CLOSED) {
            accountService.closeAccount(no);
        }
        return no;
    }

    /** İşlemi dener; reddedilirse hatayı saklar (Then adımlarında kontrol edilir). */
    public void dene(Runnable islem) {
        sonHata = null;
        try {
            islem.run();
        } catch (Exception e) {
            sonHata = e;
        }
    }

    /** Geçerli hesabın şu anki bakiyesini "işlem öncesi bakiye" olarak kaydeder. */
    public void oncekiBakiyeyiKaydet() {
        oncekiBakiye = guncelHesap().getBalance();
    }

    public Account guncelHesap() {
        return accountService.getAccount(hesapNo);
    }

    public Account adliHesap(String ad) {
        return accountService.getAccount(adliHesapNo(ad));
    }

    public String getHesapNo() {
        return hesapNo;
    }

    public void setHesapNo(String hesapNo) {
        this.hesapNo = hesapNo;
    }

    public String adliHesapNo(String ad) {
        return adliHesaplar.get(ad);
    }

    public void adliHesapEkle(String ad, String no) {
        adliHesaplar.put(ad, no);
    }

    public Exception getSonHata() {
        return sonHata;
    }

    public double getOncekiBakiye() {
        return oncekiBakiye;
    }
}
