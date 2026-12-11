# AracBasi Web

Bu klasör FTP ile cPanel web köküne yayınlanacak tek klasördür.

- `index.php` — herkese açık web sitesi
- `admin/` — yönetim paneli alanı (şimdilik kapalı/placeholder)
- `api/` — PHP API uç noktaları
- `database/` — MySQL şeması ve veritabanı notları
- `assets/` — CSS, JS ve görseller

FTP workflow'u yalnızca bu klasörün içeriğini `FTP_SERVER_DIR` secret'ında belirtilen sunucu klasörüne gönderir. `FTP_SERVER_DIR` web sitesinin hedef kökü olmalıdır. İlk canlı dağıtımdan önce bu yolu doğrula.

Admin paneline kimlik doğrulama ve sunucu tarafı yetkilendirme eklenmeden gerçek yönetim işlevleri konulmayacaktır.
