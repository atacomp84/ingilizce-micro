# İngilizce Mikro — çalışma notları (Claude Code için)

- **Ne:** Ana ekran widget'ından çalışılan İngilizce kalıp kartları (Android). Aralıklı tekrar, isteğe bağlı sessiz bildirimler, sesli okuma. İnternet gerekmez, veriler telefonda kalır. Kullanım ayrıntıları `README.md`'de.
- **Teknik:** Kotlin, Jetpack Compose, WorkManager, Android TTS. Paket `com.ingilizce.mikro`, minSdk 26, compile/target 35.
- **Yapı:** `app/src/main/java/com/ingilizce/mikro/` altında `data/` (`PhraseRepository`, `SrsStore`, `AppSettings`), `notify/`, `speech/`, `ui/` (Compose ekranları), `widget/` (`LearnWidget`). İçerik: `app/src/main/assets/phrases.json` ve `patterns.json`.
- **Tema:** `ui/Theme.kt` içinde `Accents` paleti ve `ThemeState` (mod + vurgu rengi); ayarlar `AppSettings`'te `themeMode`/`accent`. Yeni renk eklerken `Accents`'e satır ekle, widget'ın Renkli görünümü için `res/drawable/widget_bg_aN.xml` ve `LearnWidget.ACCENT_BG/ACCENT_TEXT` listelerine de ekle.
- **Yeni kalıp:** `phrases.json`'a aynı biçimde satır ekle; `id` benzersiz olmalı, `level` 1 kolay, 2 orta, 3 zor.
- **Veri:** SharedPreferences (`app`, `settings`, `widget`); kullanıcının eklediği kalıplar uygulamanın `filesDir` klasöründe.
- **Derleme ve yayın:** Her push'ta GitHub Actions'taki "APK oluştur" çalışır. `main`'de `latest` sürümünü silip yeniden oluşturur; README'deki indirme bağlantısı buna bakar. `versionCode` = `GITHUB_RUN_NUMBER`, `versionName` = `1.<numara>`. Yani **her push yeni bir sürüm yayınlar**; yalnızca belge değişen commit'lerde mesaja `[skip ci]` ekle.
- **İmza:** `app/app-signing.keystore` depoda ve tüm derlemeler onunla imzalanır. Değiştirme: anahtar değişirse yeni APK telefondaki kurulumun üzerine güncellenemez.
- **Yerel derleme:** `./gradlew assembleDebug` (JDK 17). Çıktı `app/build/outputs/apk/debug/app-debug.apk`.
- **Dil:** Kullanıcıyla Türkçe konuş; arayüz Türkçe.
