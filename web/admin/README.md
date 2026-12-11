# AraçBaşı yönetim paneli

## Kurulum

1. `../database/admin-migration.sql` dosyasını phpMyAdmin üzerinden `sev1d0store_aracbasi` veritabanında bir kez çalıştır.
2. Normal kayıt sayfasından kendi yönetici hesabını oluştur.
3. phpMyAdmin SQL ekranında yalnızca kendi e-posta adresini kullanarak hesabını yönetici yap:

```sql
UPDATE users
SET role = 'admin'
WHERE email = 'SENIN_EPOSTA_ADRESIN'
LIMIT 1;
```

4. `/admin/login.php` adresinden aynı e-posta ve şifreyle giriş yap.

## Özellikler

- Yönetici rolü veritabanından doğrulanır; normal kullanıcılar panele giremez.
- Kullanıcı ve ilan sayaçları.
- Son 100 ilanı görüntüleme.
- İlan yayınlama ve reddetme.
- CSRF korumalı yönetim işlemleri ve POST ile güvenli çıkış.

İlk sürümde kullanıcı engelleme, kategori yönetimi, şikâyet yönetimi ve işlem kayıtları henüz bulunmaz. Canlı kullanıma açmadan önce bu modüller ve giriş denemesi sınırlaması eklenmelidir.
