Feature: Hesaplar Arası Transfer İşlemi
  Müşteri iki aktif hesap arasında bakiye dahilinde transfer yapabilmeli, kural dışı transferler reddedilmelidir

  Scenario Outline: İki aktif hesap arasında başarılı transfer
    Given transfer için <kaynakBaslangic> TL bakiyeli kaynak ve <hedefBaslangic> TL bakiyeli hedef hesap mevcut
    When kaynak hesaptan hedef hesaba <tutar> TL transfer edilir
    Then transfer sonrası kaynak bakiye <kaynakSon> TL ve hedef bakiye <hedefSon> TL olmalı

    Examples:
      | kaynakBaslangic | hedefBaslangic | tutar | kaynakSon | hedefSon |
      | 500.0           | 100.0          | 200.0 | 300.0     | 300.0    |
      | 200.0           | 50.0           | 200.0 | 0.0       | 250.0    |

  Scenario: Yetersiz bakiye ile transfer reddedilir
    Given transfer için 100.0 TL bakiyeli kaynak ve 50.0 TL bakiyeli hedef hesap mevcut
    When kaynak hesaptan hedef hesaba 150.0 TL transfer edilmeye çalışılır
    Then transfer işlemi reddedilmeli ve kaynak bakiye 100.0 TL, hedef bakiye 50.0 TL kalmalı

  Scenario: Dondurulmuş kaynak hesaptan transfer reddedilir
    Given transfer için 500.0 TL bakiyeli kaynak ve 100.0 TL bakiyeli hedef hesap mevcut
    And transfer için kaynak hesap dondurulmuş durumda
    When kaynak hesaptan hedef hesaba 200.0 TL transfer edilmeye çalışılır
    Then transfer işlemi reddedilmeli ve kaynak bakiye 500.0 TL, hedef bakiye 100.0 TL kalmalı

  @hata
  Scenario: Dondurulmuş hedef hesaba transfer reddedilmeli
    Given transfer için 500.0 TL bakiyeli kaynak ve 100.0 TL bakiyeli hedef hesap mevcut
    And transfer için hedef hesap dondurulmuş durumda
    When kaynak hesaptan hedef hesaba 200.0 TL transfer edilmeye çalışılır
    Then transfer işlemi reddedilmeli ve kaynak bakiye 500.0 TL, hedef bakiye 100.0 TL kalmalı

  @hata
  Scenario: Aynı hesaba transfer reddedilmeli
    Given transfer için 500.0 TL bakiyeli kaynak ve 100.0 TL bakiyeli hedef hesap mevcut
    When kaynak hesaptan kendi hesabına 200.0 TL transfer edilmeye çalışılır
    Then transfer işlemi reddedilmeli ve kaynak bakiye 500.0 TL, hedef bakiye 100.0 TL kalmalı