# Yusuf & Saliha - 3D Macera & Boks Dünyası

Yusuf ve Saliha için hazırlanmış, galeriden otomatik yüz kırpma özellikli, kostümlü ve aynı ağ üzerinden 3D boks destekli Android oyunu.

## Özellikler
- Tek uygulama içinde **Yusuf** ve **Saliha** arasında anlık avatar değişimi ve galeriden otomatik yüz kırpma
- 4 farklı 3D kostüm: **Kendi Kıyafeti**, **Labubu**, **Örümcek** ve **Demir Zırh**
- OpenGL ES 2.0 tabanlı 3D platform dünyası ve aynı Wi-Fi ağında 1v1 **3D Boks Arenası**
- **Otomatik Güncelleme Sistemi:** AI Studio'dan GitHub'a gönderilen her değişiklik otomatik sürüm numarasıyla derlenip yayınlanır ve uygulama içinden kontrol edilip indirilebilir

## Otomatik Güncelleme & GitHub Actions Kurulumu

Projedeki `.github/workflows/android-build.yml` iş akışı her `push` veya manuel tetiklemede otomatik olarak çalışır:

1. **Otomatik Sürüm & Yayın (GitHub Releases):**
   - Her güncellemede sürüm numarasını (`1.0.<run_number>`) otomatik artırır, tüm testleri çalıştırır ve hem Debug APK hem de (imza anahtarları tanımlıysa) imzalı Release APK üretir.
   - Üretilen APK'yı GitHub **Releases** bölümüne `latest` etiketiyle yayınlar; uygulama açılışta veya sağ üstteki güncelleme butonuna basıldığında bu sürümü algılar.
   - GitHub Actions ile üretilen APK depo adresini otomatik bilir; yerelden yüklenen APK'larda ise güncelleme penceresine `kullanici/depo` bilgisini bir kez yazmanız yeterlidir.

2. **İmzalı Release APK (İsteğe Bağlı Gizli Anahtarlar):**
   GitHub deposunda **Settings > Secrets and variables > Actions** altına aşağıdaki gizli anahtarları (Repository Secrets) eklerseniz imzalı `Release APK` da otomatik üretilir:
   - `KEYSTORE_BASE64`: `.jks` imza dosyanızın Base64 metni (`base64 -w 0 my-upload-key.jks`)
   - `STORE_PASSWORD`: Keystore şifresi
   - `KEY_PASSWORD`: `upload` alias anahtar şifresi
