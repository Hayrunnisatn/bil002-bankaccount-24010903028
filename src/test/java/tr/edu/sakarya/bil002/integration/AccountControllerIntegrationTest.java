package tr.edu.sakarya.bil002.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Entegrasyon testleri: HTTP katmanından veritabanına kadar tüm akışı test edin.
 * Endpoint ve durum kodları için docs/API.md belgesine bakın.
 *
 * Her endpoint için en az bir başarılı ve bir hatalı istek vardır. Hazırlık (hesap açma, dondurma, kapatma)
 * servis üzerinden yapılır; test edilen işlem her zaman HTTP isteğiyle (MockMvc) gönderilir.
 * Beklenen durum kodları: docs/API.md ve Gereksinimler §7 (400 / 404 / 409 / 422).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class AccountControllerIntegrationTest {

    private static final String OLMAYAN_HESAP = "0000000000";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AccountService accountService;

    /** Test için hazır hesap açar (hazırlık adımı) ve hesap numarasını döndürür. */
    private String hesapAc(String tur, double bakiye) {
        return accountService.createAccount("Entegrasyon Test", tur, bakiye).getAccountNumber();
    }

    // ===================== POST /api/accounts — Hesap aç =====================

    @Test
    void createAccount_gecerliIstek_201Donmeli() throws Exception {
        // API-02 | POST /api/accounts | geçerli istek -> 201 Created, hesap JSON'u döner
        mockMvc.perform(post("/api/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"ownerName": "Ayşe Yılmaz", "accountType": "STANDARD", "initialBalance": 1000}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accountNumber").exists())
                .andExpect(jsonPath("$.ownerName").value("Ayşe Yılmaz"))
                .andExpect(jsonPath("$.balance").value(1000.0))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void createAccount_bosIsim_400Donmeli() throws Exception {
        // API-05 | POST /api/accounts | R-1.1, §7: boş ad -> 400 Bad Request
        mockMvc.perform(post("/api/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"ownerName": "", "accountType": "STANDARD", "initialBalance": 100}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createAccount_bozukJson_400Donmeli() throws Exception {
        // API-06 | POST /api/accounts | §7: bozuk (okunamayan) JSON -> 400 Bad Request
        mockMvc.perform(post("/api/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerName\": \"Ayşe\", "))
                .andExpect(status().isBadRequest());
    }

    // ===================== GET /api/accounts — Tüm hesaplar =====================

    @Test
    void getAllAccounts_200VeListeDonmeli() throws Exception {
        // API-07 | GET /api/accounts | 200 OK, hesap nesnelerinden oluşan dizi
        hesapAc("STANDARD", 100.0);
        mockMvc.perform(get("/api/accounts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].accountNumber").exists());
    }

    // ===================== GET /api/accounts/{no} — Hesap bilgisi =====================

    @Test
    void getAccount_mevcutHesap_200Donmeli() throws Exception {
        // API-08 | GET /api/accounts/{no} | R-10.1: hesap varsa 200 OK ve hesap bilgisi
        String no = hesapAc("PREMIUM", 2500.0);
        mockMvc.perform(get("/api/accounts/{no}", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value(no))
                .andExpect(jsonPath("$.accountType").value("PREMIUM"))
                .andExpect(jsonPath("$.balance").value(2500.0));
    }

    @Tag("hata")
    @Test
    void getAccount_bulunamayan_404Donmeli() throws Exception {
        // API-01 | GET /api/accounts/{no} | R-10.2: hesap yoksa 404 Not Found. Rapor: H-13
        mockMvc.perform(get("/api/accounts/{no}", OLMAYAN_HESAP))
                .andExpect(status().isNotFound());
    }

    // ===================== POST /api/accounts/{no}/deposit — Para yatır =====================

    @Test
    void deposit_aktifHesap_200Donmeli() throws Exception {
        // API-03 | POST /api/accounts/{no}/deposit | geçerli yatırma -> 200, güncel bakiye döner
        String no = hesapAc("STANDARD", 1000.0);
        mockMvc.perform(post("/api/accounts/{no}/deposit", no)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount": 500}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(1500.0));
    }

    @Test
    void deposit_eksikTutar_400VeHataFormati() throws Exception {
        // API-04 | POST /api/accounts/{no}/deposit | amount yok -> 400; hata gövdesi §7 formatında (G-3)
        String no = hesapAc("STANDARD", 1000.0);
        mockMvc.perform(post("/api/accounts/{no}/deposit", no)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.path").value("/api/accounts/" + no + "/deposit"));
    }

    @Test
    void deposit_dondurulmusHesap_409Donmeli() throws Exception {
        // API-09 | POST /api/accounts/{no}/deposit | R-2.3, §7: hesap ACTIVE değil -> 409 Conflict
        String no = hesapAc("STANDARD", 1000.0);
        accountService.freezeAccount(no);
        mockMvc.perform(post("/api/accounts/{no}/deposit", no)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount": 100}
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void deposit_limitAsimi_422Donmeli() throws Exception {
        // API-10 | POST /api/accounts/{no}/deposit | R-2.4, §7: STANDARD 10.000,01 -> 422 Unprocessable Entity
        String no = hesapAc("STANDARD", 0.0);
        mockMvc.perform(post("/api/accounts/{no}/deposit", no)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount": 10000.01}
                                """))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void deposit_olmayanHesap_404Donmeli() throws Exception {
        // API-11 | POST /api/accounts/{no}/deposit | R-2.1, §7: hesap yok -> 404 Not Found
        mockMvc.perform(post("/api/accounts/{no}/deposit", OLMAYAN_HESAP)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount": 100}
                                """))
                .andExpect(status().isNotFound());
    }

    @Tag("hata")
    @Test
    void deposit_sifirTutar_400Donmeli() throws Exception {
        // API-12 | POST /api/accounts/{no}/deposit | R-2.2, §7: amount = 0 -> 400. Rapor: H-01 (API düzeyinde)
        String no = hesapAc("STANDARD", 1000.0);
        mockMvc.perform(post("/api/accounts/{no}/deposit", no)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount": 0}
                                """))
                .andExpect(status().isBadRequest());
    }

    // ===================== POST /api/accounts/{no}/withdraw — Para çek =====================

    @Test
    void withdraw_gecerliCekim_200Donmeli() throws Exception {
        // API-13 | POST /api/accounts/{no}/withdraw | geçerli çekim -> 200, güncel bakiye döner
        String no = hesapAc("STANDARD", 1000.0);
        mockMvc.perform(post("/api/accounts/{no}/withdraw", no)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount": 200}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(800.0));
    }

    @Test
    void withdraw_yetersizBakiye_422Donmeli() throws Exception {
        // API-14 | POST /api/accounts/{no}/withdraw | R-3.4, §7: bakiye + 0,01 -> 422 Unprocessable Entity
        String no = hesapAc("STANDARD", 1000.0);
        mockMvc.perform(post("/api/accounts/{no}/withdraw", no)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount": 1000.01}
                                """))
                .andExpect(status().isUnprocessableEntity());
    }

    @Tag("hata")
    @Test
    void withdraw_dondurulmusHesap_409Donmeli() throws Exception {
        // API-15 | POST /api/accounts/{no}/withdraw | R-3.3, §7: hesap ACTIVE değil -> 409. Rapor: H-07 (API düzeyinde)
        String no = hesapAc("STANDARD", 1000.0);
        accountService.freezeAccount(no);
        mockMvc.perform(post("/api/accounts/{no}/withdraw", no)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount": 100}
                                """))
                .andExpect(status().isConflict());
    }

    // ===================== POST /api/accounts/{no}/freeze | unfreeze | close =====================

    @Test
    void freeze_aktifHesap_200VeFrozen() throws Exception {
        // API-16 | POST /api/accounts/{no}/freeze | R-5.2: 200, status FROZEN
        String no = hesapAc("STANDARD", 500.0);
        mockMvc.perform(post("/api/accounts/{no}/freeze", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FROZEN"))
                .andExpect(jsonPath("$.balance").value(500.0));
    }

    @Test
    void freeze_kapaliHesap_409Donmeli() throws Exception {
        // API-17 | POST /api/accounts/{no}/freeze | R-5.1, §7: CLOSED hesap dondurulamaz -> 409
        String no = hesapAc("STANDARD", 0.0);
        accountService.closeAccount(no);
        mockMvc.perform(post("/api/accounts/{no}/freeze", no))
                .andExpect(status().isConflict());
    }

    @Test
    void unfreeze_dondurulmusHesap_200VeActive() throws Exception {
        // API-18 | POST /api/accounts/{no}/unfreeze | R-6.2: 200, status ACTIVE
        String no = hesapAc("STANDARD", 500.0);
        accountService.freezeAccount(no);
        mockMvc.perform(post("/api/accounts/{no}/unfreeze", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void unfreeze_aktifHesap_409Donmeli() throws Exception {
        // API-19 | POST /api/accounts/{no}/unfreeze | R-6.1, §7: hesap FROZEN değil -> 409
        String no = hesapAc("STANDARD", 500.0);
        mockMvc.perform(post("/api/accounts/{no}/unfreeze", no))
                .andExpect(status().isConflict());
    }

    @Test
    void close_sifirBakiye_200VeClosed() throws Exception {
        // API-20 | POST /api/accounts/{no}/close | R-7.3: bakiye 0 -> 200, status CLOSED
        String no = hesapAc("STANDARD", 0.0);
        mockMvc.perform(post("/api/accounts/{no}/close", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));
    }

    @Test
    void close_zatenKapali_409Donmeli() throws Exception {
        // API-21 | POST /api/accounts/{no}/close | R-7.1, §7: zaten kapalı -> 409
        String no = hesapAc("STANDARD", 0.0);
        accountService.closeAccount(no);
        mockMvc.perform(post("/api/accounts/{no}/close", no))
                .andExpect(status().isConflict());
    }

    // ===================== POST /api/accounts/{no}/interest — Faiz =====================

    @Test
    void interest_aktifHesap_200Donmeli() throws Exception {
        // API-22 | POST /api/accounts/{no}/interest | R-8.x: STANDARD 12.000 -> 200, bakiye 12.030
        String no = hesapAc("STANDARD", 12000.0);
        mockMvc.perform(post("/api/accounts/{no}/interest", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(12030.0));
    }

    @Test
    void interest_dondurulmusHesap_409Donmeli() throws Exception {
        // API-23 | POST /api/accounts/{no}/interest | R-8.1, §7: hesap ACTIVE değil -> 409
        String no = hesapAc("STANDARD", 1000.0);
        accountService.freezeAccount(no);
        mockMvc.perform(post("/api/accounts/{no}/interest", no))
                .andExpect(status().isConflict());
    }

    // ===================== GET /api/accounts/{no}/transactions — İşlem geçmişi =====================

    @Test
    void transactions_islemGecmisi_200VeListe() throws Exception {
        // API-24 | GET /api/accounts/{no}/transactions | R-9.2: 200, yapılan yatırma işlemi listede
        String no = hesapAc("STANDARD", 1000.0);
        accountService.deposit(no, 250.0);
        mockMvc.perform(get("/api/accounts/{no}/transactions", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].type").value("DEPOSIT"))
                .andExpect(jsonPath("$[0].amount").value(250.0))
                .andExpect(jsonPath("$[0].status").value("SUCCESS"));
    }

    @Test
    void transactions_olmayanHesap_404Donmeli() throws Exception {
        // API-25 | GET /api/accounts/{no}/transactions | R-9.1, §7: hesap yok -> 404
        mockMvc.perform(get("/api/accounts/{no}/transactions", OLMAYAN_HESAP))
                .andExpect(status().isNotFound());
    }

    // ===================== POST /api/transactions/transfer — Transfer =====================

    @Test
    void transfer_gecerliIstek_200VeMesaj() throws Exception {
        // API-26 | POST /api/transactions/transfer | R-4.6: 200, mesaj ve tutar döner; bakiyeler güncellenir
        String kaynak = hesapAc("STANDARD", 1000.0);
        String hedef = hesapAc("STANDARD", 500.0);
        mockMvc.perform(post("/api/transactions/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fromAccount": "%s", "toAccount": "%s", "amount": 300}
                                """.formatted(kaynak, hedef)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Transfer başarılı"))
                .andExpect(jsonPath("$.amount").value(300.0));
        mockMvc.perform(get("/api/accounts/{no}", kaynak))
                .andExpect(jsonPath("$.balance").value(700.0));
        mockMvc.perform(get("/api/accounts/{no}", hedef))
                .andExpect(jsonPath("$.balance").value(800.0));
    }

    @Test
    void transfer_eksikAlan_400Donmeli() throws Exception {
        // API-27 | POST /api/transactions/transfer | §7: toAccount eksik -> 400
        String kaynak = hesapAc("STANDARD", 1000.0);
        mockMvc.perform(post("/api/transactions/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fromAccount": "%s", "amount": 300}
                                """.formatted(kaynak)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void transfer_olmayanHedef_404Donmeli() throws Exception {
        // API-28 | POST /api/transactions/transfer | R-4.2, §7: hedef hesap yok -> 404
        String kaynak = hesapAc("STANDARD", 1000.0);
        mockMvc.perform(post("/api/transactions/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fromAccount": "%s", "toAccount": "%s", "amount": 300}
                                """.formatted(kaynak, OLMAYAN_HESAP)))
                .andExpect(status().isNotFound());
    }

    @Test
    void transfer_yetersizBakiye_422Donmeli() throws Exception {
        // API-29 | POST /api/transactions/transfer | R-4.5, §7: yetersiz bakiye -> 422
        String kaynak = hesapAc("STANDARD", 1000.0);
        String hedef = hesapAc("STANDARD", 0.0);
        mockMvc.perform(post("/api/transactions/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fromAccount": "%s", "toAccount": "%s", "amount": 1000.01}
                                """.formatted(kaynak, hedef)))
                .andExpect(status().isUnprocessableEntity());
    }

    @Tag("hata")
    @Test
    void transfer_ayniHesap_400Donmeli() throws Exception {
        // API-30 | POST /api/transactions/transfer | R-4.4, §7: aynı hesaba transfer -> 400. Rapor: H-06 (API düzeyinde)
        String hesap = hesapAc("STANDARD", 1000.0);
        mockMvc.perform(post("/api/transactions/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fromAccount": "%s", "toAccount": "%s", "amount": 300}
                                """.formatted(hesap, hesap)))
                .andExpect(status().isBadRequest());
    }

    // ===================== GET /api/transactions/{no} — İşlem geçmişi (alternatif yol) =====================

    @Test
    void transactionsAlternatif_200Donmeli() throws Exception {
        // API-31 | GET /api/transactions/{no} | 200, /api/accounts/{no}/transactions ile aynı içerik
        String no = hesapAc("STANDARD", 1000.0);
        accountService.withdraw(no, 100.0);
        mockMvc.perform(get("/api/transactions/{no}", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].type").value("WITHDRAWAL"));
    }

    @Test
    void transactionsAlternatif_olmayanHesap_404Donmeli() throws Exception {
        // API-32 | GET /api/transactions/{no} | R-9.1, §7: hesap yok -> 404
        mockMvc.perform(get("/api/transactions/{no}", OLMAYAN_HESAP))
                .andExpect(status().isNotFound());
    }
}
