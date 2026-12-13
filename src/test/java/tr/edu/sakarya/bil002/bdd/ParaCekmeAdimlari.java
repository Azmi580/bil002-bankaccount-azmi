package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.service.AccountService;

public class ParaCekmeAdimlari {

    @Autowired
    private AccountService accountService;

    private Account hesap;
    private Exception yakalananHata;

    @Given("çekim için {double} TL bakiyeli {word} aktif hesap mevcut")
    public void cekimIcinAktifHesapMevcut(double bakiye, String tur) {
        yakalananHata = null;
        hesap = accountService.createAccount("Müşteri", tur, bakiye);
    }

    @Given("çekim için {double} TL bakiyeli dondurulmuş hesap mevcut")
    public void cekimIcinDondurulmusHesapMevcut(double bakiye) {
        yakalananHata = null;
        hesap = accountService.createAccount("Müşteri", "STANDARD", bakiye);
        accountService.freezeAccount(hesap.getAccountNumber());
    }

    @When("hesaptan {double} TL çekilir")
    public void hesaptanParaCekilir(double tutar) {
        accountService.withdraw(hesap.getAccountNumber(), tutar);
    }

    @When("hesaptan {double} TL çekilmeye çalışılır")
    public void hesaptanParaCekilmeyeCalisilir(double tutar) {
        try {
            accountService.withdraw(hesap.getAccountNumber(), tutar);
        } catch (Exception e) {
            yakalananHata = e;
        }
    }

    @Then("çekim sonrası bakiye {double} TL olmalı")
    public void cekimSonrasiBakiyeOlmali(double beklenen) {
        double gercek = accountService.getAccount(hesap.getAccountNumber()).getBalance();
        assertEquals(beklenen, gercek, 0.001);
    }

    @Then("çekim işlem geçmişinde WITHDRAWAL kaydı bulunmalı")
    public void cekimIslemGecmisindeKayitBulunmali() {
        boolean varMi = accountService.getTransactionHistory(hesap.getAccountNumber()).stream()
                .anyMatch(t -> t.getType() == TransactionType.WITHDRAWAL);
        assertTrue(varMi, "İşlem geçmişinde WITHDRAWAL kaydı bulunamadı");
    }

    @Then("çekim işlemi reddedilmeli ve bakiye {double} TL kalmalı")
    public void cekimReddedilmeliVeBakiyeKalmali(double beklenenBakiye) {
        assertNotNull(yakalananHata, "Çekim işleminin reddedilmesi bekleniyordu");
        double gercek = accountService.getAccount(hesap.getAccountNumber()).getBalance();
        assertEquals(beklenenBakiye, gercek, 0.001);
    }
}