package tr.edu.sakarya.bil002.integration;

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

@SpringBootTest
@AutoConfigureMockMvc

class AccountSummaryTddTest{

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AccountService accountService;

    @Test
    void getAccountSummary_yatirmaVeCekmeSonrasi_dogruOzetDonmeli() throws Exception {
        Account hesap = accountService.createAccount("Ali","STANDARD", 100.0);
        accountService.deposit(hesap.getAccountNumber(), 500.0);
        accountService.withdraw(hesap.getAccountNumber(), 200.0);

        mockMvc.perform(get("/api/accounts/" + hesap.getAccountNumber() + "/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value(hesap.getAccountNumber()))
                .andExpect(jsonPath("$.totalDeposited").value(500.0))
                .andExpect(jsonPath("$.totalWithdrawn").value(200.0))
                .andExpect(jsonPath("$.transactionCount").value(2));
    }

    @Test
    void getAccountSummary_olmayanHesap_404Donmeli() throws Exception{
        mockMvc.perform(get("/api/accounts/0000000000/summary"))
                .andExpect(status().isNotFound());
    }
}