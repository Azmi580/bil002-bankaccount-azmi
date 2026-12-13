package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.service.AccountService;

public class HesapAcmaAdimlari {

    @Autowired
    private AccountService accountService;

    private Account acilanHesap;
    private Exception yakalananHata;

    @Given("banka hesap açma servisi hazırdır")
    public void bankaHesapAcmaServisiHazirdir(){
        acilanHesap = null;
        yakalananHata = null;
    }

    @When("{string} adına {string} türünde {double} TL bakiye ile hesap açılır")
    public void hesapAcilir(String isim, String tur, double bakiye){
        acilanHesap = accountService.createAccount(isim, tur, bakiye);
    }

    @When("{string} adına {string} türünde {double} TL bakiye ile hesap açılmaya çalışılır")
    public void hesapAcilmayaCalisilir(String isim, String tur, double bakiye){
        try {
            acilanHesap = accountService.createAccount(isim, tur, bakiye);
        } catch (Exception a){
            yakalananHata = a;
        }
    }

    @Then("açılan hesap {word} durumunda ve bakiyesi {double} TL olmalı")
    public void acilanHesapDogrulanir(String durum, double beklenenBakiye){
        assertNotNull(acilanHesap);
        assertEquals(AccountStatus.valueOf(durum), acilanHesap.getStatus());
        assertEquals(beklenenBakiye, acilanHesap.getBalance(), 0.001);
    }

    @Then("açılan hesabın numarası 10 haneli olmalı")
    public void hesapNumarasiOnHaneOlmali(){
        assertTrue(acilanHesap.getAccountNumber().matches("^[1-9][0-9]{9}$"));
    }

    @Then("hesap açma işlemi reddedilmeli")
    public void hesapAcmaReddedilmeli(){
        assertNotNull(yakalananHata, "Hesap acma işleminin reddedilmesi bekleniyordu.");
    }
}
