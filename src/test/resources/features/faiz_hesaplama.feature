Feature: Aylık Faiz Hesaplama
  Yalnızca aktif hesaplara hesap türüne göre aylık faiz uygulanmalı ve kuruşa yuvarlanmalıdır

  Scenario: Tam bölünebilen bakiyeye aylık faiz doğru uygulanır
    Given faiz için 12000.0 TL bakiyeli STANDARD aktif hesap mevcut
    When hesaba aylık faiz uygulanır
    Then faiz sonrası bakiye 12030.0 TL olmalı

  Scenario: Sıfır bakiyeli hesaba faiz uygulanınca bakiye değişmez
    Given faiz için 0.0 TL bakiyeli STANDARD aktif hesap mevcut
    When hesaba aylık faiz uygulanır
    Then faiz sonrası bakiye 0.0 TL olmalı

  Scenario: Dondurulmuş hesaba faiz uygulanamaz
    Given faiz için 1000.0 TL bakiyeli dondurulmuş hesap mevcut
    When hesaba aylık faiz uygulanmaya çalışılır
    Then faiz işlemi reddedilmeli

  Scenario: Kapalı hesaba faiz uygulanamaz
    Given faiz için kapalı bir hesap mevcut
    When hesaba aylık faiz uygulanmaya çalışılır
    Then faiz işlemi reddedilmeli

  @hata
  Scenario Outline: Kuruşlu aylık faiz kuruşa yuvarlanarak eklenmeli
    Given faiz için <bakiye> TL bakiyeli <tur> aktif hesap mevcut
    When hesaba aylık faiz uygulanır
    Then faiz sonrası bakiye <beklenen> TL olmalı

    Examples:
      | tur      | bakiye | beklenen |
      | STANDARD | 1000.0 | 1002.50  |
      | PREMIUM  | 1000.0 | 1004.17  |