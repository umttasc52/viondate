# AraçBaşı Web

Bu klasör FTP ile cPanel web köküne yayınlanacak tek klasördür.

- `index.php` — herkese açık web sitesi (`/`)
- `admin/` — yönetim paneli (`/admin`, `/admin/login`)
- `api/` — PHP API uç noktaları (ör. `/api/health`)
- `database/` — MySQL şeması ve veritabanı notları
- `assets/` — CSS, JS ve görseller

Apache mod_rewrite ile PHP sayfaları `.php` uzantısı olmadan yayınlanır. Yeni PHP sayfaları da otomatik olarak `/sayfa-adi` biçiminde açılır; bağlantılarda ve yönlendirmelerde `.php` kullanılmaz. Eski GET/HEAD `.php` adresleri temiz URL'ye yönlendirilir.\n\nFTP workflow'u yalnızca bu klasörün içeriğini `FTP_SERVER_DIR` secret'ında belirtilen sunucu klasörüne gönderir. `FTP_SERVER_DIR` web sitesinin hedef kökü olmalıdır. İlk canlı dağıtımdan önce bu yolu doğrula.

Admin paneline kimlik doğrulama ve sunucu tarafı yetkilendirme eklenmeden gerçek yönetim işlevleri konulmayacaktır.
