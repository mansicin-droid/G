# Yusuf & Saliha - 3D Macera Dünyası

Yusuf ve Saliha için hazırlanmış, yüklenen fotoğraflardan oluşturulan 3 boyutlu avatarlara sahip Mario tarzı 3D Android platform oyunu.

## Özellikler
- Tek uygulama içinde **Yusuf** ve **Saliha** arasında anlık avatar değişimi
- Fotoğraflardan 3D kabartmalı yüz dokusu, saç ve kıyafet modellemeleri
- OpenGL ES 2.0 tabanlı 3D platform dünyası, `?` blokları, altınlar, borular, düşmanlar ve kale bayrağı
- Çoklu dokunmatik hareket + zıplama kontrolleri, ses efektleri ve yerel skor/bölüm kaydı

## GitHub Actions Kurulum Bilgileri

Projedeki `.github/workflows/android-build.yml` iş akışı her `push`, `pull_request` veya manuel tetiklemede otomatik olarak çalışır:

1. **Otomatik Test ve Debug APK:**
   - Ek bir ayar gerekmeden `debug.keystore` anahtarını hazırlar (yoksa otomatik oluşturur), birim testlerini (`GameSimulationTest`) çalıştırır ve `yusuf-saliha-debug-apk` dosyasını üretir.
   - Oluşan APK'yı GitHub **Actions > ilgili çalışma > Artifacts** bölümünden indirebilirsiniz.

2. **İmzalı Release APK (İsteğe Bağlı Gizli Anahtarlar):**
   GitHub deposunda **Settings > Secrets and variables > Actions** altına aşağıdaki gizli anahtarları (Repository Secrets) eklerseniz imzalı `Release APK` da otomatik üretilir:
   - `KEYSTORE_BASE64`: `.jks` imza dosyanızın Base64 metni (`base64 -w 0 my-upload-key.jks`)
   - `STORE_PASSWORD`: Keystore şifresi
   - `KEY_PASSWORD`: `upload` alias anahtar şifresi
