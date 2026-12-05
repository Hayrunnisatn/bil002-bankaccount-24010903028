package tr.edu.sakarya.bil002.tdd;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * TDD — Yeni özellik: Hesap özeti (GET /api/accounts/{accountNumber}/summary).
 *
 * Özellik tanımı (ödevde önerilen özellik, ayrıntılar bu projede belirlendi):
 *  - totalDeposited   : hesabın başarılı (SUCCESS) DEPOSIT kayıtlarının toplamı
 *  - totalWithdrawn   : hesabın başarılı (SUCCESS) WITHDRAWAL kayıtlarının toplamı
 *  - transactionCount : hesabın işlem geçmişindeki tüm kayıtların sayısı (R-9.2)
 *  - Transfer ve faiz kayıtları toplamlara dahil edilmez, işlem sayısına dahildir.
 *  - Hesap yoksa 404 Not Found (Gereksinimler §7).
 *
 * Bu testler özellik yazılmadan ÖNCE yazılmıştır (Kırmızı → Yeşil → Yeniden Düzenleme).
 */
@SpringBootTest
@AutoConfigureMockMvc
class AccountSummaryTddTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AccountService accountService;

    @Test
    void ozet_yatirmaVeCekim_toplamlarVeIslemSayisiDogru() throws Exception {
        // TDD-01: 1.000 TL ile açılan hesaba 500 yatırılıp 200 çekilince
        // toplam yatırılan 500, toplam çekilen 200, işlem sayısı 2 olmalı (hesap açılışı kayıt oluşturmaz, R-1.7)
        Account hesap = accountService.createAccount("Ozet Bir", "STANDARD", 1000.0);
        accountService.deposit(hesap.getAccountNumber(), 500.0);
        accountService.withdraw(hesap.getAccountNumber(), 200.0);

        mockMvc.perform(get("/api/accounts/{no}/summary", hesap.getAccountNumber()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value(hesap.getAccountNumber()))
                .andExpect(jsonPath("$.totalDeposited").value(500.0))
                .andExpect(jsonPath("$.totalWithdrawn").value(200.0))
                .andExpect(jsonPath("$.transactionCount").value(2));
    }

    @Test
    void ozet_transfer_toplamlaraDahilDegilIslemSayisinaDahil() throws Exception {
        // TDD-02: transfer bir yatırma/çekme değildir; toplamlara girmez ama işlem sayısına girer
        Account kaynak = accountService.createAccount("Ozet Iki", "STANDARD", 1000.0);
        Account hedef = accountService.createAccount("Ozet Iki Hedef", "STANDARD", 0.0);
        accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 300.0);

        mockMvc.perform(get("/api/accounts/{no}/summary", kaynak.getAccountNumber()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDeposited").value(0.0))
                .andExpect(jsonPath("$.totalWithdrawn").value(0.0))
                .andExpect(jsonPath("$.transactionCount").value(1));
    }

    @Test
    void ozet_olmayanHesap_404Donmeli() throws Exception {
        // TDD-03: var olmayan hesabın özeti istenince 404 Not Found
        mockMvc.perform(get("/api/accounts/{no}/summary", "0000000000"))
                .andExpect(status().isNotFound());
    }
}
