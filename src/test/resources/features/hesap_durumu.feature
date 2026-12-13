Feature: Hesap Durumu Geçişleri
  Hesaplar yalnızca tanımlı durum kurallarına uygun olarak dondurulmalı, çözülmeli ve kapatılmalıdır

  Scenario: Aktif hesap dondurulur ve tekrar aktifleştirilir
    Given durum testi için 250.0 TL bakiyeli aktif hesap mevcut
    When hesap dondurulur
    Then hesap durumu FROZEN olmalı
    When hesap dondurması kaldırılır
    Then hesap durumu ACTIVE olmalı

  Scenario: Bakiyesi sıfır olan aktif hesap kapatılır
    Given durum testi için 0.0 TL bakiyeli aktif hesap mevcut
    When hesap kapatılır
    Then hesap durumu CLOSED olmalı

  Scenario: Kapalı hesap tekrar açılamaz
    Given durum testi için kapalı bir hesap mevcut
    When hesap dondurması kaldırılmaya çalışılır
    Then durum geçişi reddedilmeli ve hesap durumu CLOSED kalmalı

  @hata
  Scenario: Bakiyesi olan hesap kapatılamaz
    Given durum testi için 100.0 TL bakiyeli aktif hesap mevcut
    When hesap kapatılmaya çalışılır
    Then durum geçişi reddedilmeli ve hesap durumu ACTIVE kalmalı

  @hata
  Scenario: Zaten dondurulmuş hesap tekrar dondurulamaz
    Given durum testi için 100.0 TL bakiyeli dondurulmuş hesap mevcut
    When hesap dondurulmaya çalışılır
    Then durum geçişi reddedilmeli ve hesap durumu FROZEN kalmalı