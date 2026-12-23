# İngilizce Mikro

Ana ekran **widget'ından** çalışılan İngilizce kalıp kartları. Telefonu her açtığında bir kalıp görürsün,
tek dokunuşla cevabı açar, "Bildim / Bilemedim" dersin. İstersen gün içi sessiz bildirimler de açılabilir (varsayılan kapalı).

**APK (telefondan indir):** https://github.com/atacomp84/ingilizce-micro/releases/latest/download/ingilizce-mikro.apk

## Widget
Uygulamadaki **"Widget'ı ekle"** düğmesine bas ya da ana ekranda boş yere basılı tut → Widget'lar → İngilizce Mikro.
- Soru: "İngilizcesi ne? – Son kısmı kaçırdım." → `Cevabı göster`
- Cevap: I missed the last part. · 🗣 okunuş · 🔊 → `✗ Bilemedim` / `✓ Bildim` → sıradaki kalıp
- Dokunulmayan kart ~1 saatte bir kendiliğinden değişir.

## Bildirimler (isteğe bağlı)
1. Aktif saatlerin içinde (varsayılan 09:00–22:00) belirlediğin sayıda kart gelir (varsayılan günde 8).
2. Bildirim: **"İngilizcesi ne? – Son kısmı kaçırdım."** → `Cevabı göster`
3. Cevap: **I missed the last part.** · 🗣 ay mist dı last part → `✓ Bildim` / `✗ Bilemedim` / `🔊 Dinle`
4. Aralıklı tekrar: bildiğin kalıp 4 saat → 1 → 3 → 7 → 21 gün sonra tekrar gelir; bilemediğin 10 dakika sonra.

İşini bölmemesi için: Rahatsız Etmeyin/Odak modu açıkken kart gelmez, kartlar ses/titreşim yapmaz,
yeni kart eskisinin yerine geçer, Ayarlar'da **"Bugün sustur"** düğmesi var.

## Tema ve renk
**Ayarlar › Uygulama teması** bölümünden mod (Sistem / Açık / Koyu) ve 6 renkten biri (Mavi-mor, Yeşil, Turuncu, Pembe, Turkuaz, Kırmızı) seçilir.
Seçim anında uygulanır; widget'ın **Renkli** görünümü de seçilen rengi takip eder.

## Yeni kalıp eklemek
`app/src/main/assets/phrases.json` dosyasına aynı formatta satır ekle (`id` benzersiz olmalı):

```json
{"id": "u14", "english": "Can you give me an example?", "turkish": "Bir örnek verebilir misiniz?",
 "category": "Anlamadığında", "level": 1, "pronunciation": "ken yu giv mi ın igzampıl?"}
```

`level`: 1 = kolay, 2 = orta, 3 = zor. Yeni kalıplar kolaydan zora doğru, her seferinde farklı bir konudan
rastgele seçilerek sorulur; arada bir üst seviyeden de kart gelir. Bilemediğin kart 10 dakika dolmadan tekrar gelmez.

## APK oluşturma
**Yol A – GitHub (bilgisayara bir şey kurmadan):**
1. github.com'da yeni bir depo aç, bu klasörün içeriğini yükle.
2. *Actions* sekmesinde "APK oluştur" otomatik çalışır (~5 dk).
3. Bitince çalıştırmanın altındaki **ingilizce-mikro-apk** dosyasını indir, zip'ten çıkan `.apk`'yı telefona at ve kur
   (telefonda "bilinmeyen kaynaklardan yükleme" iznini vermen gerekir).

**Yol B – Android Studio:** klasörü *Open* ile aç → *Build › Build APK(s)*.
Çıktı: `app/build/outputs/apk/debug/app-debug.apk`

## Teknik
Kotlin · Jetpack Compose · WorkManager (15 dk'da bir kontrol) · Android TTS · internet gerekmez, veriler telefonda kalır.
Min. Android 8.0.
