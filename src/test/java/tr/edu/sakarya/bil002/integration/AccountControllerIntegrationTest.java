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
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Entegrasyon testleri: HTTP katmanından veritabanına kadar tüm akışı test edin.
 * Endpoint ve durum kodları için docs/API.md belgesine bakın.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class AccountControllerIntegrationTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private AccountService accountService;
    @Tag("hata")
    @Test
    void getAccount_bulunamayan_404Donmeli() throws Exception {
        // R-10.2: mevcut olmayan hesap 404 Not Found dönmeli (Rapor: H-13)
        mockMvc.perform(get("/api/accounts/0000000000"))
                .andExpect(status().isNotFound());
    }
    @Test
    void getAccount_mevcutHesap_200Donmeli() throws Exception {
        Account hesap = accountService.createAccount("Ali", "STANDARD", 250.0);
        mockMvc.perform(get("/api/accounts/" + hesap.getAccountNumber()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value(hesap.getAccountNumber()))
                .andExpect(jsonPath("$.ownerName").value("Ali"))
                .andExpect(jsonPath("$.balance").value(250.0));
    }
    @Test
    void getAllAccounts_200Donmeli() throws Exception {
        accountService.createAccount("Ayşe", "STANDARD", 100.0);
        mockMvc.perform(get("/api/accounts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }
    @Test
    void createAccount_gecerliIstek_201Donmeli() throws Exception {
        String body = "{\"ownerName\":\"Ali Yılmaz\",\"accountType\":\"STANDARD\",\"initialBalance\":1000.0}";
        mockMvc.perform(post("/api/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ownerName").value("Ali Yılmaz"))
                .andExpect(jsonPath("$.accountType").value("STANDARD"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.balance").value(1000.0))
                .andExpect(jsonPath("$.accountNumber").isNotEmpty());
    }
    @Test
    void createAccount_bosIsim_400Donmeli() throws Exception {
        String body = "{\"ownerName\":\"\",\"accountType\":\"STANDARD\",\"initialBalance\":100.0}";
        mockMvc.perform(post("/api/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }
    @Test
    void deposit_aktifHesap_200Donmeli() throws Exception {
        Account hesap = accountService.createAccount("Ali", "STANDARD", 100.0);
        mockMvc.perform(post("/api/accounts/" + hesap.getAccountNumber() + "/deposit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\": 500.0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(600.0));
    }
    @Test
    void deposit_limitAsimi_422Donmeli() throws Exception {
        Account hesap = accountService.createAccount("Ali", "STANDARD", 100.0);
        mockMvc.perform(post("/api/accounts/" + hesap.getAccountNumber() + "/deposit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\": 15000.0}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422));
    }
    @Test
    void withdraw_aktifHesap_200Donmeli() throws Exception {
        Account hesap = accountService.createAccount("Ali", "STANDARD", 1000.0);
        mockMvc.perform(post("/api/accounts/" + hesap.getAccountNumber() + "/withdraw")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\": 300.0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(700.0));
    }
    @Test
    void withdraw_yetersizBakiye_422Donmeli() throws Exception {
        Account hesap = accountService.createAccount("Ali", "STANDARD", 100.0);
        mockMvc.perform(post("/api/accounts/" + hesap.getAccountNumber() + "/withdraw")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\": 250.0}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422));
    }

    @Test
    void freeze_aktifVeKapaliHesap_200Ve409Donmeli() throws Exception {
        Account aktif = accountService.createAccount("Ali", "STANDARD", 100.0);
        mockMvc.perform(post("/api/accounts/" + aktif.getAccountNumber() + "/freeze"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FROZEN"));

        Account kapali = accountService.createAccount("Ayşe", "STANDARD", 0.0);
        accountService.closeAccount(kapali.getAccountNumber());
        mockMvc.perform(post("/api/accounts/" + kapali.getAccountNumber() + "/freeze"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void unfreeze_dondurulmusVeAktifHesap_200Ve409Donmeli() throws Exception {
        Account hesap = accountService.createAccount("Ali", "STANDARD", 100.0);
        accountService.freezeAccount(hesap.getAccountNumber());

        mockMvc.perform(post("/api/accounts/" + hesap.getAccountNumber() + "/unfreeze"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        mockMvc.perform(post("/api/accounts/" + hesap.getAccountNumber() + "/unfreeze"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void close_sifirBakiyeVeZatenKapali_200Ve409Donmeli() throws Exception {
        Account hesap = accountService.createAccount("Ali", "STANDARD", 0.0);

        mockMvc.perform(post("/api/accounts/" + hesap.getAccountNumber() + "/close"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));

        mockMvc.perform(post("/api/accounts/" + hesap.getAccountNumber() + "/close"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void interest_aktifVeDondurulmusHesap_200Ve409Donmeli() throws Exception {
        Account aktif = accountService.createAccount("Ali", "STANDARD", 12000.0);
        mockMvc.perform(post("/api/accounts/" + aktif.getAccountNumber() + "/interest"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(12030.0));

        Account dondurulmus = accountService.createAccount("Ayşe", "STANDARD", 1000.0);
        accountService.freezeAccount(dondurulmus.getAccountNumber());
        mockMvc.perform(post("/api/accounts/" + dondurulmus.getAccountNumber() + "/interest"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void getTransactions_mevcutVeOlmayanHesap_200Ve404Donmeli() throws Exception {
        Account hesap = accountService.createAccount("Ali", "STANDARD", 100.0);
        accountService.deposit(hesap.getAccountNumber(), 200.0);

        mockMvc.perform(get("/api/accounts/" + hesap.getAccountNumber() + "/transactions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].type").value("DEPOSIT"));

        mockMvc.perform(get("/api/accounts/0000000000/transactions"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void transfer_basariliVeYetersizBakiye_200Ve422Donmeli() throws Exception {
        Account kaynak = accountService.createAccount("Ali", "STANDARD", 500.0);
        Account hedef = accountService.createAccount("Ayşe", "STANDARD", 100.0);

        String gecerli = "{\"fromAccount\":\"" + kaynak.getAccountNumber()
                + "\",\"toAccount\":\"" + hedef.getAccountNumber() + "\",\"amount\":200.0}";
        mockMvc.perform(post("/api/transactions/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(gecerli))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value(200.0));

        String yetersiz = "{\"fromAccount\":\"" + kaynak.getAccountNumber()
                + "\",\"toAccount\":\"" + hedef.getAccountNumber() + "\",\"amount\":900.0}";
        mockMvc.perform(post("/api/transactions/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(yetersiz))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422));
    }

    @Test
    void getTransactionsAlternatifYol_200Ve404Donmeli() throws Exception {
        Account hesap = accountService.createAccount("Ali", "STANDARD", 100.0);
        accountService.deposit(hesap.getAccountNumber(), 50.0);

        mockMvc.perform(get("/api/transactions/" + hesap.getAccountNumber()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].amount").value(50.0));

        mockMvc.perform(get("/api/transactions/0000000000"))
                .andExpect(status().isNotFound());
    }
}
