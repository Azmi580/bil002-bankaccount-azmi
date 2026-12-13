Feature: Para Çekme İşlemi
  Müşteri aktif hesabından bakiye ve günlük limit dahilinde para çekebilmelidir

  Scenario Outline: Geçerli miktarda para çekme
    Given çekim için <baslangic> TL bakiyeli <tur> aktif hesap mevcut
    When hesaptan <tutar> TL çekilir
    Then çekim sonrası bakiye <kalan> TL olmalı
    And çekim işlem geçmişinde WITHDRAWAL kaydı bulunmalı

    Examples:
      | tur      | baslangic | tutar  | kalan  |
      | STANDARD | 1000.0    | 400.0  | 600.0  |
      | PREMIUM  | 10000.0   | 5000.0 | 5000.0 |

  Scenario Outline: Geçersiz tutar, yetersiz bakiye veya günlük limit aşımında çekim reddedilir
    Given çekim için <baslangic> TL bakiyeli <tur> aktif hesap mevcut
    When hesaptan <tutar> TL çekilmeye çalışılır
    Then çekim işlemi reddedilmeli ve bakiye <baslangic> TL kalmalı

    Examples:
      | tur      | baslangic | tutar   |
      | STANDARD | 500.0     | 600.0   |
      | STANDARD | 10000.0   | 5000.01 |
      | STANDARD | 500.0     | 0.0     |

  @hata
  Scenario: Bakiyenin tamamı çekilebilmeli
    Given çekim için 500.0 TL bakiyeli STANDARD aktif hesap mevcut
    When hesaptan 500.0 TL çekilir
    Then çekim sonrası bakiye 0.0 TL olmalı

  @hata
  Scenario: Dondurulmuş hesaptan para çekilemez
    Given çekim için 500.0 TL bakiyeli dondurulmuş hesap mevcut
    When hesaptan 100.0 TL çekilmeye çalışılır
    Then çekim işlemi reddedilmeli ve bakiye 500.0 TL kalmalı