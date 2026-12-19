# AOD Saat

Samsung AOD'sine benzeyen, ROM/root gerektirmeyen küçük bir Android uygulaması.
Siyah zeminde büyük saat, tarih, pil yüzdesi, bildirim ikonları ve çok kısık duvar kağıdı.
Ekran yanmasını önlemek için içerik dakikada bir birkaç piksel kayar.

## APK'yı üretmek (bilgisayarda hiçbir şey kurmadan)
1. github.com'da ücretsiz hesap aç, "New repository" ile boş bir depo oluştur.
2. Bu klasörün içindekileri (app, .github, build.gradle.kts, settings.gradle.kts, gradle.properties...) depoya yükle.
   `.github` klasörü gizli olabilir; yüklenmezse depoda "Add file > Create new file" ile
   `.github/workflows/build.yml` yolunu yazıp dosyanın içeriğini yapıştır.
3. Depoda "Actions" sekmesine gir, "Build APK" çalışırken bekle (3-6 dk).
4. Bitince çalışmanın içindeki "AodSaat-apk" dosyasını indir, zip'ten çıkar -> app-debug.apk.

Alternatif: Android Studio ile klasörü açıp Build > Build APK.

## Telefona kurmak
- Kablo + ADB: `adb install -r app-debug.apk`
- Samsung "Otomatik Engelleyici" (Auto Blocker) açıksa kurulumu engeller, geçici kapat.

## Kurulumdan sonra
1. Uygulamayı aç, "Şimdi dene" ile görünümü kontrol et (dokununca kapanır).
2. "Bildirim erişimi" gri/kapalıysa: "Uygulama bilgisi" > sağ üst ⋮ > "Kısıtlı ayarlara izin ver", sonra tekrar dene.
3. "Üstte gösterme izni", "Pil kısıtlamasını kaldır" ve "Tam ekran bildirim izni"ni ver.
4. "Ekran kapanınca AOD'yi aç" anahtarını aç (deneysel).
5. Otomatik açılmazsa: hızlı ayarlara "AOD" karosunu ekle veya Ayarlar > Ekran > Ekran koruyucu'dan "AOD Saat"i seç.

Font: Nunito (SIL Open Font License, app/src/main/assets/fonts/OFL.txt).
