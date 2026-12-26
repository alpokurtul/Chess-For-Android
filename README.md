# Chess-For-Android

Rakibinle oynadığın satranç maçını takip eden, rakibin hamlelerini tahmin eden ve sana en iyi hamleyi gösteren hafif bir Android uygulaması.

Maçı kendi tahtanda ya da başka bir uygulamada oynuyorsun. Hamleleri bu uygulamaya giriyorsun; uygulama da sana ne oynayacağını söylüyor.

## Nasıl kullanılır

- **Sıra sendeyse:** En iyi hamle büyük harflerle gösterilir ve tahtada ok ile işaretlenir. Öneri, rakibin en iyi cevabını hesaba katar. Hamleni yaptıktan sonra rakibin muhtemel cevapları altta listelenir.
- **Sıra rakipteyse:** Rakibin en olası hamleleri yüzdeleriyle gösterilir. Rakip gerçekte ne oynadıysa tahtada o taşa, sonra hedef kareye dokun. Dilersen tahmin kutusuna dokunarak doğrudan oynatabilirsin.
- **Öneriyi oyna:** Sıra sendeyken önerilen hamleyi tahtaya işler.
- **Geri al:** Son hamleyi siler.
- **Rengim:** Hangi renkle oynadığını değiştirir. Tahta buna göre döner.
- Piyon son sıraya ulaşınca terfi taşını (vezir, kale, fil, at) seçersin.

## APK nasıl alınır

- **GitHub:** Depoda `Build APK` iş akışı her push'ta çalışır. Actions sekmesindeki çalıştırmadan `chess-debug-apk` dosyasını indir.
- **Android Studio:** Projeyi aç, `Build > Build Bundle(s) / APK(s) > Build APK(s)` yolunu izle.
- **Komut satırı:** JDK 17, Gradle 8.7 ve Android SDK 34 ile `gradle assembleDebug`.

Testler için `gradle testDebugUnitTest` komutunu çalıştır.

## Proje yapısı

| Konum | İçerik |
| --- | --- |
| `app/src/main/java/com/alpokurtul/chess/engine/` | Android'den bağımsız satranç motoru: hamle üretimi (rok, en passant, terfi), SAN notasyonu, arama (negamax, alfa-beta, sessiz arama), rakip tahmini |
| `app/src/main/java/com/alpokurtul/chess/game/` | Maç oturumu: hamleler, geri alma, renk seçimi |
| `app/src/main/java/com/alpokurtul/chess/ui/` | `BoardView`: tahtanın çizimi ve dokunma olayları |
| `app/src/main/java/com/alpokurtul/chess/MainActivity.java` | Ekran ve akış; analiz arka planda çalışır |
| `app/src/test/` | Standart perft sayıları (hamle üretiminin kesin kontrolü), taktik testler ve oyun testleri |

## Sınırlar

- Motor güçlü bir satranç motoru değildir; hedefi hızlı ve makul öneriler vermek. Arama derinliği `Engine.SUGGEST_DEPTH` ile ayarlanır.
- Rakip tahmini bir olasılık dağılımıdır, kesin bir öngörü değildir.
- Üç kez tekrar ve 50 hamle beraberlik kuralları otomatik uygulanmaz.
- Maç kaydı tutulmaz; uygulama kapanırsa maç sıfırlanır.

## Lisans

MIT. Ayrıntılar için [LICENSE](LICENSE) dosyasına bak.
