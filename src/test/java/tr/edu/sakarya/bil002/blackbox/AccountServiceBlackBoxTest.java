package tr.edu.sakarya.bil002.blackbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import tr.edu.sakarya.bil002.service.AccountService;


import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.model.Account;

/**
 * Kara kutu testleri: yalnızca docs/GEREKSINIMLER.md belgesine bakarak yazılmalıdır.
 * Kaynak kodu okumadan, girdi/çıktı davranışını test edin.
 */
@ExtendWith(SpringExtension.class)
@SpringBootTest
class AccountServiceBlackBoxTest {

    @Autowired
    private AccountService accountService;

    // ===================== EP TESTLERİ — Denklik Sınıfı Bölümleme =====================

    @Test
    void deposit_gecerliMiktar_basarili() {
        // EP (geçerli bölüm) | R-2.5: yeni bakiye = eski bakiye + amount
        Account hesap = accountService.createAccount("Ali", "STANDARD", 100.0);
        Account sonuc = accountService.deposit(hesap.getAccountNumber(), 500.0);
        assertEquals(600.0, sonuc.getBalance(), 0.001);
    }
    @Tag("hata")
    @Test
    void deposit_sifirMiktar_reddedilmeli() {
        // EP (geçersiz bölüm: sıfır) | R-2.2: amount <= 0 reddedilir. Rapor: H-01
        Account hesap = accountService.createAccount("Ali", "STANDARD", 100.0);

        assertThrows(IllegalArgumentException.class,
                () -> accountService.deposit(hesap.getAccountNumber(), 0.0));
    }

    @Test
    void deposit_negatifMiktar_reddedilmeli() {
        // EP (geçersiz bölüm: negatif) | R-2.2: amount <= 0 reddedilir
        Account hesap = accountService.createAccount("Ali", "STANDARD", 100.0);

        assertThrows(IllegalArgumentException.class,
                () -> accountService.deposit(hesap.getAccountNumber(), -100.0));
    }

    @Test
    void deposit_dondurulmusHesap_reddedilmeli() {
        // EP (geçersiz bölüm: FROZEN hesap) | R-2.3: FROZEN hesaba yatırma reddedilir
        Account hesap = accountService.createAccount("Ali", "STANDARD", 100.0);
        accountService.freezeAccount(hesap.getAccountNumber());

        assertThrows(InvalidAccountStateException.class,
                ()-> accountService.deposit(hesap.getAccountNumber(), 100.0));
    }

    @Test
    void deposit_kapaliHesap_reddedilmeli() {
        // EP (geçersiz bölüm: CLOSED hesap) | R-2.3: CLOSED hesaba yatırma reddedilir
        Account hesap = accountService.createAccount("Ali", "STANDARD", 0.0);
        accountService.closeAccount(hesap.getAccountNumber());

        assertThrows(InvalidAccountStateException.class,
                () -> accountService.deposit(hesap.getAccountNumber(), 100.0));
    }

    // ===================== BVA TESTLERİ — Sınır Değer Analizi =====================

    @Test
    void deposit_sifirTL_sinirDegeri() {
        // TODO
    }

    @Test
    void deposit_birKurus_minimumGecerli() {
        // TODO
    }

    @Test
    void deposit_standartMaksimum_10000TL() {
        // TODO
    }

    @Test
    void deposit_standartMaksimumuAsan_10001TL() {
        // TODO
    }

    @Test
    void withdraw_tamBakiye_cekilebilmeli() {
        // TODO
    }

    @Test
    void withdraw_bakiyedenFazla_reddedilmeli() {
        // TODO
    }

    // ===================== DURUM GEÇİŞ TESTLERİ =====================

    @Test
    void hesap_aktiftenDonduruldu() {
        // TODO
    }

    @Test
    void hesap_donduruldutanAktife() {
        // TODO
    }

    @Test
    void hesap_aktiftenKapali() {
        // TODO
    }

    @Test
    void hesap_kapaliHesapYenidenAcilamaz() {
        // TODO
    }

    @Test
    void hesap_dondurulmusHesapKapatma_bakiyeSifirsa() {
        // TODO
    }

    // ===================== KARAR TABLOSU — Transfer kuralları =====================

    @Test
    void transfer_ikisiDeAktif_basarili() {
        // TODO
    }

    @Test
    void transfer_kaynakDondurulmus_reddedilmeli() {
        // TODO
    }

    @Test
    void transfer_hedefDondurulmus_reddedilmeli() {
        // TODO
    }

    @Test
    void transfer_ayniHesap_reddedilmeli() {
        // TODO
    }
}
