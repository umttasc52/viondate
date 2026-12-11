# PHP ortak parçaları

Bu klasör birden fazla sayfanın kullandığı PHP kodlarını içerir.

- `auth.php`: oturumu başlatır; PDO erişimi, CSRF, kullanıcı oturumu ve CSS sürümünü yönetir.
- `bottom-nav.php`: herkese açık sayfalarda kullanılan alt navigasyon HTML'ini üretir.

Kurallar:
- Sayfa dosyaları `require_once __DIR__ . '/includes/auth.php'` ile kimlik doğrulama yardımcılarını yükler.
- Tekrarlanan HTML parçaları burada ayrı include dosyaları olarak tutulur.
- İş mantığı, görünüm kodu ve yapılandırma birbirine karıştırılmaz.
- Kullanıcı girdileri HTML çıktısına yazılırken `htmlspecialchars(..., ENT_QUOTES, 'UTF-8')` ile kaçışlanır.
- Kimlik doğrulama ve CSRF kontrolleri tarayıcı tarafına bırakılmaz.
