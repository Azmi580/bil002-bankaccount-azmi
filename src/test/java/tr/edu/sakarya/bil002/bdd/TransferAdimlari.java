package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.service.AccountService;

public class TransferAdimlari {

    @Autowired
    private AccountService accountService;

    private Account kaynak;
    private Account hedef;
    private Exception yakalananHata;

    @Given("transfer için {double} TL bakiyeli kaynak ve {double} TL bakiyeli hedef hesap mevcut")
    public void transferHesaplariMevcut(double kaynakBakiye, double hedefBakiye) {
        yakalananHata = null;
        kaynak = accountService.createAccount("Ali", "STANDARD", kaynakBakiye);
        hedef = accountService.createAccount("Ayşe", "STANDARD", hedefBakiye);
    }

    @Given("transfer için kaynak hesap dondurulmuş durumda")
    public void kaynakHesapDondurulmus() {
        accountService.freezeAccount(kaynak.getAccountNumber());
    }

    @Given("transfer için hedef hesap dondurulmuş durumda")
    public void hedefHesapDondurulmus() {
        accountService.freezeAccount(hedef.getAccountNumber());
    }

    @When("kaynak hesaptan hedef hesaba {double} TL transfer edilir")
    public void transferEdilir(double tutar) {
        accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), tutar);
    }

    @When("kaynak hesaptan hedef hesaba {double} TL transfer edilmeye çalışılır")
    public void transferEdilmeyeCalisilir(double tutar) {
        try {
            accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), tutar);
        } catch (Exception e) {
            yakalananHata = e;
        }
    }

    @When("kaynak hesaptan kendi hesabına {double} TL transfer edilmeye çalışılır")
    public void ayniHesabaTransferCalisilir(double tutar) {
        try {
            accountService.transfer(kaynak.getAccountNumber(), kaynak.getAccountNumber(), tutar);
        } catch (Exception e) {
            yakalananHata = e;
        }
    }

    @Then("transfer sonrası kaynak bakiye {double} TL ve hedef bakiye {double} TL olmalı")
    public void transferSonrasiBakiyeler(double beklenenKaynak, double beklenenHedef) {
        assertEquals(beklenenKaynak, accountService.getAccount(kaynak.getAccountNumber()).getBalance(), 0.001);
        assertEquals(beklenenHedef, accountService.getAccount(hedef.getAccountNumber()).getBalance(), 0.001);
    }

    @Then("transfer işlemi reddedilmeli ve kaynak bakiye {double} TL, hedef bakiye {double} TL kalmalı")
    public void transferReddedilmeli(double beklenenKaynak, double beklenenHedef) {
        assertNotNull(yakalananHata, "Transfer işleminin reddedilmesi bekleniyordu");
        assertEquals(beklenenKaynak, accountService.getAccount(kaynak.getAccountNumber()).getBalance(), 0.001);
        assertEquals(beklenenHedef, accountService.getAccount(hedef.getAccountNumber()).getBalance(), 0.001);
    }
}