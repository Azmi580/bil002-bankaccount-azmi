package tr.edu.sakarya.bil002.blackbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import tr.edu.sakarya.bil002.exception.InsufficientBalanceException;
import tr.edu.sakarya.bil002.exception.LimitExceededException;
import tr.edu.sakarya.bil002.model.AccountStatus;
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

    @Test
    void createAccount_bosIsim_reddedilmeli() {
        // EP (geçersiz ownerName) | R-1.1: boş veya yalnızca boşluk reddedilir
        assertThrows(IllegalArgumentException.class,
                () -> accountService.createAccount("   ", "STANDARD", 100.0));
    }

    @Test
    void createAccount_gecersizHesapTuru_reddedilmeli() {
        // EP (geçersiz accountType: küçük harf) | R-1.2: yalnızca "STANDARD" veya "PREMIUM"
        assertThrows(IllegalArgumentException.class,
                () -> accountService.createAccount("Ali", "standard", 100.0));
    }

    @Tag("hata")
    @Test
    void createAccount_negatifBaslangicBakiyesi_reddedilmeli() {
        // EP (geçersiz initialBalance) | R-1.4: negatif başlangıç bakiyesi reddedilir
        assertThrows(IllegalArgumentException.class,
                () -> accountService.createAccount("Ali", "STANDARD", -10.0));
    }

    @Test
    void createAccount_nullBaslangicBakiyesi_sifirOlmali() {
        // EP (geçerli initialBalance: null) | R-1.3, R-1.6: null ise bakiye 0.0, durum ACTIVE
        Account hesap = accountService.createAccount("Ali", "STANDARD", null);

        assertEquals(0.0, hesap.getBalance(), 0.001);
        assertEquals(AccountStatus.ACTIVE, hesap.getStatus());
    }

    @Test
    void withdraw_sifirMiktar_reddedilmeli() {
        // EP (geçersiz tutar) | R-3.2: amount <= 0 reddedilir
        Account hesap = accountService.createAccount("Ali", "STANDARD", 100.0);

        assertThrows(IllegalArgumentException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 0.0));
    }

    @Tag("hata")
    @Test
    void withdraw_dondurulmusHesap_reddedilmeli() {
        // EP (geçersiz durum) | R-3.3: FROZEN hesaptan çekim reddedilir
        Account hesap = accountService.createAccount("Ali", "STANDARD", 100.0);
        accountService.freezeAccount(hesap.getAccountNumber());

        assertThrows(InvalidAccountStateException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 50.0));
    }

    // ===================== BVA TESTLERİ — Sınır Değer Analizi =====================
    @Tag("hata")
    @Test
    void deposit_sifirTL_sinirDegeri() {
        // BVA (alt sınır, geçersiz taraf) | R-2.2: amount <= 0 reddedilir + G-4
        Account hesap = accountService.createAccount("Ali", "STANDARD", 100.0);

        assertThrows(IllegalArgumentException.class,
                () -> accountService.deposit(hesap.getAccountNumber(), 0.00));

        Account guncel = accountService.getAccount(hesap.getAccountNumber());
        assertEquals(100.0, guncel.getBalance(), 0.001);
    }

    @Test
    void deposit_birKurus_minimumGecerli() {
        // BVA (alt sınır, geçerli taraf) | R-2.2 + G-1: en küçük geçerli tutar 0,01 TL
        Account hesap = accountService.createAccount("Ali", "STANDARD", 100.0);
        Account sonuc = accountService.deposit(hesap.getAccountNumber(), 0.01);

        assertEquals(100.01, sonuc.getBalance(), 0.001);
    }

    @Test
    void deposit_standartMaksimum_10000TL() {
        // BVA (üst sınır, geçerli taraf) | R-2.4 + Bölüm 3: STANDARD'a tam 10.000,00 TL yatırılabilir
        Account hesap = accountService.createAccount("Ali", "STANDARD", 0.0);
        Account sonuc = accountService.deposit(hesap.getAccountNumber(), 10000.00);

        assertEquals(10000, sonuc.getBalance(), 0.001);
    }

    @Test
    void deposit_standartMaksimumuAsan_10001TL() {
        // BVA (üst sınır, geçersiz taraf) | R-2.4: STANDARD'a 10.000,01 TL yatırma reddedilir + G-4
        Account hesap = accountService.createAccount("Ali", "STANDARD", 0.0);

        assertThrows(LimitExceededException.class,
                () -> accountService.deposit(hesap.getAccountNumber(), 10000.01));

        Account guncel = accountService.getAccount(hesap.getAccountNumber());
        assertEquals(0.0, guncel.getBalance(), 0.001);
    }

    @Tag("hata")
    @Test
    void withdraw_tamBakiye_cekilebilmeli() {
        // BVA (bakiye sınırı, geçerli taraf) | R-3.4: bakiyenin tamamı çekilebilir. Rapor: H-02
        Account hesap = accountService.createAccount("Ali", "STANDARD", 300.0);

        Account sonuc = accountService.withdraw(hesap.getAccountNumber(), 300.0);

        assertEquals(0.0, sonuc.getBalance(), 0.001);
    }

    @Test
    void withdraw_bakiyedenFazla_reddedilmeli() {
        // BVA (bakiye sınırı, geçersiz taraf) | R-3.4: bakiyeden fazla çekim reddedilir + G-4
        Account hesap = accountService.createAccount("Ali", "STANDARD", 100.0);

        assertThrows(InsufficientBalanceException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 100.01));

        Account guncel = accountService.getAccount(hesap.getAccountNumber());
        assertEquals(100.0, guncel.getBalance(), 0.001);
    }

    @Test
    void deposit_premiumMaksimum_50000TL() {
        // BVA (PREMIUM üst sınır, geçerli) | R-2.4, Bölüm 3: tam 50.000,00 TL yatırılabilir
        Account hesap = accountService.createAccount("Ali", "PREMIUM", 0.0);
        Account sonuc = accountService.deposit(hesap.getAccountNumber(), 50000.00);

        assertEquals(50000.00, sonuc.getBalance(), 0.001);
    }

    @Test
    void deposit_premiumMaksimumuAsan_50000_01TL() {
        // BVA (PREMIUM üst sınır, geçersiz) | R-2.4, Bölüm 3: 50.000,01 TL reddedilir + G-4
        Account hesap = accountService.createAccount("Ali", "PREMIUM", 0.0);

        assertThrows(LimitExceededException.class,
                () -> accountService.deposit(hesap.getAccountNumber(), 50000.01));

        assertEquals(0.0, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }

    @Test
    void withdraw_standartGunlukLimit_5000TL_gecerli() {
        // BVA (STANDARD günlük çekim limiti, geçerli) | R-3.5, Bölüm 3: tam 5.000,00 TL çekilebilir
        Account hesap = accountService.createAccount("Ali", "STANDARD", 10000.0);
        Account sonuc = accountService.withdraw(hesap.getAccountNumber(), 5000.00);

        assertEquals(5000.00, sonuc.getBalance(), 0.001);
    }

    @Test
    void withdraw_standartGunlukLimitAsimi_reddedilmeli() {
        // BVA (STANDARD günlük çekim limiti aşımı) | R-3.5, Bölüm 3: toplam > 5.000 TL reddedilir
        Account hesap = accountService.createAccount("Ali", "STANDARD", 10000.0);
        accountService.withdraw(hesap.getAccountNumber(), 3000.00);

        assertThrows(LimitExceededException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 2000.01));

        assertEquals(7000.00, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }

    @Tag("hata")
    @Test
    void withdraw_premiumGunlukLimit_20000TL_gecerli() {
        // BVA (PREMIUM günlük çekim limiti, geçerli) | R-3.5, Bölüm 3: tam 20.000,00 TL çekilebilir
        Account hesap = accountService.createAccount("Ali", "PREMIUM", 25000.0);
        Account sonuc = accountService.withdraw(hesap.getAccountNumber(), 20000.00);

        assertEquals(5000.00, sonuc.getBalance(), 0.001);
    }

    @Test
    void withdraw_premiumGunlukLimitAsimi_reddedilmeli() {
        // BVA (PREMIUM günlük çekim limiti aşımı) | R-3.5, Bölüm 3: toplam > 20.000 TL reddedilir
        Account hesap = accountService.createAccount("Ali", "PREMIUM", 25000.0);

        assertThrows(LimitExceededException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 20000.01));

        assertEquals(25000.00, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }

    // ===================== DURUM GEÇİŞ TESTLERİ =====================

    @Test
    void hesap_aktiftenDonduruldu() {
        // Durum geçişi (ACTIVE → FROZEN) | §4.2, R-5.1, R-5.2: durum FROZEN olur, bakiye değişmez
        Account hesap = accountService.createAccount("Ali", "STANDARD", 100.0);

        Account sonuc = accountService.freezeAccount(hesap.getAccountNumber());

        assertEquals(AccountStatus.FROZEN, sonuc.getStatus());
        assertEquals(100.0, sonuc.getBalance(), 0.001);
    }

    @Test
    void hesap_donduruldutanAktife() {
        // Durum geçişi (FROZEN → ACTIVE) | §4.2, R-6.1, R-6.2: durum ACTIVE olur, bakiye değişmez

        Account hesap = accountService.createAccount("Ali", "STANDARD", 100.0);
        accountService.freezeAccount(hesap.getAccountNumber());

        Account sonuc = accountService.unfreezeAccount(hesap.getAccountNumber());

        assertEquals(AccountStatus.ACTIVE, sonuc.getStatus());
        assertEquals(100.0, sonuc.getBalance(), 0.001);
    }

    @Test
    void hesap_aktiftenKapali() {
        // Durum geçişi (ACTIVE → CLOSED) | §4.2, R-7.1, R-7.2, R-7.3: bakiye 0 iken kapanır
        Account hesap = accountService.createAccount("Ali", "STANDARD", 0.0);

        Account sonuc = accountService.closeAccount(hesap.getAccountNumber());

        assertEquals(AccountStatus.CLOSED, sonuc.getStatus());
    }

    @Test
    void hesap_kapaliHesapYenidenAcilamaz() {
        // Durum geçişi (CLOSED → ACTIVE reddedilir) | §4.2, R-7.4, R-6.1: kapalı hesap tekrar açılamaz
        Account hesap = accountService.createAccount("Ali", "STANDARD", 0.0);
        accountService.closeAccount(hesap.getAccountNumber());

        assertThrows(InvalidAccountStateException.class,
                ()-> accountService.unfreezeAccount(hesap.getAccountNumber()));
    }

    @Test
    void hesap_dondurulmusHesapKapatma_bakiyeSifirsa() {
        // Durum geçişi (FROZEN → CLOSED) | §4.2, R-7.1, R-7.2: bakiye 0 iken dondurulmuş hesap kapanır
        Account hesap = accountService.createAccount("Ali", "STANDARD", 0.0);
        accountService.freezeAccount(hesap.getAccountNumber());

        Account sonuc = accountService.closeAccount(hesap.getAccountNumber());

        assertEquals(AccountStatus.CLOSED, sonuc.getStatus());
    }

    @Test
    void hesap_aktifHesapCozulemez() {
        // Durum geçişi (ACTIVE → unfreezeAccount reddedilir) | §4.2, R-6.1, G-4
        Account hesap = accountService.createAccount("Ali", "STANDARD", 100.0);

        assertThrows(InvalidAccountStateException.class,
                () -> accountService.unfreezeAccount(hesap.getAccountNumber()));

        Account guncel = accountService.getAccount(hesap.getAccountNumber());
        assertEquals(AccountStatus.ACTIVE, guncel.getStatus());
        assertEquals(100.0, guncel.getBalance(), 0.001);
    }

    @Tag("hata")
    @Test
    void hesap_aktifHesapBakiyeliKapatilamaz() {
        // Durum geçişi (ACTIVE, bakiye != 0 → closeAccount reddedilir) | §4.2, R-7.2, G-4
        Account hesap = accountService.createAccount("Ali", "STANDARD", 100.0);

        assertThrows(InvalidAccountStateException.class,
                () -> accountService.closeAccount(hesap.getAccountNumber()));

        Account guncel = accountService.getAccount(hesap.getAccountNumber());
        assertEquals(AccountStatus.ACTIVE, guncel.getStatus());
        assertEquals(100.0, guncel.getBalance(), 0.001);
    }

    @Tag("hata")
    @Test
    void hesap_dondurulmusHesapTekrarDondurulemez() {
        // Durum geçişi (FROZEN → freezeAccount reddedilir) | §4.2, R-5.1, G-4
        Account hesap = accountService.createAccount("Ali", "STANDARD", 100.0);
        accountService.freezeAccount(hesap.getAccountNumber());

        assertThrows(InvalidAccountStateException.class,
                () -> accountService.freezeAccount(hesap.getAccountNumber()));

        Account guncel = accountService.getAccount(hesap.getAccountNumber());
        assertEquals(AccountStatus.FROZEN, guncel.getStatus());
        assertEquals(100.0, guncel.getBalance(), 0.001);
    }

    @Tag("hata")
    @Test
    void hesap_dondurulmusHesapBakiyeliKapatilamaz() {
        // Durum geçişi (FROZEN, bakiye != 0 → closeAccount reddedilir) | §4.2, R-7.2, G-4
        Account hesap = accountService.createAccount("Ali", "STANDARD", 100.0);
        accountService.freezeAccount(hesap.getAccountNumber());

        assertThrows(InvalidAccountStateException.class,
                () -> accountService.closeAccount(hesap.getAccountNumber()));

        Account guncel = accountService.getAccount(hesap.getAccountNumber());
        assertEquals(AccountStatus.FROZEN, guncel.getStatus());
        assertEquals(100.0, guncel.getBalance(), 0.001);
    }

    @Test
    void hesap_kapaliHesapDondurulamaz() {
        // Durum geçişi (CLOSED → freezeAccount reddedilir) | §4.2, R-5.1, R-7.4, G-4
        Account hesap = accountService.createAccount("Ali", "STANDARD", 0.0);
        accountService.closeAccount(hesap.getAccountNumber());

        assertThrows(InvalidAccountStateException.class,
                () -> accountService.freezeAccount(hesap.getAccountNumber()));

        Account guncel = accountService.getAccount(hesap.getAccountNumber());
        assertEquals(AccountStatus.CLOSED, guncel.getStatus());
    }

    @Test
    void hesap_kapaliHesapTekrarKapatilamaz() {
        // Durum geçişi (CLOSED → closeAccount reddedilir) | §4.2, R-7.1, R-7.4, G-4
        Account hesap = accountService.createAccount("Ali", "STANDARD", 0.0);
        accountService.closeAccount(hesap.getAccountNumber());

        assertThrows(InvalidAccountStateException.class,
                () -> accountService.closeAccount(hesap.getAccountNumber()));

        Account guncel = accountService.getAccount(hesap.getAccountNumber());
        assertEquals(AccountStatus.CLOSED, guncel.getStatus());
    }

    // ===================== KARAR TABLOSU — Transfer kuralları =====================

    @Test
    void transfer_ikisiDeAktif_basarili() {
        // Karar tablosu (K1: ikisi de ACTIVE) | R-4.6, R-4.7: kaynaktan düşer, hedefe eklenir
        Account kaynak = accountService.createAccount("Ali", "STANDARD", 500.0);
        Account hedef = accountService.createAccount("Ayse", "STANDARD", 100.0);

        accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 200.0);

        assertEquals(300.0, accountService.getAccount(kaynak.getAccountNumber()).getBalance(), 0.001);
        assertEquals(300.0, accountService.getAccount(hedef.getAccountNumber()).getBalance(), 0.001);
    }

    @Test
    void transfer_kaynakDondurulmus_reddedilmeli() {
        // Karar tablosu (kaynak FROZEN) | R-4.3 + G-4: transfer reddedilir, bakiyeler değişmez
        Account kaynak = accountService.createAccount("Ali", "STANDARD", 500.0);
        Account hedef = accountService.createAccount("Ayse", "STANDARD", 100.0);
        accountService.freezeAccount(kaynak.getAccountNumber());

        assertThrows(InvalidAccountStateException.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 200.0));

        assertEquals(500.0, accountService.getAccount(kaynak.getAccountNumber()).getBalance(), 0.001);
        assertEquals(100.0, accountService.getAccount(hedef.getAccountNumber()).getBalance(), 0.001);
    }
    @Tag("hata")
    @Test
    void transfer_hedefDondurulmus_reddedilmeli() {
        // Karar tablosu (hedef FROZEN) | R-4.3 + G-4: transfer reddedilir, bakiyeler değişmez
        Account kaynak = accountService.createAccount("Ali", "STANDARD", 500.0);
        Account hedef = accountService.createAccount("Ayse", "STANDARD", 100.0);
        accountService.freezeAccount(hedef.getAccountNumber());

        assertThrows(InvalidAccountStateException.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 200.0));

        assertEquals(500.0, accountService.getAccount(kaynak.getAccountNumber()).getBalance(), 0.001);
        assertEquals(100.0, accountService.getAccount(hedef.getAccountNumber()).getBalance(), 0.001);
    }
    @Tag("hata")
    @Test
    void transfer_ayniHesap_reddedilmeli() {
        // Karar tablosu (aynı hesap) | R-4.4: fromAccount == toAccount reddedilir + G-4
        Account hesap = accountService.createAccount("Ali", "STANDARD", 500.0);

        assertThrows(IllegalArgumentException.class,
                () -> accountService.transfer(hesap.getAccountNumber(), hesap.getAccountNumber(), 200.0));

        assertEquals(500.0, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }

    @Test
    void transfer_yetersizBakiye_reddedilmeli() {
        // Karar tablosu (bakiye yetersiz) | R-4.5, G-4, G-5: reddedilir, iki bakiye de değişmez
        Account kaynak = accountService.createAccount("Ali", "STANDARD", 100.0);
        Account hedef = accountService.createAccount("Ayse", "STANDARD", 50.0);

        assertThrows(InsufficientBalanceException.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 150.0));

        assertEquals(100.0, accountService.getAccount(kaynak.getAccountNumber()).getBalance(), 0.001);
        assertEquals(50.0, accountService.getAccount(hedef.getAccountNumber()).getBalance(), 0.001);
    }

    @Test
    void transfer_tamBakiye_basariliOlmali() {
        // Karar tablosu (tam bakiye yeterliliği) | R-4.5, R-4.6: bakiyenin tamamı transfer edilebilir
        Account kaynak = accountService.createAccount("Ali", "STANDARD", 200.0);
        Account hedef = accountService.createAccount("Ayse", "STANDARD", 50.0);

        accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 200.0);

        assertEquals(0.0, accountService.getAccount(kaynak.getAccountNumber()).getBalance(), 0.001);
        assertEquals(250.0, accountService.getAccount(hedef.getAccountNumber()).getBalance(), 0.001);
    }
    @Tag("hata")
    @Test
    void transfer_hedefKapali_reddedilmeli() {
        // Karar tablosu (hedef CLOSED) | R-4.3, G-4: kapalı hesaba transfer reddedilir
        Account kaynak = accountService.createAccount("Ali", "STANDARD", 500.0);
        Account hedef = accountService.createAccount("Ayse", "STANDARD", 0.0);
        accountService.closeAccount(hedef.getAccountNumber());

        assertThrows(InvalidAccountStateException.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 100.0));

        assertEquals(500.0, accountService.getAccount(kaynak.getAccountNumber()).getBalance(), 0.001);
        assertEquals(0.0, accountService.getAccount(hedef.getAccountNumber()).getBalance(), 0.001);
    }
}
