# Viondate ilk kurulum
- PHP 8.1+ (öneri 8.2/8.3), PDO MySQL ve mbstring etkin olmalı.
- cPanel MySQL Databases bölümünden boş veritabanı ve ayrı DB kullanıcısı oluşturun.
- phpMyAdmin üzerinden database/schema.sql dosyasını içe aktarın.
- app/config/config.example.php dosyasını sunucuda app/config/local.php adıyla kopyalayın; DB bilgilerini girin. local.php GitHub'a gönderilmemelidir. İzinleri mümkünse 640 yapın.
- HTTPS etkinleştikten sonra /admin/setup.php adresini açıp ilk yönetici hesabını oluşturun.
- Kayıt sonrası endpoint veritabanında kilitlenir ve dosya kendini silmeyi dener. FTP dağıtımı sonraki pushlarda dosyayı yeniden gönderebileceğinden, ilk kurulumdan sonra main dalından web/admin/setup.php dosyasını silen commit gönderin.
- /admin/login.php üzerinden giriş yapın.
Güvenlik: HTTPS yönlendirmesi, HttpOnly/SameSite=Strict oturum, session ID yenileme, CSRF, PDO prepared statements, password_hash/password_verify, IP ve hesap kimliği bazlı başarısız giriş limiti, CSRF korumalı POST çıkış ve yönetim yanıtlarında no-store önbellek politikası ve audit log uygulanmıştır. İlk sürümde kullanıcı/şikâyet ekranları yalnızca listeleme yapar; ceza uygulama, MFA/TOTP ve ayrıntılı rol yönetimi sonraki aşamadadır. Canlı öncesi staging testi ve yedek alın.
