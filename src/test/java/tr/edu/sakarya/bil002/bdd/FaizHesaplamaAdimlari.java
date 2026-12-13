package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.service.AccountService;

public class FaizHesaplamaAdimlari {

    @Autowired
    private AccountService accountService;

    private Account hesap;
    private Exception yakalananHata;

    @Given("faiz için {double} TL bakiyeli {word} aktif hesap mevcut")
    public void faizIcinAktifHesap(double bakiye, String tur) {
        yakalananHata = null;
        hesap = accountService.createAccount("Müşteri", tur, bakiye);
    }

    @Given("faiz için {double} TL bakiyeli dondurulmuş hesap mevcut")
    public void faizIcinDondurulmusHesap(double bakiye) {
        yakalananHata = null;
        hesap = accountService.createAccount("Müşteri", "STANDARD", bakiye);
        accountService.freezeAccount(hesap.getAccountNumber());
    }

    @Given("faiz için kapalı bir hesap mevcut")
    public void faizIcinKapaliHesap() {
        yakalananHata = null;
        hesap = accountService.createAccount("Müşteri", "STANDARD", 0.0);
        accountService.closeAccount(hesap.getAccountNumber());
    }

    @When("hesaba aylık faiz uygulanır")
    public void hesabaAylikFaizUygulanir() {
        accountService.calculateInterest(hesap.getAccountNumber());
    }

    @When("hesaba aylık faiz uygulanmaya çalışılır")
    public void hesabaAylikFaizUygulanmayaCalisilir() {
        try {
            accountService.calculateInterest(hesap.getAccountNumber());
        } catch (Exception e) {
            yakalananHata = e;
        }
    }

    @Then("faiz sonrası bakiye {double} TL olmalı")
    public void faizSonrasiBakiye(double beklenen) {
        double gercek = accountService.getAccount(hesap.getAccountNumber()).getBalance();
        assertEquals(beklenen, gercek, 0.001);
    }

    @Then("faiz işlemi reddedilmeli")
    public void faizIslemiReddedilmeli() {
        assertNotNull(yakalananHata, "Faiz işleminin reddedilmesi bekleniyordu");
    }
}