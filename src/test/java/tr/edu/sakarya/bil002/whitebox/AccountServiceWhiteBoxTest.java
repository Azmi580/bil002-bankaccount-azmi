package tr.edu.sakarya.bil002.whitebox;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import tr.edu.sakarya.bil002.exception.AccountNotFoundException;
import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.exception.LimitExceededException;
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.repository.TransactionRepository;
import tr.edu.sakarya.bil002.service.AccountService;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Beyaz kutu testleri: kaynak kodu inceleyerek dal kapsama (branch coverage) hedefleyin.
 * Her if-else dalı için en az bir test olmalı. Kapsama raporu: mvn test → target/site/jacoco/index.html
 */
@ExtendWith(SpringExtension.class)
@SpringBootTest
class AccountServiceWhiteBoxTest {

    @Autowired
    private AccountService accountService;
    @Autowired
    private TransactionRepository transactionRepository;

    @Tag("hata")
    @Test
    void calculateInterest_standartHesap_dogruFaiz() {
        // R-8.2, R-8.3: STANDARD %3 yıllık -> 1000 * 0.03 / 12 = 2.50 TL (Rapor: H-10)

        Account hesap = accountService.createAccount("Ali", "STANDARD", 1000.0);

        Account sonuc = accountService.calculateInterest(hesap.getAccountNumber());

        assertEquals(1002.50, sonuc.getBalance(), 0.001);
    }

    @Tag("hata")
    @Test
    void calculateInterest_premiumHesap_dogruFaiz() {
        // R-8.2, R-8.3: PREMIUM %5 yıllık -> 1000 * 0.05 / 12 = 4.17 TL (Rapor: H-10)
        Account hesap = accountService.createAccount("Ali", "PREMIUM", 1000.0);

        Account sonuc = accountService.calculateInterest(hesap.getAccountNumber());

        assertEquals(1004.17, sonuc.getBalance(), 0.001);
    }

    @Test
    void withdraw_gunlukLimitKontrol_standart() {
        // Dal kapsamı: checkDailyWithdrawalLimit -> STANDARD (geçerli + aşım dalı)

        Account hesap = accountService.createAccount("Ali", "STANDARD", 10000.0);
        accountService.withdraw(hesap.getAccountNumber(), 3000.0);
        accountService.withdraw(hesap.getAccountNumber(), 2000.0);

        assertEquals(5000.0, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
        assertThrows(LimitExceededException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 1.0));
    }

    @Test
    void withdraw_gunlukLimitKontrol_premium() {
        // Dal kapsamı: checkDailyWithdrawalLimit -> PREMIUM (geçerli + aşım dalı)

        Account hesap = accountService.createAccount("Ayse", "PREMIUM", 30000.0);
        accountService.withdraw(hesap.getAccountNumber(), 15000.0);

        assertEquals(15000.0, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
        assertThrows(LimitExceededException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 6000.0));
    }

    // ... devamı öğrenciye bırakılır

    @Tag("hata")
    @Test
    void withdraw_dunkuCekimBugununLimitineDahilOlmamali(){
        // G-6, Bölüm 3, R-3.5: önceki günün çekimi bugünün limitini düşürmemeli (Rapor: H-11)

        Account hesap = accountService.createAccount("Ali", "STANDARD", 10000.0);

        Transaction dunkuCekim = new Transaction(hesap.getAccountNumber(), TransactionType.WITHDRAWAL,
                4000.0, 600.0, "Dunku Cekim", TransactionStatus.SUCCESS);

        dunkuCekim.setTimestamp(LocalDateTime.now().minusDays(1));
        transactionRepository.save(dunkuCekim);

        Account sonuc = accountService.withdraw(hesap.getAccountNumber(), 3000.0);

        assertEquals(7000.0, sonuc.getBalance(), 0.001);
    }

    @Tag("hata")
    @Test
    void deposit_reddedilenIslem_failedKayitOlusturmali(){
        // R-2.7, Bölüm 6: reddedilen yatırma denemesinde FAILED kayıt oluşmalı (Rapor: H-12)
        Account hesap = accountService.createAccount("Ali", "STANDARD", 100.0);

        assertThrows(LimitExceededException.class,
                () -> accountService.deposit(hesap.getAccountNumber(), 15000.0));

        List<Transaction> gecmis = accountService.getTransactionHistory(hesap.getAccountNumber());
        assertFalse(gecmis.isEmpty());
        assertEquals(TransactionStatus.FAILED, gecmis.get(0).getStatus());
    }

    @Test
    void createAccount_nullAd_reddedilmeli(){
        // Dal kapsamı: createAccount -> ownerName == null dalı (R-1.1)
        assertThrows(IllegalArgumentException.class,
                () -> accountService.createAccount(null, "STANDARD", 0.0));
    }

    @Test
    void findAccount_getAccount_getAllAccounts_dallar(){
        // Dal kapsamı: findAccount, getAccount (bulunan + bulunamayan), getAllAccounts
        Account hesap = accountService.createAccount("Ali", "STANDARD", 50.0);

        assertTrue(accountService.findAccount(hesap.getAccountNumber()).isPresent());
        assertTrue(accountService.findAccount("0000000000").isEmpty());
        assertFalse(accountService.getAllAccounts().isEmpty());
        assertThrows(AccountNotFoundException.class,
                () -> accountService.getAccount("0000000000"));
    }

    @Test
    void depsitVeWithdraw_nullVeNegatifTutar_reddedilmeli(){
        // Dal kapsamı: deposit(amount == null), withdraw(amount == null, amount < 0)
        Account hesap = accountService.createAccount("Ali", "STANDARD", 100.0);

        assertThrows(IllegalArgumentException.class,
                () -> accountService.deposit(hesap.getAccountNumber(), null));
        assertThrows(IllegalArgumentException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), null));
        assertThrows(IllegalArgumentException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), -50.0));
    }

    @Test
    void transfer_nullVeSifirTutar_reddedilmeli(){
        //Dal kapsamı: transfer -> amount == null ve amount <= 0 dalları (R-4.1)
        Account kaynak = accountService.createAccount("Ali", "STANDARD", 200.0);
        Account hedef = accountService.createAccount("Ayse", "STANDARD", 100.0);

        assertThrows(IllegalArgumentException.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), null));
        assertThrows(IllegalArgumentException.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 0.0));
    }

    @Test
    void calculateInterest_dondurulmusHesap_reddedilmeli(){
        //Dal kapsami: calculateIntertest -> requireActive false dalı (R-8.1)
        Account hesap = accountService.createAccount("Ali","STANDARD", 1000.0);
        accountService.freezeAccount(hesap.getAccountNumber());

        assertThrows(InvalidAccountStateException.class,
                () -> accountService.calculateInterest(hesap.getAccountNumber()));
    }

    @Test
    void getTransactionHistory_gecmisVeOlmayanHesap(){
        //Dal kapsamı : getTransactionHistory + TransactionService.getHistory (R-9.1, R-9.2)
        Account hesap = accountService.createAccount("Ali", "STANDARD", 100.0);
        accountService.deposit(hesap.getAccountNumber(),200.0);

        List<Transaction> gecmis = accountService.getTransactionHistory(hesap.getAccountNumber());
        assertEquals(1, gecmis.size());
        assertEquals(TransactionType.DEPOSIT, gecmis.get(0).getType());

        assertThrows(AccountNotFoundException.class,
                () -> accountService.getTransactionHistory("0000000000"));
    }
}
