Feature: Hesap Açma İşlemi
  Müşteri geçerli bilgilerle yeni banka hesabı açabilmeli, geçersiz bilgiler reddedilmelidir

  Scenario Outline: Geçerli bilgilerle hesap açma
    Given banka hesap açma servisi hazırdır
    When "<isim>" adına "<tur>" türünde <bakiye> TL bakiye ile hesap açılır
    Then açılan hesap ACTIVE durumunda ve bakiyesi <bakiye> TL olmalı
    And açılan hesabın numarası 10 haneli olmalı

    Examples:
      | isim        | tur      | bakiye |
      | Ali Yılmaz  | STANDARD | 1000.0 |
      | Ayşe Demir  | PREMIUM  | 5000.0 |
      | Mehmet Kaya | STANDARD | 0.0    |

  Scenario Outline: Geçersiz bilgilerle hesap açılamaz
    Given banka hesap açma servisi hazırdır
    When "<isim>" adına "<tur>" türünde <bakiye> TL bakiye ile hesap açılmaya çalışılır
    Then hesap açma işlemi reddedilmeli

    Examples:
      | isim | tur      | bakiye |
      |      | STANDARD | 100.0  |
      | Ali  | GOLD     | 100.0  |
      | Ali  | standard | 100.0  |

  @hata
  Scenario: Negatif başlangıç bakiyesi ile hesap açılamaz
    Given banka hesap açma servisi hazırdır
    When "Ali" adına "STANDARD" türünde -100.0 TL bakiye ile hesap açılmaya çalışılır
    Then hesap açma işlemi reddedilmeli