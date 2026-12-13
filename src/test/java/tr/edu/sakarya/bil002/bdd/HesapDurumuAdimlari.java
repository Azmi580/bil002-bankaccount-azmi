package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.service.AccountService;

public class HesapDurumuAdimlari {

    @Autowired
    private AccountService accountService;

    private Account hesap;
    private Exception yakalananHata;

    @Given("durum testi için {double} TL bakiyeli aktif hesap mevcut")
    public void durumTestiAktifHesap(double bakiye) {
        yakalananHata = null;
        hesap = accountService.createAccount("Müşteri", "STANDARD", bakiye);
    }

    @Given("durum testi için {double} TL bakiyeli dondurulmuş hesap mevcut")
    public void durumTestiDondurulmusHesap(double bakiye) {
        yakalananHata = null;
        hesap = accountService.createAccount("Müşteri", "STANDARD", bakiye);
        accountService.freezeAccount(hesap.getAccountNumber());
    }

    @Given("durum testi için kapalı bir hesap mevcut")
    public void durumTestiKapaliHesap() {
        yakalananHata = null;
        hesap = accountService.createAccount("Müşteri", "STANDARD", 0.0);
        accountService.closeAccount(hesap.getAccountNumber());
    }

    @When("hesap dondurulur")
    public void hesapDondurulur() {
        accountService.freezeAccount(hesap.getAccountNumber());
    }

    @When("hesap dondurması kaldırılır")
    public void hesapDondurmasiKaldirilir() {
        accountService.unfreezeAccount(hesap.getAccountNumber());
    }

    @When("hesap kapatılır")
    public void hesapKapatilir() {
        accountService.closeAccount(hesap.getAccountNumber());
    }

    @When("hesap dondurulmaya çalışılır")
    public void hesapDondurulmayaCalisilir() {
        try {
            accountService.freezeAccount(hesap.getAccountNumber());
        } catch (Exception e) {
            yakalananHata = e;
        }
    }

    @When("hesap dondurması kaldırılmaya çalışılır")
    public void hesapDondurmasiKaldirilmayaCalisilir() {
        try {
            accountService.unfreezeAccount(hesap.getAccountNumber());
        } catch (Exception e) {
            yakalananHata = e;
        }
    }

    @When("hesap kapatılmaya çalışılır")
    public void hesapKapatilmayaCalisilir() {
        try {
            accountService.closeAccount(hesap.getAccountNumber());
        } catch (Exception e) {
            yakalananHata = e;
        }
    }

    @Then("hesap durumu {word} olmalı")
    public void hesapDurumuOlmali(String beklenenDurum) {
        Account guncel = accountService.getAccount(hesap.getAccountNumber());
        assertEquals(AccountStatus.valueOf(beklenenDurum), guncel.getStatus());
    }

    @Then("durum geçişi reddedilmeli ve hesap durumu {word} kalmalı")
    public void durumGecisiReddedilmeli(String beklenenDurum) {
        assertNotNull(yakalananHata, "Durum geçişinin reddedilmesi bekleniyordu");
        Account guncel = accountService.getAccount(hesap.getAccountNumber());
        assertEquals(AccountStatus.valueOf(beklenenDurum), guncel.getStatus());
    }
}