# Viondate web dağıtımı ve yönetici erişimi

- PHP 8.1+ (öneri 8.2/8.3), PDO MySQL ve mbstring etkin olmalı.
- cPanel MySQL Databases bölümünden veritabanı ve ayrı DB kullanıcısı oluşturun.
- phpMyAdmin üzerinden `database/schema.sql` dosyasını içe aktarın.
- `app/config/config.example.php` dosyasını sunucuda `app/config/local.php` adıyla kopyalayın; DB bilgilerini girin. `local.php` GitHub'a gönderilmemelidir. İzinleri mümkünse 640 yapın.
- Yönetici hesabı kurulumunu tamamlamadan `web/admin/setup.php` dosyasını kaldırmayın. İlk yönetici oluşturulduktan sonra bu dosya repodan ve sunucudan silinmelidir. Bu dosya artık repoda bulunmuyor; yeni kurulumlarda ilk yönetici hesabı veritabanına güvenli/manuel bir kurulum prosedürüyle eklenmelidir.
- `/admin/login.php` üzerinden giriş yapın.

## Güvenlik ve dağıtım
HTTPS, HttpOnly/SameSite oturum çerezleri, oturum kimliği yenileme, CSRF doğrulaması, PDO prepared statements, parola hash'i, IP ve hesap kimliğine göre başarısız giriş sınırı, denetim kaydı ve yönetim yanıtlarında no-store önbellek politikası uygulanır. Çıkış yalnızca CSRF doğrulamalı POST isteğiyle yapılır.

GitHub Actions dağıtımından önce tüm PHP dosyaları PHP 8.2 ile sözdizimi kontrolünden geçirilir. FTP dağıtımında yalnızca `web/` klasörü gönderilir. Canlıya almadan önce veritabanı ve dosya yedeği alın, staging ortamında giriş/çıkış ve mobil görünümü test edin.

## Henüz tamamlanmayan işler
Kullanıcı ve şikâyet ekranları salt okunur listeleme yapar. Moderasyon aksiyonları, MFA/TOTP ve ayrıntılı yönetici rol/izin yönetimi sonraki geliştirme aşamasıdır.
