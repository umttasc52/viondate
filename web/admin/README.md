# AraçBaşı yönetim paneli

## İlk kurulum

1. Site veritabanı bağlantısı yapılandırılmış ve ana şema kurulmuş olmalı.
2. Tarayıcıdan `/admin/setup.php` adresini aç.
3. İlk yönetici adını, e-postasını ve en az 12 karakterli güçlü şifresini oluştur.
4. Başarılı işlemden sonra `setup.php` ve eski rol migration dosyası otomatik silinmeye çalışılır. Silme izni olmasa bile veritabanında yönetici bulunduğu için kurulum tekrar açılamaz.
5. `/admin/login.php` adresinden yönetici girişi yap.

## Hesap ayrımı ve güvenlik

- Yönetici hesapları `admins` tablosunda tutulur; normal kullanıcıların `users` hesaplarından tamamen ayrıdır.
- Normal kayıt ekranı yönetici hesabı oluşturamaz veya yetki yükseltemez.
- İlk yönetici oluşturulduktan sonra kurulum kilitlenir. İlave yönetici ekleme bu ilk kurulum ekranından yapılamaz.
- Her yönetim isteğinde yönetici hesabı ve aktif durumu veritabanından yeniden doğrulanır.
- CSRF koruması, parola hashleme ve güvenli oturum yenileme kullanılır.

## Mevcut özellikler

- Kullanıcı ve ilan sayaçları.
- Son 100 ilanı görüntüleme.
- İlan yayınlama ve reddetme.
- POST ile güvenli çıkış.

Kullanıcı engelleme, kategori ve şikâyet yönetimi, işlem kayıtları ve giriş denemesi sınırlaması sonraki geliştirme aşamalarıdır.
